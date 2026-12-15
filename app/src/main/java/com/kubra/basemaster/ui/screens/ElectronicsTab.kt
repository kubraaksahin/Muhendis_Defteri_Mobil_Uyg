package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kubra.basemaster.engine.ElectronicsEngine
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private enum class ElectronicsSubTool(val label: String) {
    BUS_TIMING("UART / I2C / SPI"),
    RESISTOR_SMD("Direnç & SMD"),
    ADC_DIVIDER("ADC & Bölücü"),
    PWM_CALC("PWM")
}

private data class ResistorBandOption(
    val name: String,
    val color: Color,
    val digit: Int?,
    val multiplier: Double?,
    val tolerance: Double?,
    val ppm: Int?
)

private val resistorBandOptions = listOf(
    ResistorBandOption("Siyah", Color(0xFF27272A), 0, 1.0, null, 250),
    ResistorBandOption("Kahverengi", Color(0xFF78350F), 1, 10.0, 1.0, 100),
    ResistorBandOption("Kırmızı", Color(0xFFDC2626), 2, 100.0, 2.0, 50),
    ResistorBandOption("Turuncu", Color(0xFFEA580C), 3, 1_000.0, null, 15),
    ResistorBandOption("Sarı", Color(0xFFEAB308), 4, 10_000.0, null, 25),
    ResistorBandOption("Yeşil", Color(0xFF16A34A), 5, 100_000.0, 0.5, 20),
    ResistorBandOption("Mavi", Color(0xFF2563EB), 6, 1_000_000.0, 0.25, 10),
    ResistorBandOption("Mor", Color(0xFF9333EA), 7, 10_000_000.0, 0.1, 5),
    ResistorBandOption("Gri", Color(0xFF6B7280), 8, 100_000_000.0, 0.05, 1),
    ResistorBandOption("Beyaz", Color(0xFFF4F4F5), 9, 1_000_000_000.0, null, null),
    ResistorBandOption("Altın", Color(0xFFD4AF37), null, 0.1, 5.0, null),
    ResistorBandOption("Gümüş", Color(0xFF9CA3AF), null, 0.01, 10.0, null),
    ResistorBandOption("Renksiz", Color(0xFF332752), null, null, 20.0, null)
)

private val eia96CodeMap = mapOf(
    "01" to 100.0, "02" to 102.0, "03" to 105.0, "04" to 107.0, "05" to 110.0, "06" to 113.0,
    "07" to 115.0, "08" to 118.0, "09" to 121.0, "10" to 124.0, "11" to 127.0, "12" to 130.0,
    "13" to 133.0, "14" to 137.0, "15" to 140.0, "16" to 143.0, "17" to 147.0, "18" to 150.0,
    "19" to 154.0, "20" to 158.0, "21" to 162.0, "22" to 165.0, "23" to 169.0, "24" to 174.0,
    "25" to 178.0, "26" to 182.0, "27" to 187.0, "28" to 191.0, "29" to 196.0, "30" to 200.0,
    "31" to 205.0, "32" to 210.0, "33" to 215.0, "34" to 221.0, "35" to 226.0, "36" to 232.0,
    "37" to 237.0, "38" to 243.0, "39" to 249.0, "40" to 255.0, "41" to 261.0, "42" to 267.0,
    "43" to 274.0, "44" to 280.0, "45" to 287.0, "46" to 294.0, "47" to 301.0, "48" to 309.0,
    "49" to 316.0, "50" to 324.0, "51" to 332.0, "52" to 340.0, "53" to 348.0, "54" to 357.0,
    "55" to 365.0, "56" to 374.0, "57" to 383.0, "58" to 392.0, "59" to 402.0, "60" to 412.0,
    "61" to 422.0, "62" to 432.0, "63" to 442.0, "64" to 453.0, "65" to 464.0, "66" to 475.0,
    "67" to 487.0, "68" to 499.0, "69" to 511.0, "70" to 523.0, "71" to 536.0, "72" to 549.0,
    "73" to 562.0, "74" to 576.0, "75" to 590.0, "76" to 604.0, "77" to 619.0, "78" to 634.0,
    "79" to 649.0, "80" to 665.0, "81" to 681.0, "82" to 698.0, "83" to 715.0, "84" to 732.0,
    "85" to 750.0, "86" to 768.0, "87" to 787.0, "88" to 806.0, "89" to 825.0, "90" to 845.0,
    "91" to 866.0, "92" to 887.0, "93" to 909.0, "94" to 931.0, "95" to 953.0, "96" to 976.0
)

