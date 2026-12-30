package com.ezeyway.shared

import com.ezeyway.shared.ui.components.encodeQrVersion2L
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QrCodeAndReelTest {
    @Test
    fun qrCodeMatrixHasValid25x25FinderPatterns() {
        val matrix = encodeQrVersion2L("EZ-9K4M2P")
        assertEquals(25, matrix.size)
        assertTrue(matrix.all { it.size == 25 })
        // Top-left, top-right, bottom-left finder pattern centers (3,3), (3,21), (21,3) must be dark (true)
        assertTrue(matrix[3][3], "Top-left finder center must be dark")
        assertTrue(matrix[3][21], "Top-right finder center must be dark")
        assertTrue(matrix[21][3], "Bottom-left finder center must be dark")
        // Top-left finder outer ring (0,0..6) must be dark
        for (i in 0..6) {
            assertTrue(matrix[0][i], "Top-left finder top edge at $i")
            assertTrue(matrix[6][i], "Top-left finder bottom edge at $i")
        }
    }
}
