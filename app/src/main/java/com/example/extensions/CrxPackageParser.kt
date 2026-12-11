package com.example.extensions

import android.content.Context
import android.net.Uri
import com.example.data.local.InstalledExtensionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.ZipInputStream

sealed class ExtensionInstallResult {
    data class Success(val entity: InstalledExtensionEntity) : ExtensionInstallResult()
    data class Error(val message: String) : ExtensionInstallResult()
}

/**
 * Parses genuine Chrome Extension packages (.crx v2/v3 or unpacked .zip archives),
 * safely extracts files inside app-private storage (with Zip-Slip prevention),
 * and validates manifest.json fields.
 */
class CrxPackageParser(private val context: Context) {

    suspend fun installFromUri(uri: Uri): ExtensionInstallResult = withContext(Dispatchers.IO) {
        runCatching {
            val rawStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ExtensionInstallResult.Error("Unable to open selected package file.")

            val buffered = BufferedInputStream(rawStream)
            buffered.use { input ->
                val zipStream = unwrapCrxOrZipStream(input)
                    ?: return@withContext ExtensionInstallResult.Error(
                        "Invalid package format. Please select a valid Chrome .crx (v2/v3) or .zip extension archive."
                    )

                val extId = "ext_${UUID.randomUUID().toString().take(12)}"
                val targetDir = File(context.filesDir, "helix_extensions/$extId").apply { mkdirs() }
                val canonicalRoot = targetDir.canonicalPath

                var extractedFiles = 0
                ZipInputStream(zipStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val outFile = File(targetDir, entry.name)
                        val canonicalOut = outFile.canonicalPath
                        if (!canonicalOut.startsWith(canonicalRoot + File.separator) && canonicalOut != canonicalRoot) {
                            throw SecurityException("Blocked unsafe archive path: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                            extractedFiles++
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                if (extractedFiles == 0) {
                    targetDir.deleteRecursively()
                    return@withContext ExtensionInstallResult.Error("Archive contained no extractable files.")
                }

                // Locate manifest.json either at root or one nested folder deep
                val manifestFile = findManifestFile(targetDir)
                    ?: run {
                        targetDir.deleteRecursively()
                        return@withContext ExtensionInstallResult.Error("No manifest.json found inside package.")
                    }

                val rootDir = manifestFile.parentFile ?: targetDir
                val manifestJson = JSONObject(manifestFile.readText())
                val rawName = manifestJson.optString("name", "Unnamed Extension")
                val resolvedName = resolveLocalizedString(rawName, rootDir, manifestJson.optString("default_locale", "en"))
                val version = manifestJson.optString("version", "1.0.0")
                val rawDesc = manifestJson.optString("description", "")
                val resolvedDesc = resolveLocalizedString(rawDesc, rootDir, manifestJson.optString("default_locale", "en"))
                val manifestVersion = manifestJson.optInt("manifest_version", 3)

                val permissions = manifestJson.optJSONArray("permissions") ?: JSONArray()
                val hostPermissions = manifestJson.optJSONArray("host_permissions") ?: JSONArray()
                val contentScripts = manifestJson.optJSONArray("content_scripts") ?: JSONArray()

                val sidePanelPath = manifestJson.optJSONObject("side_panel")?.optString("default_path")?.takeIf { it.isNotBlank() }
                val popupPath = manifestJson.optJSONObject("action")?.optString("default_popup")?.takeIf { it.isNotBlank() }
                    ?: manifestJson.optJSONObject("browser_action")?.optString("default_popup")?.takeIf { it.isNotBlank() }
                val bgWorker = manifestJson.optJSONObject("background")?.optString("service_worker")?.takeIf { it.isNotBlank() }
                    ?: manifestJson.optJSONObject("background")?.optJSONArray("scripts")?.optString(0)?.takeIf { it.isNotBlank() }

                val entity = InstalledExtensionEntity(
                    id = extId,
                    name = resolvedName.ifBlank { "Chrome Extension" },
                    version = version,
                    description = resolvedDesc.ifBlank { "Local unpacked extension package (Manifest V$manifestVersion)." },
                    manifestVersion = manifestVersion,
                    permissionsJson = permissions.toString(),
                    hostPermissionsJson = hostPermissions.toString(),
                    contentScriptsJson = contentScripts.toString(),
                    sidePanelPath = sidePanelPath,
                    popupPath = popupPath,
                    backgroundWorker = bgWorker,
                    installDir = rootDir.absolutePath,
                    enabled = true,
                    allowOnAllSites = true
                )
                ExtensionInstallResult.Success(entity)
            }
        }.getOrElse { err ->
            ExtensionInstallResult.Error(err.message ?: "Failed to parse extension package.")
        }
    }

    /**
     * Skips CRX2 or CRX3 header bytes so ZipInputStream reads the embedded ZIP payload directly.
     * CRX magic header: "Cr24" (0x43 0x72 0x32 0x34).
     */
    private fun unwrapCrxOrZipStream(stream: BufferedInputStream): InputStream? {
        stream.mark(16)
        val magic = ByteArray(4)
        val read = stream.read(magic)
        if (read < 4) return null

        // Standard ZIP header "PK\x03\x04"
        if (magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()) {
            stream.reset()
            return stream
        }

        // CRX header "Cr24"
        if (magic[0] == 'C'.code.toByte() && magic[1] == 'r'.code.toByte() &&
            magic[2] == '2'.code.toByte() && magic[3] == '4'.code.toByte()
        ) {
            val versionBytes = ByteArray(4)
            if (stream.read(versionBytes) < 4) return null
            val version = ByteBuffer.wrap(versionBytes).order(ByteOrder.LITTLE_ENDIAN).int
            return when (version) {
                2 -> {
                    val lens = ByteArray(8)
                    if (stream.read(lens) < 8) return null
                    val buf = ByteBuffer.wrap(lens).order(ByteOrder.LITTLE_ENDIAN)
                    val pubKeyLen = buf.int.toLong()
                    val sigLen = buf.int.toLong()
                    skipExact(stream, pubKeyLen + sigLen)
                    stream
                }
                3 -> {
                    val headerLenBytes = ByteArray(4)
                    if (stream.read(headerLenBytes) < 4) return null
                    val headerLen = ByteBuffer.wrap(headerLenBytes).order(ByteOrder.LITTLE_ENDIAN).int.toLong()
                    skipExact(stream, headerLen)
                    stream
                }
                else -> null
            }
        }
        return null
    }

    private fun skipExact(stream: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val scratch = ByteArray(4096)
        while (remaining > 0) {
            val count = stream.read(scratch, 0, minOf(scratch.size.toLong(), remaining).toInt())
            if (count <= 0) break
            remaining -= count
        }
    }

    private fun findManifestFile(dir: File): File? {
        val direct = File(dir, "manifest.json")
        if (direct.exists() && direct.isFile) return direct
        return dir.listFiles()?.firstOrNull { it.isDirectory }?.let { sub ->
            File(sub, "manifest.json").takeIf { it.exists() && it.isFile }
        }
    }

    private fun resolveLocalizedString(raw: String, rootDir: File, defaultLocale: String): String {
        if (!raw.startsWith("__MSG_") || !raw.endsWith("__")) return raw
        val key = raw.removePrefix("__MSG_").removeSuffix("__")
        val localeCandidates = listOf(defaultLocale, "en", "en_US")
        for (locale in localeCandidates) {
            val messagesFile = File(rootDir, "_locales/$locale/messages.json")
            if (messagesFile.exists()) {
                val msg = runCatching {
                    JSONObject(messagesFile.readText()).optJSONObject(key)?.optString("message")
                }.getOrNull()
                if (!msg.isNullOrBlank()) return msg
            }
        }
        return raw
    }

    fun deleteExtensionFiles(installDir: String) {
        runCatching {
            val dir = File(installDir)
            if (dir.exists() && dir.canonicalPath.contains("helix_extensions")) {
                dir.deleteRecursively()
            }
        }
    }
}
