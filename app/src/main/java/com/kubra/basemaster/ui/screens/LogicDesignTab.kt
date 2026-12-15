package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.kubra.basemaster.engine.CanonicalFormMode
import com.kubra.basemaster.engine.LogicDesignEngine

private fun activeVariableLetters(varCount: Int): List<Char> {
    return when (varCount) {
        2 -> listOf('A', 'B')
        4 -> listOf('A', 'B', 'C', 'D')
        else -> listOf('A', 'B', 'C')
    }
}

private fun normalizeVariablesCaseInsensitive(raw: String, varCount: Int): String {
    val allowedVars = activeVariableLetters(varCount)
    return buildString(raw.length) {
        for (ch in raw) {
            val matchedVar = allowedVars.firstOrNull { target ->
                ch.toString().equals(target.toString(), ignoreCase = true)
            }
            if (matchedVar != null) {
                append(matchedVar)
            } else {
                append(ch)
            }
        }
    }
}

@Composable
private fun logicExpressionFieldColors() = OutlinedTextFieldDefaults.colors(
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
fun LogicDesignTab() {
    var expressionInput by remember { mutableStateOf("") }
    var selectedVarCount by remember { mutableIntStateOf(3) }
    var selectedFormMode by remember { mutableStateOf(CanonicalFormMode.MINTERM) }

    val normalizedExpression = remember(expressionInput, selectedVarCount) {
        normalizeVariablesCaseInsensitive(expressionInput, selectedVarCount)
    }

    val analysis = remember(normalizedExpression, selectedVarCount) {
        LogicDesignEngine.analyzeExpression(normalizedExpression, selectedVarCount)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF161124)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Boolean Sadeleştirici, Doğruluk Tablosu & K-Map",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Operatörler: & (VE), | (VEYA), ! veya ' (DEĞİL), ^ (XOR)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC7BFE0)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { count ->
                            FilterChip(
                                selected = selectedVarCount == count,
                                onClick = { selectedVarCount = count },
                                label = { Text("$count Değişken") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0xFF211A36),
                                    labelColor = Color(0xFFD6CEEE),
                                    selectedContainerColor = Color(0xFF7C3AED),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFormMode == CanonicalFormMode.MINTERM,
                            onClick = { selectedFormMode = CanonicalFormMode.MINTERM },
                            label = { Text("Minterm (SOP)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF211A36),
                                labelColor = Color(0xFFD6CEEE),
                                selectedContainerColor = Color(0xFF7C3AED),
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = selectedFormMode == CanonicalFormMode.MAXTERM,
                            onClick = { selectedFormMode = CanonicalFormMode.MAXTERM },
                            label = { Text("Maxterm (POS)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF211A36),
                                labelColor = Color(0xFFD6CEEE),
                                selectedContainerColor = Color(0xFF7C3AED),
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    OutlinedTextField(
                        value = expressionInput,
                        onValueChange = { raw ->
                            expressionInput = raw
                        },
                        label = { Text("Mantık İfadesi") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = logicExpressionFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (expressionInput.isNotBlank()) {
            if (analysis == null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
                    ) {
                        Text(
                            text = "İfade çözümlenemedi. Parantezleri ve operatörleri kontrol edin.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Sadeleşmiş İfade & Kanonik Formlar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC084FC)
                            )
                            if (selectedFormMode == CanonicalFormMode.MINTERM) {
                                Text(
                                    text = "K-Map Sade (SOP): F = ${analysis.minimizedSop}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Minterm (∑m): ${analysis.minterms.joinToString(", ").ifEmpty { "Yok" }}",
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFE9D5FF)
                                )
                                Text(
                                    text = "Harfli (SOP) gösterim: F = ${analysis.sopExpression}",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6CEEE)
                                )
                            } else {
                                Text(
                                    text = "K-Map Sade (POS): F = ${analysis.minimizedPos}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Maxterm (∏M): ${analysis.maxterms.joinToString(", ").ifEmpty { "Yok" }}",
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFE9D5FF)
                                )
                                Text(
                                    text = "Harfli (POS) gösterim: F = ${analysis.posExpression}",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6CEEE)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Karnaugh Haritası (K-Map)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC084FC)
                            )

                            val groupLookup = mutableMapOf<Pair<Int, Int>, Int>()
                            analysis.kMapGroups.forEachIndexed { gIdx, grp ->
                                grp.cells.forEach { cell ->
                                    groupLookup.putIfAbsent(cell, gIdx)
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(54.dp))
                                analysis.colLabels.forEach { colLabel ->
                                    Box(
                                        modifier = Modifier.size(width = 50.dp, height = 28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = colLabel,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFD6CEEE)
                                        )
                                    }
                                }
                            }

                            analysis.kMapGrid.forEachIndexed { rIdx, rowVals ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(width = 54.dp, height = 44.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = analysis.rowLabels[rIdx],
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFD6CEEE)
                                        )
                                    }
                                    rowVals.forEachIndexed { cIdx, bit ->
                                        val cellKey = rIdx to cIdx
                                        val isGrouped = bit == 1 && groupLookup.containsKey(cellKey)
                                        val bgColor = when {
                                            isGrouped -> Color(0xFF3B236E)
                                            bit == 1 -> Color(0xFF241A3D)
                                            else -> Color(0xFF1A142C)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(width = 50.dp, height = 44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bgColor)
                                                .border(
                                                    width = if (isGrouped) 1.5.dp else 0.5.dp,
                                                    color = if (isGrouped) Color(0xFFC084FC) else Color(0xFF3A2F5A),
                                                    shape = RoundedCornerShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = bit.toString(),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            if (analysis.kMapGroups.isNotEmpty()) {
                                Text(
                                    text = "Gruplar: " + analysis.kMapGroups.joinToString(" , ") { "[${it.term} : ${it.cells.size} hücre]" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFE9D5FF)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Doğruluk Tablosu (Truth Table)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC084FC)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF211A36))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (selectedFormMode == CanonicalFormMode.MINTERM) "m#" else "M#",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                analysis.variables.forEach { v ->
                                    Text(v.toString(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Text("F", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            analysis.rows.forEach { row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(row.mintermIndex.toString(), fontFamily = FontFamily.Monospace, color = Color(0xFFD6CEEE))
                                    analysis.variables.forEach { v ->
                                        Text((row.inputs[v] ?: 0).toString(), fontFamily = FontFamily.Monospace, color = Color(0xFFF5F3FF))
                                    }
                                    Text(
                                        text = row.output.toString(),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.output == 1) Color(0xFFC084FC) else Color(0xFF8C82AD)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}