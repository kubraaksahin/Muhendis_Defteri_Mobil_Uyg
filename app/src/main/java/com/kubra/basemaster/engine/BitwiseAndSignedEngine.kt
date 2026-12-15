package com.kubra.basemaster.engine

import com.kubra.basemaster.model.SignedRepresentation

object BitwiseAndSignedEngine {

    enum class BitwiseOp(val label: String) {
        AND("AND (&)"),
        OR("OR (|)"),
        XOR("XOR (^)"),
        NOT("NOT (~A)"),
        SHL("SHL (<<)"),
        SHR("SHR (>>)"),
        USHR("USHR (>>>)")
    }

    fun rangeForBits(bitWidth: Int): LongRange {
        require(bitWidth in listOf(4, 8, 16, 32, 64)) { "Unsupported bit width: $bitWidth" }
        val min = -(1L shl (bitWidth - 1))
        val max = (1L shl (bitWidth - 1)) - 1L
        return min..max
    }

    fun analyzeSigned(decimalValue: Long, bitWidth: Int): SignedRepresentation {
        val allowedWidths = listOf(4, 8, 16, 32, 64)
        val width = if (bitWidth in allowedWidths) bitWidth else 8
        val range = rangeForBits(width)
        val inRange = decimalValue in range

        val mask = if (width == 64) -1L else ((1L shl width) - 1L)
        val absMag = if (decimalValue == Long.MIN_VALUE) {
            mask
        } else {
            kotlin.math.abs(decimalValue) and mask
        }

        // Sign-Magnitude: MSB = 1 if negative, remaining (width - 1) bits = magnitude
        val signBitMask = 1L shl (width - 1)
        val signMagRaw = if (decimalValue < 0) {
            (absMag and (signBitMask - 1L)) or signBitMask
        } else {
            absMag and (signBitMask - 1L)
        }

        // Two's complement raw bits
        val twosRaw = decimalValue and mask

        // One's complement raw bits
        val onesRaw = if (decimalValue < 0) {
            twosRaw.inv() and mask
            // For negative numbers, one's complement is bitwise NOT of positive magnitude
            val posMag = kotlin.math.abs(decimalValue) and mask
            posMag.inv() and mask
        } else {
            twosRaw
        }

        val hexDigits = width / 4
        val twosHex = formatUnsignedHex(twosRaw, width, hexDigits)

        return SignedRepresentation(
            bitWidth = width,
            decimalValue = decimalValue,
            isInRange = inRange,
            signMagnitudeBin = formatBits(signMagRaw, width),
            onesComplementBin = formatBits(onesRaw, width),
            twosComplementBin = formatBits(twosRaw, width),
            twosComplementHex = twosHex
        )
    }

    fun computeBitwise(
        op: BitwiseOp,
        a: Long,
        b: Long,
        bitWidth: Int = 16
    ): Pair<Long, String> {
        val width = if (bitWidth in listOf(4, 8, 16, 32, 64)) bitWidth else 16
        val mask = if (width == 64) -1L else ((1L shl width) - 1L)

        val maskedA = a and mask
        val maskedB = b and mask
        val shiftAmount = (b and (width - 1).toLong()).toInt()

        val rawResult = when (op) {
            BitwiseOp.AND -> maskedA and maskedB
            BitwiseOp.OR -> maskedA or maskedB
            BitwiseOp.XOR -> maskedA xor maskedB
            BitwiseOp.NOT -> maskedA.inv()
            BitwiseOp.SHL -> maskedA shl shiftAmount
            BitwiseOp.SHR -> signExtend(maskedA, width) shr shiftAmount
            BitwiseOp.USHR -> maskedA ushr shiftAmount
        } and mask

        val signedResult = signExtend(rawResult, width)
        val formattedBin = formatBits(rawResult, width)
        return signedResult to formattedBin
    }

    private fun signExtend(value: Long, width: Int): Long {
        if (width == 64) return value
        val signBit = 1L shl (width - 1)
        val masked = value and ((1L shl width) - 1L)
        return if ((masked and signBit) != 0L) {
            masked or (-(1L shl width))
        } else {
            masked
        }
    }

    private fun formatBits(value: Long, width: Int): String {
        val sb = StringBuilder(width)
        for (i in (width - 1) downTo 0) {
            val bit = if (((value ushr i) and 1L) != 0L) '1' else '0'
            sb.append(bit)
        }
        return sb.toString()
    }

    private fun formatUnsignedHex(value: Long, width: Int, digits: Int): String {
        val masked = if (width == 64) value else (value and ((1L shl width) - 1L))
        val rawHex = java.lang.Long.toUnsignedString(masked, 16).uppercase()
        return rawHex.padStart(digits, '0').takeLast(digits)
    }
}