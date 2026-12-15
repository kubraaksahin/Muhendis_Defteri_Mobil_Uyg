package com.kubra.basemaster.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

enum class ResistorBandColor(
    val labelTr: String,
    val digit: Int?,
    val multiplier: Double?,
    val tolerancePercent: Double?,
    val tempCoeffPpm: Int?
) {
    BLACK("Siyah", 0, 1.0, null, 250),
    BROWN("Kahverengi", 1, 10.0, 1.0, 100),
    RED("Kırmızı", 2, 100.0, 2.0, 50),
    ORANGE("Turuncu", 3, 1_000.0, null, 15),
    YELLOW("Sarı", 4, 10_000.0, null, 25),
    GREEN("Yeşil", 5, 100_000.0, 0.5, 20),
    BLUE("Mavi", 6, 1_000_000.0, 0.25, 10),
    VIOLET("Mor", 7, 10_000_000.0, 0.1, 5),
    GREY("Gri", 8, null, 0.05, 1),
    WHITE("Beyaz", 9, null, null, null),
    GOLD("Altın", null, 0.1, 5.0, null),
    SILVER("Gümüş", null, 0.01, 10.0, null),
    NONE("Renksiz", null, null, 20.0, null)
}

enum class ResistorSeries(val label: String, val baseValues: List<Double>) {
    E12(
        "E12 (%10)",
        listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
    ),
    E24(
        "E24 (%5)",
        listOf(
            1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0,
            3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1
        )
    )
}

data class SerialTimingResult(
    val uartActualBaud: Double,
    val uartErrorPercent: Double,
    val uartBitPeriodUs: Double,
    val i2cBitPeriodUs: Double,
    val spiBitPeriodNs: Double
)

data class ResistorDecodeResult(
    val ohms: Double,
    val formattedValue: String,
    val tolerancePercent: Double?,
    val tempCoeffPpm: Int?
)

data class AdcResult(
    val stepVoltageV: Double,
    val stepVoltageMv: Double,
    val digitalCode: Int,
    val maxCode: Int,
    val reconstructedVoltageV: Double
)

data class VoltageDividerMatch(
    val r1Ohms: Double,
    val r2Ohms: Double,
    val formattedR1: String,
    val formattedR2: String,
    val actualVout: Double,
    val errorPercent: Double
)

data class PwmCalculationResult(
    val frequencyHz: Double,
    val periodMs: Double,
    val periodUs: Double,
    val dutyCyclePercent: Double,
    val highTimeMs: Double,
    val lowTimeMs: Double,
    val averageVoltageV: Double
)

object ElectronicsEngine {

    private val eia96CodeTable = mapOf(
        "01" to 100.0, "02" to 102.0, "03" to 105.0, "04" to 107.0, "05" to 110.0,
        "06" to 113.0, "07" to 115.0, "08" to 118.0, "09" to 121.0, "10" to 124.0,
        "11" to 127.0, "12" to 130.0, "13" to 133.0, "14" to 137.0, "15" to 140.0,
        "16" to 143.0, "17" to 147.0, "18" to 150.0, "19" to 154.0, "20" to 158.0,
        "21" to 162.0, "22" to 165.0, "23" to 169.0, "24" to 174.0, "25" to 178.0,
        "26" to 182.0, "27" to 187.0, "28" to 191.0, "29" to 196.0, "30" to 200.0,
        "31" to 205.0, "32" to 210.0, "33" to 215.0, "34" to 221.0, "35" to 226.0,
        "36" to 232.0, "37" to 237.0, "38" to 243.0, "39" to 249.0, "40" to 255.0,
        "41" to 261.0, "42" to 267.0, "43" to 274.0, "44" to 280.0, "45" to 287.0,
        "46" to 294.0, "47" to 301.0, "48" to 309.0, "49" to 316.0, "50" to 324.0,
        "51" to 332.0, "52" to 340.0, "53" to 348.0, "54" to 357.0, "55" to 365.0,
        "56" to 374.0, "57" to 383.0, "58" to 392.0, "59" to 402.0, "60" to 412.0,
        "61" to 422.0, "62" to 432.0, "63" to 442.0, "64" to 453.0, "65" to 464.0,
        "66" to 475.0, "67" to 487.0, "68" to 499.0, "69" to 511.0, "70" to 523.0,
        "71" to 536.0, "72" to 549.0, "73" to 562.0, "74" to 576.0, "75" to 590.0,
        "76" to 604.0, "77" to 619.0, "78" to 634.0, "79" to 649.0, "80" to 665.0,
        "81" to 681.0, "82" to 698.0, "83" to 715.0, "84" to 732.0, "85" to 750.0,
        "86" to 768.0, "87" to 787.0, "88" to 806.0, "89" to 825.0, "90" to 845.0,
        "91" to 866.0, "92" to 887.0, "93" to 909.0, "94" to 931.0, "95" to 953.0,
        "96" to 976.0
    )

