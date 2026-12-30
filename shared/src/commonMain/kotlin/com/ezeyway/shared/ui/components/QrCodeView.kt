package com.ezeyway.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Version 2 (25x25, Byte Mode, ECC-L) encoder + Canvas renderer.
 * Encodes up to 32 bytes (e.g., EZ-9K4M2P, EZV-9K4M2P8A) into a real scannable QR matrix.
 */
@Composable
fun EzeywayQrCodeView(
    payload: String,
    modifier: Modifier = Modifier,
    moduleColor: Color = Color(0xFF111827),
    backgroundColor: Color = Color.White
) {
    val matrix = remember(payload) { encodeQrVersion2L(payload.ifBlank { "EZEYWAY" }) }
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(10.dp)
    ) {
        val n = matrix.size
        val cellW = size.width / n
        val cellH = size.height / n
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (matrix[r][c]) {
                    drawRect(
                        color = moduleColor,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}

internal fun encodeQrVersion2L(text: String): Array<BooleanArray> {
    val size = 25
    val grid = Array(size) { BooleanArray(size) }
    val reserved = Array(size) { BooleanArray(size) }

    fun placeFinder(top: Int, left: Int) {
        for (r in -1..7) {
            for (c in -1..7) {
                val rr = top + r
                val cc = left + c
                if (rr !in 0 until size || cc !in 0 until size) continue
                reserved[rr][cc] = true
                grid[rr][cc] = if (r in 0..6 && c in 0..6) {
                    r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                } else {
                    false
                }
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, size - 7)
    placeFinder(size - 7, 0)

    // Alignment pattern at (18, 18) for Version 2
    for (r in -2..2) {
        for (c in -2..2) {
            val rr = 18 + r
            val cc = 18 + c
            reserved[rr][cc] = true
            grid[rr][cc] = maxOf(kotlin.math.abs(r), kotlin.math.abs(c)) != 1
        }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
        reserved[6][i] = true
        grid[6][i] = i % 2 == 0
        reserved[i][6] = true
        grid[i][6] = i % 2 == 0
    }

    // Dark module & reserve format info strips
    reserved[size - 8][8] = true
    grid[size - 8][8] = true
    for (i in 0..8) {
        reserved[8][i] = true
        reserved[i][8] = true
    }
    for (i in size - 8 until size) {
        reserved[8][i] = true
        reserved[i][8] = true
    }

    // Encode payload in Byte Mode (V2-L: 34 data codewords, 10 EC codewords)
    val rawBytes = text.encodeToByteArray().take(32)
    val bits = mutableListOf<Int>()
    fun pushBits(value: Int, count: Int) {
        for (b in count - 1 downTo 0) bits.add((value ushr b) and 1)
    }
    pushBits(0b0100, 4) // Byte mode
    pushBits(rawBytes.size, 8)
    for (b in rawBytes) pushBits(b.toInt() and 0xFF, 8)
    pushBits(0, minOf(4, 34 * 8 - bits.size))
    while (bits.size % 8 != 0) bits.add(0)

    val data = IntArray(34)
    val byteCount = bits.size / 8
    for (i in 0 until byteCount) {
        var v = 0
        for (b in 0..7) v = (v shl 1) or bits[i * 8 + b]
        data[i] = v
    }
    var padIdx = 0
    for (i in byteCount until 34) {
        data[i] = if (padIdx % 2 == 0) 0xEC else 0x11
        padIdx++
    }

    val ecc = rsEncode(data, 10)
    val fullStream = mutableListOf<Int>()
    for (d in data) pushBitsTo(fullStream, d, 8)
    for (e in ecc) pushBitsTo(fullStream, e, 8)
    repeat(7) { fullStream.add(0) } // Remainder bits for Version 2

    // Zigzag placement + Mask 0 ((r + c) % 2 == 0)
    var bitIdx = 0
    var col = size - 1
    var upward = true
    while (col > 0) {
        if (col == 6) col--
        val rows = if (upward) (size - 1 downTo 0) else (0 until size)
        for (r in rows) {
            for (dx in 0..1) {
                val c = col - dx
                if (!reserved[r][c]) {
                    val bit = if (bitIdx < fullStream.size) fullStream[bitIdx++] else 0
                    val masked = if ((r + c) % 2 == 0) bit xor 1 else bit
                    grid[r][c] = masked == 1
                }
            }
        }
        upward = !upward
        col -= 2
    }

    // Format info for ECC-L (01) + Mask 0 (000) -> 0b111011111000100 (0x77C4)
    val formatBits = 0b111011111000100
    val fCoords1 = listOf(8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8, 7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8)
    val fCoords2 = listOf(size - 1 to 8, size - 2 to 8, size - 3 to 8, size - 4 to 8, size - 5 to 8, size - 6 to 8, size - 7 to 8, 8 to size - 8, 8 to size - 7, 8 to size - 6, 8 to size - 5, 8 to size - 4, 8 to size - 3, 8 to size - 2, 8 to size - 1)
    for (i in 0 until 15) {
        val bit = ((formatBits ushr (14 - i)) and 1) == 1
        grid[fCoords1[i].first][fCoords1[i].second] = bit
        grid[fCoords2[i].first][fCoords2[i].second] = bit
    }
    return grid
}

private fun pushBitsTo(out: MutableList<Int>, value: Int, count: Int) {
    for (b in count - 1 downTo 0) out.add((value ushr b) and 1)
}

private fun rsEncode(data: IntArray, ecCount: Int): IntArray {
    val gfExp = IntArray(512)
    val gfLog = IntArray(256)
    var x = 1
    for (i in 0 until 255) {
        gfExp[i] = x
        gfLog[x] = i
        x = x shl 1
        if (x >= 256) x = x xor 0x11D
    }
    for (i in 255 until 512) gfExp[i] = gfExp[i - 255]

    fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

    // Generator polynomial for 10 EC codewords
    var gen = intArrayOf(1)
    for (i in 0 until ecCount) {
        val next = IntArray(gen.size + 1)
        val factor = gfExp[i]
        for (j in gen.indices) {
            next[j] = next[j] xor gen[j]
            next[j + 1] = next[j + 1] xor gfMul(gen[j], factor)
        }
        gen = next
    }

    val msg = IntArray(data.size + ecCount)
    data.copyInto(msg)
    for (i in data.indices) {
        val coef = msg[i]
        if (coef != 0) {
            for (j in gen.indices) {
                msg[i + j] = msg[i + j] xor gfMul(gen[j], coef)
            }
        }
    }
    return msg.copyOfRange(data.size, msg.size)
}
