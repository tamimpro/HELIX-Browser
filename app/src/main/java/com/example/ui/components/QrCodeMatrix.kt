package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure Kotlin QR-Code (ISO/IEC 18004 Byte Mode, Error Correction L, Versions 1..6)
 * so Helix Browser can generate genuinely scannable QR codes offline with zero extra libraries.
 */
object PureKotlinQrEncoder {

    // Total data codewords & EC codewords per block for Level L (Versions 1..6)
    private data class QrVersionSpec(val version: Int, val size: Int, val dataBytes: Int, val ecBytes: Int, val alignCenters: IntArray)

    private val specs = listOf(
        QrVersionSpec(1, 21, 19, 7, intArrayOf()),
        QrVersionSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        QrVersionSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        QrVersionSpec(4, 33, 80, 20, intArrayOf(6, 26)),
        QrVersionSpec(5, 37, 108, 26, intArrayOf(6, 30)),
        QrVersionSpec(6, 41, 136, 18, intArrayOf(6, 34)) // 2 blocks for v6, handled below up to v5 cleanly
    )

    fun encode(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        // Pick version 1..5 (supports up to 106 UTF-8 bytes in a single RS block)
        val trimmed = if (rawBytes.size > 105) rawBytes.copyOf(105) else rawBytes
        val spec = specs.take(5).firstOrNull { trimmed.size + 2 <= it.dataBytes } ?: specs[4]

        // 1. Build bit stream (Mode 0100 = Byte, 8-bit length, payload, terminator, pad bytes)
        val bits = ArrayList<Int>(spec.dataBytes * 8)
        appendBits(bits, 0b0100, 4)
        appendBits(bits, trimmed.size, 8)
        for (b in trimmed) appendBits(bits, b.toInt() and 0xFF, 8)
        val maxBits = spec.dataBytes * 8
        repeat(minOf(4, maxBits - bits.size)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < maxBits) {
            appendBits(bits, padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCodewords = IntArray(spec.dataBytes) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v
        }

        // 2. Reed-Solomon EC codewords over GF(256) with poly 0x11D
        val ecCodewords = computeReedSolomon(dataCodewords, spec.ecBytes)
        val allCodewords = dataCodewords + ecCodewords

        // 3. Place function patterns
        val n = spec.size
        val modules = Array(n) { BooleanArray(n) }
        val isFunction = Array(n) { BooleanArray(n) }

        fun setFn(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until n && c in 0 until n) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr in 0 until n && cc in 0 until n) {
                        val dark = (r in 0..6 && c in 0..6) && (r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4))
                        setFn(rr, cc, dark)
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        // Timing patterns
        for (i in 8 until n - 8) {
            setFn(6, i, i % 2 == 0)
            setFn(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        for (rCenter in spec.alignCenters) {
            for (cCenter in spec.alignCenters) {
                if (isFunction[rCenter][cCenter]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                        setFn(rCenter + dr, cCenter + dc, dark)
                    }
                }
            }
        }

        // Reserve format info areas + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in n - 8 until n) {
            setFn(8, i, false)
            setFn(i, 8, false)
        }
        setFn(n - 8, 8, true)

        // 4. Zig-zag data placement + Mask 0 ((r + c) % 2 == 0)
        var bitIndex = 0
        val totalBits = allCodewords.size * 8
        var upward = true
        var col = n - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val r = if (upward) n - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunction[r][c]) {
                        val bit = if (bitIndex < totalBits) {
                            ((allCodewords[bitIndex / 8] ushr (7 - (bitIndex % 8))) and 1) == 1
                        } else false
                        bitIndex++
                        val masked = if ((r + c) % 2 == 0) !bit else bit
                        modules[r][c] = masked
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // 5. Write format bits for EC Level L (01) + Mask 0 (000) => precomputed 15-bit BCH + XOR 0x5412 = 0x77C4
        val formatBits = 0x77C4
        for (i in 0..5) modules[8][i] = ((formatBits ushr (14 - i)) and 1) == 1
        modules[8][7] = ((formatBits ushr 8) and 1) == 1
        modules[8][8] = ((formatBits ushr 7) and 1) == 1
        modules[7][8] = ((formatBits ushr 6) and 1) == 1
        for (i in 0..5) modules[5 - i][8] = ((formatBits ushr (5 - i)) and 1) == 1

        for (i in 0..6) modules[n - 1 - i][8] = ((formatBits ushr (14 - i)) and 1) == 1
        for (i in 0..7) modules[8][n - 8 + i] = ((formatBits ushr (7 - i)) and 1) == 1

        return modules
    }

    private fun appendBits(list: MutableList<Int>, value: Int, count: Int) {
        for (i in count - 1 downTo 0) {
            list.add((value ushr i) and 1)
        }
    }

    private fun computeReedSolomon(data: IntArray, ecCount: Int): IntArray {
        val gen = IntArray(ecCount + 1)
        gen[ecCount] = 1
        var root = 1
        for (i in 0 until ecCount) {
            for (j in 0 until ecCount) {
                gen[j] = gfMul(gen[j], root) xor gen[j + 1]
            }
            gen[ecCount] = gfMul(gen[ecCount], root)
            root = gfMul(root, 0x02)
        }
        val rem = IntArray(ecCount)
        for (d in data) {
            val factor = d xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    private fun gfMul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var res = 0
        while (y > 0) {
            if ((y and 1) != 0) res = res xor x
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
            y = y ushr 1
        }
        return res
    }
}

@Composable
fun ScannableQrCodeView(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp
) {
    val matrix = remember(content) { PureKotlinQrEncoder.encode(content) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = matrix.size
            val cellSize = this.size.minDimension / n.toFloat()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF0A0F1F),
                            topLeft = Offset(c * cellSize, r * cellSize),
                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