    private val eia96Multipliers = mapOf(
        'Z' to 0.001, 'Y' to 0.01, 'X' to 0.1, 'A' to 1.0,
        'B' to 10.0, 'C' to 100.0, 'D' to 1_000.0, 'E' to 10_000.0, 'F' to 100_000.0
    )

    fun calculateSerialTiming(
        clockMhz: Double,
        targetBaud: Double,
        i2cKhz: Double = 400.0,
        spiMhz: Double = 1.0
    ): SerialTimingResult? {
        if (clockMhz <= 0.0 || targetBaud <= 0.0 || i2cKhz <= 0.0 || spiMhz <= 0.0) return null

        val clockHz = clockMhz * 1_000_000.0
        val divisor = (clockHz / (16.0 * targetBaud)).coerceAtLeast(1.0)
        val roundedDivisor = kotlin.math.round(divisor)
        val actualBaud = clockHz / (16.0 * roundedDivisor)
        val errorPercent = abs(actualBaud - targetBaud) / targetBaud * 100.0
        val uartBitPeriodUs = 1_000_000.0 / actualBaud
        val i2cBitPeriodUs = 1_000.0 / i2cKhz
        val spiBitPeriodNs = 1_000.0 / spiMhz

        return SerialTimingResult(
            uartActualBaud = actualBaud,
            uartErrorPercent = errorPercent,
            uartBitPeriodUs = uartBitPeriodUs,
            i2cBitPeriodUs = i2cBitPeriodUs,
            spiBitPeriodNs = spiBitPeriodNs
        )
    }

    fun calculatePwm(
        frequencyHz: Double,
        dutyCyclePercent: Double,
        amplitudeV: Double = 5.0
    ): PwmCalculationResult? {
        if (frequencyHz <= 0.0 || frequencyHz.isNaN() || frequencyHz.isInfinite()) return null
        val clampedDuty = dutyCyclePercent.coerceIn(0.0, 100.0)
        val safeAmplitude = amplitudeV.coerceAtLeast(0.0)

        val periodSec = 1.0 / frequencyHz
        val periodMs = periodSec * 1_000.0
        val periodUs = periodSec * 1_000_000.0
        val highTimeMs = periodMs * (clampedDuty / 100.0)
        val lowTimeMs = periodMs - highTimeMs
        val averageVoltageV = safeAmplitude * (clampedDuty / 100.0)

        return PwmCalculationResult(
            frequencyHz = frequencyHz,
            periodMs = periodMs,
            periodUs = periodUs,
            dutyCyclePercent = clampedDuty,
            highTimeMs = highTimeMs,
            lowTimeMs = lowTimeMs,
            averageVoltageV = averageVoltageV
        )
    }

    fun decodeColorBands(bands: List<ResistorBandColor>): ResistorDecodeResult? {
        return when (bands.size) {
            4 -> {
                val d1 = bands[0].digit ?: return null
                val d2 = bands[1].digit ?: return null
                val mult = bands[2].multiplier ?: return null
                val tol = bands[3].tolerancePercent
                val ohms = (d1 * 10 + d2) * mult
                ResistorDecodeResult(ohms, formatOhms(ohms), tol, null)
            }
            5 -> {
                val d1 = bands[0].digit ?: return null
                val d2 = bands[1].digit ?: return null
                val d3 = bands[2].digit ?: return null
                val mult = bands[3].multiplier ?: return null
                val tol = bands[4].tolerancePercent
                val ohms = (d1 * 100 + d2 * 10 + d3) * mult
                ResistorDecodeResult(ohms, formatOhms(ohms), tol, null)
            }
            6 -> {
                val d1 = bands[0].digit ?: return null
                val d2 = bands[1].digit ?: return null
                val d3 = bands[2].digit ?: return null
                val mult = bands[3].multiplier ?: return null
                val tol = bands[4].tolerancePercent
                val ppm = bands[5].tempCoeffPpm
                val ohms = (d1 * 100 + d2 * 10 + d3) * mult
                ResistorDecodeResult(ohms, formatOhms(ohms), tol, ppm)
            }
            else -> null
        }
    }

