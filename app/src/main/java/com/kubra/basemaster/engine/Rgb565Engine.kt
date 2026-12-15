package com.kubra.basemaster.engine

import com.kubra.basemaster.model.Rgb565Result

object Rgb565Engine {

    fun fromRgb888(red8: Int, green8: Int, blue8: Int): Rgb565Result {
        val r8 = red8.coerceIn(0, 255)
        val g8 = green8.coerceIn(0, 255)
        val b8 = blue8.coerceIn(0, 255)

        val r5 = (r8 ushr 3) and 0x1F
        val g6 = (g8 ushr 2) and 0x3F
        val b5 = (b8 ushr 3) and 0x1F

        val rgb565Value = ((r5 shl 11) or (g6 shl 5) or b5) and 0xFFFF
        val hexString = String.format("0x%04X", rgb565Value)
        val binary16 = rgb565Value.toString(2).padStart(16, '0')
        val cDefineSnippet = "#define COLOR_RGB565  $hexString // R5=$r5, G6=$g6, B5=$b5"

        return Rgb565Result(
            red8 = r8,
            green8 = g8,
            blue8 = b8,
            red5 = r5,
            green6 = g6,
            blue5 = b5,
            rgb565Value = rgb565Value,
            hexString = hexString,
            binary16 = binary16,
            cDefineSnippet = cDefineSnippet
        )
    }

    fun fromHex888(hexColor: String): Rgb565Result? {
        val cleaned = hexColor.trim()
            .removePrefix("#")
            .removePrefix("0x")
            .removePrefix("0X")
        if (cleaned.length != 6) return null
        if (!cleaned.all { it in "0123456789ABCDEFabcdef" }) return null

        val r8 = cleaned.substring(0, 2).toInt(16)
        val g8 = cleaned.substring(2, 4).toInt(16)
        val b8 = cleaned.substring(4, 6).toInt(16)
        return fromRgb888(r8, g8, b8)
    }

    fun fromRgb565(rgb565: Int): Rgb565Result {
        val value16 = rgb565 and 0xFFFF
        val r5 = (value16 ushr 11) and 0x1F
        val g6 = (value16 ushr 5) and 0x3F
        val b5 = value16 and 0x1F

        // Expand back to 8-bit channels with MSB replication for accurate visual preview
        val r8 = ((r5 shl 3) or (r5 ushr 2)).coerceIn(0, 255)
        val g8 = ((g6 shl 2) or (g6 ushr 4)).coerceIn(0, 255)
        val b8 = ((b5 shl 3) or (b5 ushr 2)).coerceIn(0, 255)

        val hexString = String.format("0x%04X", value16)
        val binary16 = value16.toString(2).padStart(16, '0')
        val cDefineSnippet = "#define COLOR_RGB565  $hexString // R5=$r5, G6=$g6, B5=$b5"

        return Rgb565Result(
            red8 = r8,
            green8 = g8,
            blue8 = b8,
            red5 = r5,
            green6 = g6,
            blue5 = b5,
            rgb565Value = value16,
            hexString = hexString,
            binary16 = binary16,
            cDefineSnippet = cDefineSnippet
        )
    }
}