private val eia96MultMap = mapOf(
    'Z' to 0.001,
    'Y' to 0.01,
    'R' to 0.1,
    'X' to 0.1,
    'A' to 1.0,
    'B' to 10.0,
    'C' to 100.0,
    'D' to 1_000.0,
    'E' to 10_000.0,
    'F' to 100_000.0
)

private val e24Series = listOf(
    1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0,
    3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1
)

private fun sanitizeIntegerInput(raw: String): String {
    return raw.filter { it.isDigit() }
}

private fun hasInvalidIntegerChar(raw: String): Boolean {
    return raw.any { !it.isDigit() }
}

private fun sanitizeDecimalInput(raw: String): String {
    val builder = StringBuilder()
    var hasDecimalSep = false
    for (ch in raw) {
        when {
            ch.isDigit() -> builder.append(ch)
            (ch == '.' || ch == ',') && !hasDecimalSep -> {
                builder.append(ch)
                hasDecimalSep = true
            }
        }
    }
    return builder.toString()
}

private fun hasInvalidDecimalChar(raw: String): Boolean {
    var hasDecimalSep = false
    for (ch in raw) {
        when {
            ch.isDigit() -> Unit
            (ch == '.' || ch == ',') && !hasDecimalSep -> hasDecimalSep = true
            else -> return true
        }
    }
    return false
}

private fun sanitizeSmdCodeInput(raw: String): String {
    return raw.filter { it.isLetterOrDigit() || it == '.' || it == ',' }
}

private fun nearestE24(rawValue: Double): Double {
    if (rawValue <= 0.0 || rawValue.isNaN() || rawValue.isInfinite()) return 1.0
    val exponent = kotlin.math.floor(kotlin.math.log10(rawValue)).toInt()
    val scale = 10.0.pow(exponent)
    val normalized = rawValue / scale
    val bestMantissa = e24Series.minByOrNull { abs(it - normalized) } ?: 1.0
    val candidate = bestMantissa * scale
    return if (abs(10.0 - normalized) < abs(bestMantissa - normalized)) {
        10.0 * scale
    } else {
        candidate
    }
}

private fun formatResistance(ohms: Double): String {
    return when {
        ohms >= 1_000_000.0 -> String.format(Locale.US, "%.2f MΩ", ohms / 1_000_000.0)
        ohms >= 1_000.0 -> String.format(Locale.US, "%.2f kΩ", ohms / 1_000.0)
        else -> String.format(Locale.US, "%.2f Ω", ohms)
    }
}

private fun parseSmdCode(rawCode: String): Double? {
    val clean = rawCode.trim().uppercase(Locale.US).replace("Ω", "").replace("OHM", "")
    if (clean.isEmpty()) return null

    if (clean.contains('R')) {
        val replaced = clean.replace('R', '.')
        return replaced.toDoubleOrNull()
    }

    if (clean.length == 3 && clean.all { it.isDigit() }) {
        val base = clean.substring(0, 2).toDoubleOrNull() ?: return null
        val exp = clean[2].digitToInt()
        return base * 10.0.pow(exp)
    }

    if (clean.length == 4 && clean.all { it.isDigit() }) {
        val base = clean.substring(0, 3).toDoubleOrNull() ?: return null
        val exp = clean[3].digitToInt()
        return base * 10.0.pow(exp)
    }

    if (clean.length == 3 && clean.substring(0, 2).all { it.isDigit() } && clean[2].isLetter()) {
        val codePart = clean.substring(0, 2)
        val multChar = clean[2]
        val base = eia96CodeMap[codePart] ?: return null
        val mult = eia96MultMap[multChar] ?: return null
        return base * mult
    }

    return null
}