    fun decodeSmdCode(rawCode: String): ResistorDecodeResult? {
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.isEmpty()) return null

        if (code.contains('R') && code.matches(Regex("""^[0-9]*R[0-9]+$"""))) {
            val normalized = code.replace('R', '.')
            val ohms = normalized.toDoubleOrNull() ?: return null
            return ResistorDecodeResult(ohms, formatOhms(ohms), 5.0, null)
        }

        if (code.matches(Regex("""^[0-9]{2}[A-Z]$"""))) {
            val prefix = code.substring(0, 2)
            val multChar = code[2]
            val baseVal = eia96CodeTable[prefix] ?: return null
            val mult = eia96Multipliers[multChar] ?: return null
            val ohms = baseVal * mult
            return ResistorDecodeResult(ohms, formatOhms(ohms), 1.0, null)
        }

        if (code.matches(Regex("""^[0-9]{3,4}$"""))) {
            val significant = code.dropLast(1).toDoubleOrNull() ?: return null
            val power = code.last().digitToIntOrNull() ?: return null
            val ohms = significant * 10.0.pow(power)
            val tol = if (code.length == 4) 1.0 else 5.0
            return ResistorDecodeResult(ohms, formatOhms(ohms), tol, null)
        }

        return null
    }

    fun calculateAdc(
        bits: Int,
        vRef: Double,
        vIn: Double
    ): AdcResult? {
        if (bits !in 4..24 || vRef <= 0.0) return null
        val maxCode = (1 shl bits) - 1
        val stepVoltageV = vRef / (1 shl bits).toDouble()
        val clampedVin = vIn.coerceIn(0.0, vRef)
        val digitalCode = kotlin.math.round((clampedVin / vRef) * maxCode)
            .toInt()
            .coerceIn(0, maxCode)
        val reconstructedVoltageV = (digitalCode.toDouble() / maxCode.toDouble()) * vRef

        return AdcResult(
            stepVoltageV = stepVoltageV,
            stepVoltageMv = stepVoltageV * 1000.0,
            digitalCode = digitalCode,
            maxCode = maxCode,
            reconstructedVoltageV = reconstructedVoltageV
        )
    }

    fun findBestVoltageDivider(
        vin: Double,
        targetVout: Double,
        series: ResistorSeries,
        decadeMin: Int = 1,
        decadeMax: Int = 5
    ): VoltageDividerMatch? {
        if (vin <= 0.0 || targetVout <= 0.0 || targetVout >= vin) return null

        val standardResistors = buildList {
            for (decade in decadeMin..decadeMax) {
                val mult = 10.0.pow(decade)
                for (base in series.baseValues) {
                    add(base * mult)
                }
            }
        }

        var bestMatch: VoltageDividerMatch? = null
        var smallestError = Double.MAX_VALUE

        for (r1 in standardResistors) {
            for (r2 in standardResistors) {
                val actualVout = vin * (r2 / (r1 + r2))
                val errorPercent = abs(actualVout - targetVout) / targetVout * 100.0
                if (errorPercent < smallestError) {
                    smallestError = errorPercent
                    bestMatch = VoltageDividerMatch(
                        r1Ohms = r1,
                        r2Ohms = r2,
                        formattedR1 = formatOhms(r1),
                        formattedR2 = formatOhms(r2),
                        actualVout = actualVout,
                        errorPercent = errorPercent
                    )
                }
            }
        }
        return bestMatch
    }

    fun formatOhms(ohms: Double): String {
        return when {
            ohms >= 1_000_000.0 -> String.format(Locale.US, "%.2f MΩ", ohms / 1_000_000.0)
            ohms >= 1_000.0 -> String.format(Locale.US, "%.2f kΩ", ohms / 1_000.0)
            ohms >= 1.0 -> String.format(Locale.US, "%.2f Ω", ohms)
            else -> String.format(Locale.US, "%.3f Ω", ohms)
        }
    }
}