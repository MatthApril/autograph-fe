package com.example.autograph_fe.data.model

import java.util.Locale
import kotlin.math.roundToInt

/** FloatArray <-> the "[x,y,t,...]" text stored in the database. */
object PointsCodec {

    fun encode(points: FloatArray): String =
        points.joinToString(separator = ",", prefix = "[", postfix = "]") { round4(it).toString() }

    fun decode(raw: String): FloatArray {
        val body = raw.trim().removePrefix("[").removeSuffix("]")
        if (body.isBlank()) return FloatArray(0)
        return body.split(',').map { it.trim().toFloat() }.toFloatArray()
    }

    // Rounding with math, never String.format: an Indonesian phone would write "0,1234" and break the JSON.
    // Float.toString() always uses "."
    private fun round4(v: Float): Float = (Math.round(v * 10_000.0) / 10_000.0).toFloat()
}

/** Colors are stored as "#AARRGGBB" text; the app uses ARGB Ints. */
object ColorHex {

    fun toHex(argb: Int): String = String.format(Locale.US, "#%08X", argb)

    fun fromHex(hex: String): Int {
        val clean = hex.removePrefix("#")
        val withAlpha = if (clean.length == 6) "FF$clean" else clean   // "#RRGGBB" means fully opaque
        return withAlpha.toLong(16).toInt()
    }

    /** Puts [opacity] (0..1) into the alpha part of [rgb]. */
    fun withOpacity(rgb: Int, opacity: Float): Int {
        val alpha = (opacity.coerceIn(0f, 1f) * 255).roundToInt()
        return (alpha shl 24) or (rgb and 0x00FFFFFF)
    }
}
