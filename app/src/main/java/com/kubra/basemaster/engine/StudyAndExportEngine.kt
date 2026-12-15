package com.kubra.basemaster.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.kubra.basemaster.engine.BitwiseAndSignedEngine.BitwiseOp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CalculationHistoryItem(
    val id: String,
    val category: String,
    val title: String,
    val inputSummary: String,
    val outputSummary: String,
    val timestamp: String
)

private object LocalEngineeringSolver {

    fun trySolveQuestion(questionText: String): String? {
        val cleaned = questionText.trim()
        if (cleaned.isBlank()) return null

        val norm = normalizeTr(cleaned)

        // 1. 2'ye Tümleyen & Bitwise Soruları
        solveTwosComplementOrBitwise(cleaned, norm)?.let { return it }

        // 2. ADC & Gerilim Bölücü Soruları
        solveAdcOrVoltageDivider(cleaned, norm)?.let { return it }

        // 3. UART Zamanlama & Direnç / SMD Soruları
        solveUartOrResistor(cleaned, norm)?.let { return it }

        // 4. Binary / Octal / Hex -> Decimal Dönüşüm Soruları
        solveBaseConversion(cleaned, norm)?.let { return it }

        return null
    }

    private fun solveTwosComplementOrBitwise(raw: String, norm: String): String? {
        val mentionsTwos = norm.contains("2'ye tumleyen") ||
                norm.contains("2 ye tumleyen") ||
                norm.contains("ikiye tumleyen") ||
                norm.contains("twos complement") ||
                norm.contains("2s complement")

        val mentionsBitwise = norm.contains("bitwise") ||
                norm.contains("and") ||
                norm.contains("xor") ||
                norm.contains("nand") ||
                norm.contains("nor") ||
                norm.contains("shl") ||
                norm.contains("shr") ||
                norm.contains("<<") ||
                norm.contains(">>") ||
                norm.contains("kaydirma")

        val width = extractBitWidth(norm) ?: 8

        if (mentionsBitwise) {
            val isNand = norm.contains("nand")
            val isNor = norm.contains("nor")

            val op: BitwiseOp? = when {
                isNand -> BitwiseOp.AND
                isNor -> BitwiseOp.OR
                norm.contains("xor") || norm.contains("^") -> BitwiseOp.XOR
                norm.contains("<<") || norm.contains("shl") || norm.contains("sola kaydir") -> BitwiseOp.SHL
                norm.contains(">>") || norm.contains("shr") || norm.contains("saga kaydir") -> BitwiseOp.SHR
                norm.contains("not") || norm.contains("~") -> BitwiseOp.NOT
                norm.contains(" or ") || norm.startsWith("or ") || norm.contains("|") -> BitwiseOp.OR
                norm.contains("and") || norm.contains("&") -> BitwiseOp.AND
                else -> null
            }

            if (op != null) {
                val nums = extractSignedLongs(raw)
                if (op == BitwiseOp.NOT && nums.isNotEmpty()) {
                    val a = nums[0]
                    val (resDec, resBin) = BitwiseAndSignedEngine.computeBitwise(op, a, 0L, width)
                    return buildString {
                        appendLine("✅ Bitwise NOT ($width-bit) Sonucu: $resDec")
                        appendLine("• Girdi A: $a")
                        append("• İkili ($width-bit): $resBin")
                    }
                } else if (nums.size >= 2) {
                    val a = nums[0]
                    val b = nums[1]
                    val (rawDec, _) = BitwiseAndSignedEngine.computeBitwise(op, a, b, width)
                    val mask = if (width >= 64) -1L else ((1L shl width) - 1L)
                    val finalDec = if (isNand || isNor) (rawDec.inv() and mask) else rawDec
                    val finalBin = finalDec.toUInt().toString(2).padStart(width, '0').takeLast(width)
                    val opLabel = when {
                        isNand -> "NAND"
                        isNor -> "NOR"
                        else -> op.name
                    }
                    return buildString {
                        appendLine("✅ Bitwise $opLabel ($width-bit) Sonucu: $finalDec")
                        appendLine("• İşlem: $a $opLabel $b")
                        append("• İkili ($width-bit): $finalBin")
                    }
                }
            }
        }

        if (mentionsTwos) {
            val value = extractSignedLongs(raw).firstOrNull() ?: return null
            val analysis = BitwiseAndSignedEngine.analyzeSigned(value, width)
            return buildString {
                appendLine("✅ $width-Bit 2'ye Tümleyen Sonucu: ${analysis.twosComplementBin} (Hex: 0x${analysis.twosComplementHex})")
                appendLine("• Sayı: $value | Genişlik: ${analysis.bitWidth}-bit")
                appendLine("• İşaret-Büyüklük (Sign-Mag): ${analysis.signMagnitudeBin}")
                appendLine("• 1'e Tümleyen: ${analysis.onesComplementBin}")
                append("• Aralık Durumu: ${if (analysis.isInRange) "$width-bit işaretli aralıkta geçerli" else "Uyarı: $width-bit sınır dışı"}")
            }
        }

        return null
    }

