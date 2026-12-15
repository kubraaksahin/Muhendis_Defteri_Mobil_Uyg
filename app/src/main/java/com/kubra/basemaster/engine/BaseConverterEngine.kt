package com.kubra.basemaster.engine

import com.kubra.basemaster.model.BaseConversionResult

object BaseConverterEngine {

    fun isValidInput(input: String, base: Int): Boolean {
        val cleaned = input.trim().uppercase()
        if (cleaned.isEmpty() || cleaned == "-") return false
        val body = if (cleaned.startsWith("-")) cleaned.substring(1) else cleaned
        if (body.isEmpty()) return false

        val allowedChars = when (base) {
            2 -> "01"
            8 -> "01234567"
            10 -> "0123456789"
            16 -> "0123456789ABCDEF"
            else -> return false
        }
        return body.all { it in allowedChars }
    }

    fun convertFromBase(input: String, fromBase: Int): BaseConversionResult? {
        val cleaned = input.trim().uppercase()
        if (!isValidInput(cleaned, fromBase)) return null

        val isNegative = cleaned.startsWith("-")
        val body = if (isNegative) cleaned.substring(1) else cleaned

        val magnitude = try {
            java.lang.Long.parseLong(body, fromBase)
        } catch (_: NumberFormatException) {
            return null
        }

        val decimalValue = if (isNegative) {
            if (magnitude == Long.MIN_VALUE) Long.MIN_VALUE else -magnitude
        } else {
            magnitude
        }

        return fromDecimal(decimalValue)
    }

    fun fromDecimal(decimalValue: Long): BaseConversionResult {
        val prefix = if (decimalValue < 0) "-" else ""
        val absMagnitude = if (decimalValue == Long.MIN_VALUE) {
            // Long.MIN_VALUE mutlak değeri 2^63'tür; unsigned long olarak ele alınır
            Long.MIN_VALUE
        } else {
            kotlin.math.abs(decimalValue)
        }

        val binaryValue = if (decimalValue == Long.MIN_VALUE) {
            "-1000000000000000000000000000000000000000000000000000000000000000"
        } else {
            prefix + java.lang.Long.toString(absMagnitude, 2)
        }

        val octalValue = if (decimalValue == Long.MIN_VALUE) {
            "-1000000000000000000000"
        } else {
            prefix + java.lang.Long.toString(absMagnitude, 8)
        }

        val hexadecimalValue = if (decimalValue == Long.MIN_VALUE) {
            "-8000000000000000"
        } else {
            prefix + java.lang.Long.toString(absMagnitude, 16).uppercase()
        }

        return BaseConversionResult(
            decimalValue = decimalValue,
            binaryValue = binaryValue,
            octalValue = octalValue,
            hexadecimalValue = hexadecimalValue
        )
    }
}