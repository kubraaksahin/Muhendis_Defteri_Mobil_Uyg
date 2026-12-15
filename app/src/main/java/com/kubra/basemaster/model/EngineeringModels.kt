package com.kubra.basemaster.model

data class BaseConversionResult(
    val decimalValue: Long,
    val binaryValue: String,
    val octalValue: String,
    val hexadecimalValue: String
)

data class SignedRepresentation(
    val bitWidth: Int,
    val decimalValue: Long,
    val isInRange: Boolean,
    val signMagnitudeBin: String,
    val onesComplementBin: String,
    val twosComplementBin: String,
    val twosComplementHex: String
)

data class Ieee754Breakdown(
    val inputFloat: Float,
    val signBit: String,
    val exponentBits: String,
    val biasedExponentDec: Int,
    val actualExponent: Int,
    val mantissaBits: String,
    val fullBinary32: String,
    val hexRepresentation: String
)

data class ConversionStep(
    val stepNumber: Int,
    val dividend: Long,
    val divisor: Int,
    val quotient: Long,
    val remainder: Long,
    val remainderDigit: String
)

data class Rgb565Result(
    val red8: Int,
    val green8: Int,
    val blue8: Int,
    val red5: Int,
    val green6: Int,
    val blue5: Int,
    val rgb565Value: Int,
    val hexString: String,
    val binary16: String,
    val cDefineSnippet: String
)