    private fun solveAdcOrVoltageDivider(raw: String, norm: String): String? {
        val isAdc = norm.contains("adc") || norm.contains("lsb") || norm.contains("dijital kod")
        val isDivider = norm.contains("bolucu") || norm.contains("divider") || norm.contains("vout") || norm.contains("r1") || norm.contains("r2")

        if (!isAdc && !isDivider) return null

        val voltages = extractVoltages(raw)
        val bits = extractBitWidth(norm) ?: 12

        if (isAdc) {
            val vRef = voltages.firstOrNull() ?: 3.3
            val vIn = if (voltages.size >= 2) voltages[1] else (vRef / 2.0)
            val adc = ElectronicsEngine.calculateAdc(bits = bits, vRef = vRef, vIn = vIn)
            if (adc != null) {
                return buildString {
                    appendLine("✅ ADC Hesabı ($bits-bit, Vref=${fmt(vRef)}V, Vin=${fmt(vIn)}V)")
                    appendLine("• 1 LSB Adımı: ${fmt(adc.stepVoltageMv, 4)} mV (${fmt(adc.stepVoltageV, 6)} V)")
                    appendLine("• Dijital Çıkış Kodu: ${adc.digitalCode} / ${adc.maxCode}")
                    append("• Karşılık Gelen Gerilim: ${fmt(adc.reconstructedVoltageV, 4)} V")
                }
            }
        }

        if (isDivider && voltages.size >= 2) {
            val vin = voltages[0]
            val targetVout = voltages[1]
            val series = if (norm.contains("e12")) ResistorSeries.E12 else ResistorSeries.E24
            val match = ElectronicsEngine.findBestVoltageDivider(
                vin = vin,
                targetVout = targetVout,
                series = series
            )
            if (match != null) {
                return buildString {
                    appendLine("✅ Gerilim Bölücü Eşleştirme (${series.label})")
                    appendLine("• Giriş / Hedef Çıkış: Vin=${fmt(vin)}V → Hedef Vout=${fmt(targetVout)}V")
                    appendLine("• Seçilen Dirençler: R1=${match.formattedR1} (üst), R2=${match.formattedR2} (alt/GND)")
                    append("• Gerçek Çıkış: ${fmt(match.actualVout, 4)} V (Hata: %${fmt(match.errorPercent, 2)})")
                }
            }
        }

        return null
    }

    private fun solveUartOrResistor(raw: String, norm: String): String? {
        val isUart = norm.contains("uart") || norm.contains("baud") || norm.contains("bps")
        val isResistor = norm.contains("diren") || norm.contains("ohm") || norm.contains("smd") || norm.contains("renk")

        if (isUart) {
            val nums = extractDoubles(raw)
            val clockMhz = nums.firstOrNull { it in 0.1..1000.0 } ?: 16.0
            val baud = nums.firstOrNull { it >= 300.0 } ?: 115200.0
            val timing = ElectronicsEngine.calculateSerialTiming(
                clockMhz = clockMhz,
                targetBaud = baud
            )
            if (timing != null) {
                return buildString {
                    appendLine("✅ UART Zamanlama Hesabı (Saat=${fmt(clockMhz)} MHz, Hedef=${fmt(baud, 0)} bps)")
                    appendLine("• Gerçek Baud: ${fmt(timing.uartActualBaud, 1)} bps")
                    appendLine("• Hata Oranı: %${fmt(timing.uartErrorPercent, 2)}")
                    append("• 1 Bit Süresi: ${fmt(timing.uartBitPeriodUs, 2)} µs")
                }
            }
        }

        if (isResistor) {
            val smdMatch = Regex("""\b([0-9]{2}[rR][0-9]{1,2}|[0-9]{3,4}|[0-9]{2}[A-Za-z])\b""")
                .find(raw)
                ?.value
            if (smdMatch != null) {
                val decoded = ElectronicsEngine.decodeSmdCode(smdMatch)
                if (decoded != null) {
                    return buildString {
                        appendLine("✅ SMD Direnç Kodu ($smdMatch): ${decoded.formattedValue}")
                        decoded.tolerancePercent?.let {
                            append("• Tolerans: ±%$it")
                        }
                    }
                }
            }
        }

        return null
    }