@Composable
private fun electronicsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF9D6BFF),
    unfocusedBorderColor = Color(0xFF3A2F5A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFF5F3FF),
    focusedLabelColor = Color(0xFFC084FC),
    unfocusedLabelColor = Color(0xFFA89EC9),
    cursorColor = Color(0xFFC084FC)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElectronicsTab(
    modifier: Modifier = Modifier
) {
    var selectedSubTool by remember { mutableStateOf(ElectronicsSubTool.BUS_TIMING) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0xFF211A36),
        labelColor = Color(0xFFD6CEEE),
        selectedContainerColor = Color(0xFF7C3AED),
        selectedLabelColor = Color.White
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Elektronik & Gömülü Araçlar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElectronicsSubTool.entries.forEach { tool ->
                            FilterChip(
                                selected = selectedSubTool == tool,
                                onClick = { selectedSubTool = tool },
                                label = {
                                    Text(
                                        text = tool.label,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = chipColors
                            )
                        }
                    }
                }
            }
        }

        when (selectedSubTool) {
            ElectronicsSubTool.BUS_TIMING -> item { BusTimingCalculatorCard() }
            ElectronicsSubTool.RESISTOR_SMD -> item { ResistorAndSmdCard() }
            ElectronicsSubTool.ADC_DIVIDER -> item { AdcAndDividerCard() }
            ElectronicsSubTool.PWM_CALC -> item { PwmCalculatorCard() }
        }
    }
}

