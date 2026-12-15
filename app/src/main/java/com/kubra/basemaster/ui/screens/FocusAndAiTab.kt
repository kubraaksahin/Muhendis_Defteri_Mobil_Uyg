package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kubra.basemaster.engine.CalculationHistoryItem
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusTimerSection() {
    var presetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    var customMinutesInput by remember { mutableStateOf("25") }
    var customSecondsInput by remember { mutableStateOf("00") }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (remainingSeconds == 0) {
            isRunning = false
        }
    }

    fun applyDuration(minutes: Int, seconds: Int = 0) {
        val safeMinutes = minutes.coerceIn(0, 999)
        val safeSeconds = seconds.coerceIn(0, 59)
        val total = (safeMinutes * 60 + safeSeconds).coerceAtLeast(1)
        isRunning = false
        presetMinutes = if (safeSeconds == 0) safeMinutes else -1
        remainingSeconds = total
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Derin Çalışma & Pomodoro Sayacı",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(25, 45, 50).forEach { m ->
                    FilterChip(
                        selected = presetMinutes == m,
                        onClick = {
                            customMinutesInput = m.toString()
                            customSecondsInput = "00"
                            applyDuration(m, 0)
                        },
                        label = { Text("$m dk") }
                    )
                }
                FilterChip(
                    selected = presetMinutes == 5,
                    onClick = {
                        customMinutesInput = "5"
                        customSecondsInput = "00"
                        applyDuration(5, 0)
                    },
                    label = { Text("5 dk Mola") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customMinutesInput,
                    onValueChange = { input ->
                        customMinutesInput = input.filter { it.isDigit() }.take(3)
                    },
                    label = { Text("Dakika") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customSecondsInput,
                    onValueChange = { input ->
                        customSecondsInput = input.filter { it.isDigit() }.take(2)
                    },
                    label = { Text("Saniye") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val m = customMinutesInput.toIntOrNull() ?: 0
                        val s = customSecondsInput.toIntOrNull() ?: 0
                        applyDuration(m, s)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Ayarla")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val nextSec = (remainingSeconds - 60).coerceAtLeast(1)
                        isRunning = false
                        remainingSeconds = nextSec
                    }
                ) {
                    Text("-1 dk")
                }
                OutlinedButton(
                    onClick = {
                        val nextSec = (remainingSeconds + 60).coerceAtMost(999 * 60 + 59)
                        isRunning = false
                        remainingSeconds = nextSec
                    }
                ) {
                    Text("+1 dk")
                }
            }

            Text(
                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                style = MaterialTheme.typography.displayMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { isRunning = !isRunning }) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) "Duraklat" else "Başlat")
                }
                OutlinedButton(
                    onClick = {
                        val m = customMinutesInput.toIntOrNull()
                            ?: if (presetMinutes > 0) presetMinutes else 25
                        val s = customSecondsInput.toIntOrNull() ?: 0
                        applyDuration(m, s)
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sıfırla")
                }
            }
        }
    }
}

@Composable
fun AiAssistantAndHistoryTab(
    historyItems: List<CalculationHistoryItem>,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Kaldırılan bölümler (AI Asistan ve Hesaplama Geçmişi) temizlendi; PDF Scanner (PdfScannerTab.kt) etkilenmedi.
    }
}