    private fun solveBaseConversion(raw: String, norm: String): String? {
        val base = when {
            norm.contains("binary") || norm.contains("ikilik") || norm.contains("taban 2") || norm.contains("2 taban") || norm.contains("0b") -> 2
            norm.contains("hex") || norm.contains("onaltilik") || norm.contains("taban 16") || norm.contains("16 taban") || norm.contains("0x") -> 16
            norm.contains("octal") || norm.contains("sekizlik") || norm.contains("taban 8") || norm.contains("8 taban") || norm.contains("0o") -> 8
            else -> return null
        }

        val token = extractTokenForBase(raw, base) ?: return null
        val clean = token
            .removePrefix("0b").removePrefix("0B")
            .removePrefix("0x").removePrefix("0X")
            .removePrefix("0o").removePrefix("0O")
            .replace("_", "")
            .trim()

        if (clean.isEmpty() || !isValidDigits(clean, base)) return null
        val dec = clean.toLongOrNull(base) ?: return null

        val steps = clean.mapIndexed { idx, ch ->
            val exp = clean.length - 1 - idx
            val dVal = ch.toString().toInt(base)
            val term = dVal * powLong(base, exp)
            "($dVal×$base^$exp=$term)"
        }.joinToString(" + ")

        val baseTitle = when (base) {
            2 -> "Binary (Taban 2)"
            16 -> "Hex (Taban 16)"
            else -> "Octal (Taban 8)"
        }

        return buildString {
            appendLine("✅ $baseTitle → Ondalık (Taban 10): $dec")
            appendLine("• İfade: $clean")
            appendLine("• Açılım: $steps")
            append("• BIN=${java.lang.Long.toBinaryString(dec)} | OCT=${java.lang.Long.toOctalString(dec)} | HEX=${java.lang.Long.toHexString(dec).uppercase()}")
        }
    }

    private fun extractTokenForBase(text: String, base: Int): String? {
        val prefixPattern = when (base) {
            2 -> Regex("""\b0[bB][01_]+\b""")
            16 -> Regex("""\b0[xX][0-9a-fA-F_]+\b""")
            else -> Regex("""\b0[oO][0-7_]+\b""")
        }
        prefixPattern.find(text)?.value?.let { return it }

        val candidates = Regex("""\b[0-9a-fA-F_]{1,16}\b""")
            .findAll(text)
            .map { it.value.replace("_", "") }
            .filter { isValidDigits(it, base) }
            .toList()

        if (candidates.isEmpty()) return null
        if (base == 16) {
            candidates.firstOrNull { token -> token.any { it.isLetter() } }?.let { return it }
        }
        return candidates.first()
    }

    private fun isValidDigits(value: String, base: Int): Boolean = when (base) {
        2 -> value.all { it == '0' || it == '1' }
        8 -> value.all { it in '0'..'7' }
        16 -> value.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
        else -> false
    }

