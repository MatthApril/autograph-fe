package com.example.autograph_fe.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PointsCodecTest {

    @Test
    fun encodeThenDecode_givesTheSameNumbers() {
        val points = floatArrayOf(0.12345f, 0.5f, 0f, 1f, 0.75f, 16f, 0.3f, 0.2f, 120_000f)
        val back = PointsCodec.decode(PointsCodec.encode(points))
        assertEquals(points.size, back.size)
        points.indices.forEach { i -> assertEquals(points[i], back[i], 0.0001f) }
    }

    @Test
    fun indonesianPhone_stillWritesDots() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("id-ID"))
            assertEquals("[0.5,0.25,3.0]", PointsCodec.encode(floatArrayOf(0.5f, 0.25f, 3f)))
            assertEquals("#593849B9", ColorHex.toHex(0x593849B9))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun emptyText_decodesToNoPoints() {
        assertEquals(0, PointsCodec.decode("[]").size)
    }

    @Test
    fun colorHex_roundTrip() {
        val indigo35 = ColorHex.withOpacity(0xFF3849B9.toInt(), 0.35f)
        assertEquals(indigo35, ColorHex.fromHex(ColorHex.toHex(indigo35)))
        assertEquals(0xFF3849B9.toInt(), ColorHex.fromHex("#3849B9"))
    }
}
