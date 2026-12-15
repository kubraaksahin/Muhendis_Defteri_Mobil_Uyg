package com.kubra.basemaster.engine

import com.kubra.basemaster.model.Ieee754Breakdown

object Ieee754Engine {

    private const val EXPONENT_BIAS = 127

    fun analyzeFloat(value: Float): Ieee754Breakdown {
        val bits = java.lang.Float.floatToRawIntBits(value)
        val fullBinary32 = format32Bits(bits)

        val signBit = fullBinary32.substring(0, 1)
        val exponentBits = fullBinary32.substring(1, 9)
        val mantissaBits = fullBinary32.substring(9, 32)

        val biasedExponentDec = exponentBits.toInt(2)
        val actualExponent = when (biasedExponentDec) {
            0 -> if (mantissaBits.all { it == '0' }) 0 else 1 - EXPONENT_BIAS
            255 -> 0
            else -> biasedExponentDec - EXPONENT_BIAS
        }

        val hexRepresentation = String.format("%08X", bits)

        return Ieee754Breakdown(
            inputFloat = value,
            signBit = signBit,
            exponentBits = exponentBits,
            biasedExponentDec = biasedExponentDec,
            actualExponent = actualExponent,
            mantissaBits = mantissaBits,
            fullBinary32 = fullBinary32,
            hexRepresentation = hexRepresentation
        )
    }

    fun fromHex32(hexInput: String): Ieee754Breakdown? {
        val cleaned = hexInput.trim()
            .removePrefix("0x")
            .removePrefix("0X")
            .uppercase()
        if (cleaned.isEmpty() || cleaned.length > 8) return null
        if (!cleaned.all { it in "0123456789ABCDEF" }) return null

        val padded = cleaned.padStart(8, '0')
        val bits = padded.toLong(16).toInt()
        val floatValue = java.lang.Float.intBitsToFloat(bits)
        return analyzeFloat(floatValue)
    }

    private fun format32Bits(bits: Int): String {
        val unsignedLong = bits.toLong() and 0xFFFFFFFFL
        return unsignedLong.toString(2).padStart(32, '0')
    }
}