    private fun extractBitWidth(norm: String): Int? {
        val match = Regex("""\b(4|8|10|12|16|32)\s*-?\s*bit\b""").find(norm)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun extractSignedLongs(text: String): List<Long> =
        Regex("""-?\b\d+\b""").findAll(text).mapNotNull { it.value.toLongOrNull() }.toList()

    private fun extractDoubles(text: String): List<Double> =
        Regex("""\b\d+(?:[.,]\d+)?\b""")
            .findAll(text)
            .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
            .toList()

    private fun extractVoltages(text: String): List<Double> {
        val withUnit = Regex("""\b(\d+(?:[.,]\d+)?)\s*[vV]\b""")
            .findAll(text)
            .mapNotNull { it.groupValues[1].replace(',', '.').toDoubleOrNull() }
            .toList()
        return withUnit.ifEmpty { extractDoubles(text) }
    }

    private fun powLong(base: Int, exp: Int): Long {
        var acc = 1L
        repeat(exp) { acc *= base.toLong() }
        return acc
    }

    private fun fmt(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private fun normalizeTr(text: String): String = text.lowercase()
        .replace('ı', 'i')
        .replace('ö', 'o')
        .replace('ü', 'u')
        .replace('ş', 's')
        .replace('ç', 'c')
        .replace('ğ', 'g')
}

object StudyAndExportEngine {

    fun currentTimestamp(): String {
        return SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
    }

    /**
     * Geçmişteki hesaplamaları .csv veya .txt olarak kaydedip paylaşım Intent'i döndürür.
     */
    fun exportHistory(
        context: Context,
        items: List<CalculationHistoryItem>,
        asCsv: Boolean
    ): Intent? {
        if (items.isEmpty()) return null

        val exportDir = File(context.filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val ext = if (asCsv) "csv" else "txt"
        val file = File(exportDir, "BaseMaster_Log_$stamp.$ext")

        val content = if (asCsv) {
            buildString {
                appendLine("Tarih,Kategori,Arac,Girdi,Cikti")
                items.forEach { item ->
                    fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
                    appendLine(
                        listOf(
                            esc(item.timestamp),
                            esc(item.category),
                            esc(item.title),
                            esc(item.inputSummary),
                            esc(item.outputSummary)
                        ).joinToString(",")
                    )
                }
            }
        } else {
            buildString {
                appendLine("=== Mühendis Defteri - Mühendislik Hesaplama Kayıtları ===")
                appendLine()
                items.forEach { item ->
                    appendLine("[${item.timestamp}] (${item.category}) ${item.title}")
                    appendLine("  Girdi : ${item.inputSummary}")
                    appendLine("  Çıktı : ${item.outputSummary}")
                    appendLine()
                }
            }
        }

        file.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = if (asCsv) "text/csv" else "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Taranan metin veya sınav sorusu için yerel özet / adım adım çözüm taslağı üretir.
     * (İsteğe bağlı Gemini API anahtarı eklendiğinde bulut yanıtıyla zenginleştirilebilir.)
     */
    fun generateStudyAssistantResponse(
        sourceText: String,
        mode: String
    ): String {
        val clean = sourceText.trim()
        if (clean.isEmpty()) {
            return "Önce taranan metni yapıştırın veya bir soru/not girin."
        }

        if (mode != "LAB_SUMMARY") {
            LocalEngineeringSolver.trySolveQuestion(clean)?.let { solved ->
                return solved
            }
        }

        val sentences = clean
            .replace("\n", " ")
            .split(Regex("""(?<=[.!?])\s+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val numbers = Regex("""(0x[0-9A-Fa-f]+|-?\d+(\.\d+)?|[01]{4,})""")
            .findAll(clean)
            .map { it.value }
            .distinct()
            .toList()

        return when (mode) {
            "LAB_SUMMARY" -> buildString {
                appendLine("📋 Lab / Föy Özeti")
                appendLine("• Temel Noktalar: ${sentences.take(3).joinToString(" ").ifEmpty { clean.take(180) }}")
                if (numbers.isNotEmpty()) {
                    appendLine("• Tespit Edilen Değerler / Parametreler: ${numbers.joinToString(", ")}")
                }
                appendLine("• Kontrol Listesi: Birimleri (V, mA, MHz, Hz), referans gerilimleri ve maske/bit sınırlarını doğrulayın.")
            }
            else -> buildString {
                appendLine("🧠 Adım Adım Soru / İfade Çözüm Rehberi")
                appendLine("1. Verilenleri Ayıkla: ${if (numbers.isNotEmpty()) numbers.joinToString(", ") else "Metindeki tanımlı parametreleri listeleyin."}")
                appendLine("2. İlgili Formülü / Kuralı Seç: İfade sayısal dönüşüm ise taban/bit genişliğini, devre/ADC/UART ise temel bağıntıyı belirleyin.")
                appendLine("3. Adım Adım Uygula: Ara sonuçları yuvarlamadan taşıyın ve son değerin fiziksel/mantıksal anlamını kontrol edin.")
            }
        }
    }
}