@Composable
private fun PwmCalculatorCard() {
    var freqHzText by remember { mutableStateOf("") }
    var freqError by remember { mutableStateOf<String?>(null) }

    var dutyText by remember { mutableStateOf("") }
    var dutyError by remember { mutableStateOf<String?>(null) }

    var vHighText by remember { mutableStateOf("") }
    var vHighError by remember { mutableStateOf<String?>(null) }

    val freqHz = freqHzText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val dutyPercent = dutyText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val amplitudeV = vHighText.replace(',', '.').toDoubleOrNull() ?: 5.0

    val result = remember(freqHzText, dutyText, vHighText) {
        if (freqHz > 0.0) ElectronicsEngine.calculatePwm(freqHz, dutyPercent, amplitudeV) else null
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PWM Frekans & Duty Cycle Hesaplayıcı",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD8B4FE)
            )
            HorizontalDivider(color = Color(0xFF2D2248))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = freqHzText,
                    onValueChange = { raw ->
                        freqError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        freqHzText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("Frekans (Hz)") },
                    isError = freqError != null,
                    supportingText = {
                        freqError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dutyText,
                    onValueChange = { raw ->
                        dutyError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        dutyText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("Duty Cycle (%)") },
                    isError = dutyError != null,
                    supportingText = {
                        dutyError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = vHighText,
                onValueChange = { raw ->
                    vHighError = if (hasInvalidDecimalChar(raw)) {
                        "Sadece sayı girilebilir."
                    } else {
                        null
                    }
                    vHighText = sanitizeDecimalInput(raw)
                },
                label = { Text("Lojik Yüksek Gerilim (V)") },
                isError = vHighError != null,
                supportingText = {
                    vHighError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = electronicsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (result != null && (freqHzText.isNotBlank() || dutyText.isNotBlank())) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "Periyot (T): %.3f ms (%.1f µs)", result.periodMs, result.periodUs),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = String.format(Locale.US, "Yüksek Süre (Ton): %.3f ms (%%% .1f)", result.highTimeMs, result.dutyCyclePercent),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFC084FC)
                        )
                        Text(
                            text = String.format(Locale.US, "Düşük Süre (Toff): %.3f ms", result.lowTimeMs),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFE9D5FF)
                        )
                        if (vHighText.isNotBlank()) {
                            Text(
                                text = String.format(Locale.US, "Ortalama Gerilim (Vavg): %.3f V", result.averageVoltageV),
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFD6CEEE)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusTimingCalculatorCard() {
    var clockMhzText by remember { mutableStateOf("") }
    var clockError by remember { mutableStateOf<String?>(null) }

    var targetBaudText by remember { mutableStateOf("") }
    var baudError by remember { mutableStateOf<String?>(null) }

    var i2cKhzText by remember { mutableStateOf("") }
    var i2cError by remember { mutableStateOf<String?>(null) }

    var spiMhzText by remember { mutableStateOf("") }
    var spiError by remember { mutableStateOf<String?>(null) }

    val clockHz = (clockMhzText.replace(',', '.').toDoubleOrNull() ?: 16.0).coerceAtLeast(0.1) * 1_000_000.0
    val targetBaud = (targetBaudText.toDoubleOrNull() ?: 115200.0).coerceAtLeast(1.0)
    val i2cKhz = (i2cKhzText.replace(',', '.').toDoubleOrNull() ?: 400.0).coerceAtLeast(1.0)
    val spiMhz = (spiMhzText.replace(',', '.').toDoubleOrNull() ?: 4.0).coerceAtLeast(0.01)

    val brgDivider = (clockHz / (16.0 * targetBaud)).roundToInt().coerceAtLeast(1)
    val actualBaud = clockHz / (16.0 * brgDivider)
    val errorPercent = abs(actualBaud - targetBaud) / targetBaud * 100.0
    val uartBitUs = 1_000_000.0 / actualBaud
    val i2cBitUs = 1_000.0 / i2cKhz
    val spiBitNs = 1_000.0 / spiMhz

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "UART / I2C / SPI Zamanlama Hesaplayıcı",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD8B4FE)
            )
            HorizontalDivider(color = Color(0xFF2D2248))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clockMhzText,
                    onValueChange = { raw ->
                        clockError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        clockMhzText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("Saat (MHz)") },
                    isError = clockError != null,
                    supportingText = {
                        clockError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetBaudText,
                    onValueChange = { raw ->
                        baudError = if (hasInvalidIntegerChar(raw)) {
                            "Sadece tam sayı girilebilir."
                        } else {
                            null
                        }
                        targetBaudText = sanitizeIntegerInput(raw)
                    },
                    label = { Text("Hedef Baud") },
                    isError = baudError != null,
                    supportingText = {
                        baudError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = i2cKhzText,
                    onValueChange = { raw ->
                        i2cError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        i2cKhzText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("I2C (kHz)") },
                    isError = i2cError != null,
                    supportingText = {
                        i2cError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = spiMhzText,
                    onValueChange = { raw ->
                        spiError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        spiMhzText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("SPI (MHz)") },
                    isError = spiError != null,
                    supportingText = {
                        spiError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            val hasInput = clockMhzText.isNotBlank() ||
                    targetBaudText.isNotBlank() ||
                    i2cKhzText.isNotBlank() ||
                    spiMhzText.isNotBlank()

            if (hasInput) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (clockMhzText.isNotBlank() && targetBaudText.isNotBlank()) {
                            Text(
                                text = String.format(Locale.US, "Gerçek UART Baud: %.1f bps", actualBaud),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = String.format(Locale.US, "Baud Hata Oranı: %%%.2f", errorPercent),
                                fontFamily = FontFamily.Monospace,
                                color = if (errorPercent <= 2.0) Color(0xFFC084FC) else Color(0xFFFCA5A5)
                            )
                            Text(
                                text = String.format(Locale.US, "UART Bit Süresi: %.2f µs", uartBitUs),
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFE9D5FF)
                            )
                        }

                        if (i2cKhzText.isNotBlank()) {
                            Text(
                                text = String.format(Locale.US, "I2C Bit Süresi: %.2f µs", i2cBitUs),
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFE9D5FF)
                            )
                        }

                        if (spiMhzText.isNotBlank()) {
                            Text(
                                text = String.format(Locale.US, "SPI Bit Süresi: %.1f ns", spiBitNs),
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFE9D5FF)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResistorAndSmdCard() {
    var bandCount by remember { mutableIntStateOf(4) }
    var activeBandIndex by remember { mutableIntStateOf(0) }

    var b1Index by remember { mutableIntStateOf(1) }
    var b2Index by remember { mutableIntStateOf(0) }
    var b3Index by remember { mutableIntStateOf(0) }
    var multIndex by remember { mutableIntStateOf(2) }
    var tolIndex by remember { mutableIntStateOf(10) }
    var ppmIndex by remember { mutableIntStateOf(1) }

    var smdCode by remember { mutableStateOf("") }

    val activeBandIndices = when (bandCount) {
        4 -> listOf(0, 1, 2, 3)
        5 -> listOf(0, 1, 2, 3, 4)
        else -> listOf(0, 1, 2, 3, 4, 5)
    }

    if (activeBandIndex !in activeBandIndices) {
        activeBandIndex = 0
    }

    val currentSelectionIdx = when (activeBandIndex) {
        0 -> b1Index
        1 -> b2Index
        2 -> if (bandCount == 4) multIndex else b3Index
        3 -> if (bandCount == 4) tolIndex else multIndex
        4 -> tolIndex
        else -> ppmIndex
    }

    val bandLabels = when (bandCount) {
        4 -> listOf("Bant 1", "Bant 2", "Bant 3", "Bant 4")
        5 -> listOf("Bant 1", "Bant 2", "Bant 3", "Bant 4", "Bant 5")
        else -> listOf("Bant 1", "Bant 2", "Bant 3", "Bant 4", "Bant 5", "Bant 6")
    }

    val displayedBandOptions = remember(bandCount, activeBandIndex) {
        when {
            activeBandIndex == 0 || activeBandIndex == 1 ->
                resistorBandOptions.filter { it.digit != null }
            bandCount >= 5 && activeBandIndex == 2 ->
                resistorBandOptions.filter { it.digit != null }
            (bandCount == 4 && activeBandIndex == 2) ||
                    (bandCount == 5 && activeBandIndex == 3) ||
                    (bandCount == 6 && activeBandIndex == 3) ->
                resistorBandOptions.filter { it.multiplier != null }
            (bandCount == 4 && activeBandIndex == 3) ||
                    (bandCount == 5 && activeBandIndex == 4) ||
                    (bandCount == 6 && activeBandIndex == 4) ->
                resistorBandOptions.filter { it.tolerance != null }
            else ->
                resistorBandOptions.filter { it.ppm != null }
        }
    }

    val d1 = resistorBandOptions.getOrNull(b1Index)?.digit ?: 1
    val d2 = resistorBandOptions.getOrNull(b2Index)?.digit ?: 0
    val d3 = resistorBandOptions.getOrNull(b3Index)?.digit ?: 0
    val mult = resistorBandOptions.getOrNull(multIndex)?.multiplier ?: 100.0
    val tol = resistorBandOptions.getOrNull(tolIndex)?.tolerance ?: 5.0
    val ppm = resistorBandOptions.getOrNull(ppmIndex)?.ppm

    val resistanceOhms = if (bandCount == 4) {
        (d1 * 10 + d2).toDouble() * mult
    } else {
        (d1 * 100 + d2 * 10 + d3).toDouble() * mult
    }

    val visualSlots: List<Pair<String, Color>> = when (bandCount) {
        4 -> listOf(
            "1" to (resistorBandOptions.getOrNull(b1Index)?.color ?: Color(0xFF78350F)),
            "2" to (resistorBandOptions.getOrNull(b2Index)?.color ?: Color(0xFF27272A)),
            "3" to (resistorBandOptions.getOrNull(multIndex)?.color ?: Color(0xFFDC2626)),
            "4" to (resistorBandOptions.getOrNull(tolIndex)?.color ?: Color(0xFFD4AF37))
        )
        5 -> listOf(
            "1" to (resistorBandOptions.getOrNull(b1Index)?.color ?: Color(0xFF78350F)),
            "2" to (resistorBandOptions.getOrNull(b2Index)?.color ?: Color(0xFF27272A)),
            "3" to (resistorBandOptions.getOrNull(b3Index)?.color ?: Color(0xFF27272A)),
            "4" to (resistorBandOptions.getOrNull(multIndex)?.color ?: Color(0xFFDC2626)),
            "5" to (resistorBandOptions.getOrNull(tolIndex)?.color ?: Color(0xFFD4AF37))
        )
        else -> listOf(
            "1" to (resistorBandOptions.getOrNull(b1Index)?.color ?: Color(0xFF78350F)),
            "2" to (resistorBandOptions.getOrNull(b2Index)?.color ?: Color(0xFF27272A)),
            "3" to (resistorBandOptions.getOrNull(b3Index)?.color ?: Color(0xFF27272A)),
            "4" to (resistorBandOptions.getOrNull(multIndex)?.color ?: Color(0xFFDC2626)),
            "5" to (resistorBandOptions.getOrNull(tolIndex)?.color ?: Color(0xFFD4AF37)),
            "6" to (resistorBandOptions.getOrNull(ppmIndex)?.color ?: Color(0xFF78350F))
        )
    }

    val parsedSmdOhms = remember(smdCode) { parseSmdCode(smdCode) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Direnç Renk Kodu Çözücü",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8B4FE)
                )
                HorizontalDivider(color = Color(0xFF2D2248))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5, 6).forEach { count ->
                        FilterChip(
                            selected = bandCount == count,
                            onClick = {
                                bandCount = count
                                if (activeBandIndex >= count) activeBandIndex = 0
                            },
                            label = { Text("$count Bant", maxLines = 1, softWrap = false) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF211A36),
                                labelColor = Color(0xFFD6CEEE),
                                selectedContainerColor = Color(0xFF5B5275),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    visualSlots.forEachIndexed { idx, (numLabel, colorVal) ->
                        val isSelected = activeBandIndex == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 36.dp, height = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorVal)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color(0xFF4A3D6E),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { activeBandIndex = idx }
                        ) {
                            Text(
                                text = numLabel,
                                color = if (colorVal == Color(0xFFF4F4F5) || colorVal == Color(0xFFEAB308) || colorVal == Color(0xFFD4AF37)) {
                                    Color(0xFF141022)
                                } else {
                                    Color.White
                                },
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Düzenlenen Bant:", color = Color(0xFFD6CEEE))
                    Text("${activeBandIndex + 1}. Bant", color = Color.White, fontWeight = FontWeight.Bold)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bandLabels.forEachIndexed { idx, bLabel ->
                        FilterChip(
                            selected = activeBandIndex == idx,
                            onClick = { activeBandIndex = idx },
                            label = { Text(bLabel, maxLines = 1, softWrap = false) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF211A36),
                                labelColor = Color(0xFFD6CEEE),
                                selectedContainerColor = Color(0xFF5B5275),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayedBandOptions.forEach { option ->
                        val globalIdx = resistorBandOptions.indexOf(option)
                        val isSelected = currentSelectionIdx == globalIdx
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                when (activeBandIndex) {
                                    0 -> b1Index = globalIdx
                                    1 -> b2Index = globalIdx
                                    2 -> if (bandCount == 4) multIndex = globalIdx else b3Index = globalIdx
                                    3 -> if (bandCount == 4) tolIndex = globalIdx else multIndex = globalIdx
                                    4 -> tolIndex = globalIdx
                                    else -> ppmIndex = globalIdx
                                }
                            },
                            label = { Text(option.name, maxLines = 1, softWrap = false) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF1A142C),
                                labelColor = Color(0xFFE9D5FF),
                                selectedContainerColor = Color(0xFF5B5275),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Değer: ${formatResistance(resistanceOhms)}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = String.format(Locale.US, "Tolerans: ±%%%.1f", tol),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFD6CEEE)
                        )
                        if (bandCount == 6 && ppm != null) {
                            Text(
                                text = "Sıcaklık Katsayısı: $ppm ppm/K",
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFC084FC)
                            )
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SMD Kod Çözücü",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8B4FE)
                )
                HorizontalDivider(color = Color(0xFF2D2248))

                OutlinedTextField(
                    value = smdCode,
                    onValueChange = { smdCode = sanitizeSmdCodeInput(it) },
                    label = { Text("SMD Kodu") },
                    singleLine = true,
                    colors = electronicsFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = parsedSmdOhms?.let { "Değer: ${formatResistance(it)}" }
                            ?: "SMD kodu girin.",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdcAndDividerCard() {
    var vRefText by remember { mutableStateOf("") }
    var vRefError by remember { mutableStateOf<String?>(null) }

    var adcBits by remember { mutableIntStateOf(10) }
    var adcRawSlider by remember { mutableFloatStateOf(0f) }

    var vInText by remember { mutableStateOf("") }
    var vInError by remember { mutableStateOf<String?>(null) }

    var vOutTargetText by remember { mutableStateOf("") }
    var vOutError by remember { mutableStateOf<String?>(null) }

    var r2FixedText by remember { mutableStateOf("") }
    var r2Error by remember { mutableStateOf<String?>(null) }

    val vRef = (vRefText.replace(',', '.').toDoubleOrNull() ?: 5.0).coerceAtLeast(0.001)
    val maxCounts = (2.0.pow(adcBits) - 1.0).toInt().coerceAtLeast(1)
    val clampedRaw = adcRawSlider.roundToInt().coerceIn(0, maxCounts)
    val stepVolts = vRef / (maxCounts + 1)
    val measuredVoltage = (clampedRaw.toDouble() / maxCounts) * vRef

    val vIn = (vInText.replace(',', '.').toDoubleOrNull() ?: 12.0).coerceAtLeast(0.01)
    val vOutTarget = (vOutTargetText.replace(',', '.').toDoubleOrNull() ?: 3.3).coerceIn(0.01, vIn - 0.01)
    val r2 = (r2FixedText.replace(',', '.').toDoubleOrNull() ?: 10000.0).coerceAtLeast(1.0)
    val idealR1 = r2 * ((vIn / vOutTarget) - 1.0)
    val e24R1 = nearestE24(idealR1)
    val actualVOut = vIn * (r2 / (e24R1 + r2))

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ADC Çözünürlük & Gerilim Bölücü (E24)",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD8B4FE)
            )
            HorizontalDivider(color = Color(0xFF2D2248))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8, 10, 12).forEach { bits ->
                    FilterChip(
                        selected = adcBits == bits,
                        onClick = {
                            adcBits = bits
                            val newMax = (2.0.pow(bits) - 1.0).toFloat()
                            if (adcRawSlider > newMax) adcRawSlider = newMax
                        },
                        label = { Text("$bits-bit", maxLines = 1, softWrap = false) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF211A36),
                            labelColor = Color(0xFFD6CEEE),
                            selectedContainerColor = Color(0xFF7C3AED),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            OutlinedTextField(
                value = vRefText,
                onValueChange = { raw ->
                    vRefError = if (hasInvalidDecimalChar(raw)) {
                        "Sadece sayı girilebilir."
                    } else {
                        null
                    }
                    vRefText = sanitizeDecimalInput(raw)
                },
                label = { Text("Referans Gerilimi Vref (V)") },
                isError = vRefError != null,
                supportingText = {
                    vRefError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = electronicsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Ham ADC Değeri: $clampedRaw / $maxCounts",
                color = Color(0xFFE9D5FF),
                fontFamily = FontFamily.Monospace
            )
            Slider(
                value = clampedRaw.toFloat(),
                onValueChange = { adcRawSlider = it },
                valueRange = 0f..maxCounts.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFC084FC),
                    activeTrackColor = Color(0xFF7C3AED),
                    inactiveTrackColor = Color(0xFF2B2145)
                )
            )

            val hasAdcInput = vRefText.isNotBlank()

            if (hasAdcInput) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "Ölçülen Gerilim: %.3f V", measuredVoltage),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = String.format(Locale.US, "1 LSB Adımı: %.4f V (%.2f mV)", stepVolts, stepVolts * 1000.0),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFD6CEEE)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF2D2248))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = vInText,
                    onValueChange = { raw ->
                        vInError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        vInText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("Vin (V)") },
                    isError = vInError != null,
                    supportingText = {
                        vInError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vOutTargetText,
                    onValueChange = { raw ->
                        vOutError = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        vOutTargetText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("Hedef Vout (V)") },
                    isError = vOutError != null,
                    supportingText = {
                        vOutError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = r2FixedText,
                    onValueChange = { raw ->
                        r2Error = if (hasInvalidDecimalChar(raw)) {
                            "Sadece sayı girilebilir."
                        } else {
                            null
                        }
                        r2FixedText = sanitizeDecimalInput(raw)
                    },
                    label = { Text("R2 (Ω)") },
                    isError = r2Error != null,
                    supportingText = {
                        r2Error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = electronicsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            val hasDividerInput = vInText.isNotBlank() &&
                    vOutTargetText.isNotBlank() &&
                    r2FixedText.isNotBlank()

            if (hasDividerInput) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1733)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "İdeal R1: ${formatResistance(idealR1)} → E24 R1: ${formatResistance(e24R1)}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = String.format(Locale.US, "E24 ile Gerçek Vout: %.3f V", actualVOut),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFC084FC)
                        )
                    }
                }
            }
        }
    }
}