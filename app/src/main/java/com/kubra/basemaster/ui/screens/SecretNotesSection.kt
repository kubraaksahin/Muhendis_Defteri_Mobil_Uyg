package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kubra.basemaster.security.SecretLockMode
import com.kubra.basemaster.security.SecretNoteLockManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.hypot

data class SecretNoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val isPinned: Boolean = false,
    val dateStamp: String = ""
)

private fun currentSecretStamp(): String {
    return SimpleDateFormat("MM/dd/yyyy, HH:mm", Locale.getDefault()).format(Date())
}

@Composable
private fun secretNoteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF9D6BFF),
    unfocusedBorderColor = Color(0xFF3A2F5A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFF5F3FF),
    focusedLabelColor = Color(0xFFC084FC),
    unfocusedLabelColor = Color(0xFFA89EC9),
    cursorColor = Color(0xFFC084FC)
)

@Composable
fun SecretNotesSection(
    modifier: Modifier = Modifier,
    lockManager: SecretNoteLockManager = SecretNoteLockManager(LocalContext.current)
) {
    var isUnlocked by remember { mutableStateOf(false) }
    var isSettingNewLock by remember { mutableStateOf(!lockManager.isLockConfigured()) }
    var selectedMode by remember { mutableStateOf(lockManager.getLockMode()) }

    var pinInput by remember { mutableStateOf("") }
    var pinConfirmInput by remember { mutableStateOf("") }
    val patternSequence = remember { mutableStateListOf<Int>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val secretNotes = remember { mutableStateListOf<SecretNoteItem>() }
    var searchQuery by remember { mutableStateOf("") }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var isCreatingNewNote by remember { mutableStateOf(false) }

    fun resetLockInputs() {
        pinInput = ""
        pinConfirmInput = ""
        patternSequence.clear()
    }

    if (!isUnlocked) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161124))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isSettingNewLock) "Gizli Not Kilidi Oluştur" else "Gizli Notlar — Kilitli",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecretLockMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = {
                                        selectedMode = mode
                                        errorMessage = null
                                        resetLockInputs()
                                    },
                                    label = {
                                        Text(if (mode == SecretLockMode.PIN) "PIN (4-8 Hane)" else "Desen (3x3)")
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color(0xFF1E1733),
                                        labelColor = Color(0xFFD6CEEE),
                                        selectedContainerColor = Color(0xFF7C3AED),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        if (selectedMode == SecretLockMode.PIN) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    if (it.length <= 8 && it.all(Char::isDigit)) {
                                        pinInput = it
                                        errorMessage = null
                                    }
                                },
                                label = { Text("PIN Girin") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = secretNoteFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (isSettingNewLock) {
                                OutlinedTextField(
                                    value = pinConfirmInput,
                                    onValueChange = {
                                        if (it.length <= 8 && it.all(Char::isDigit)) {
                                            pinConfirmInput = it
                                            errorMessage = null
                                        }
                                    },
                                    label = { Text("PIN Tekrar") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = secretNoteFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Text(
                                text = if (patternSequence.isEmpty()) {
                                    "En az 4 noktayı birleştirerek desen çizin."
                                } else {
                                    "Seçilen noktalar: ${patternSequence.joinToString(" → ") { (it + 1).toString() }}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC7BFE0)
                            )

                            PatternLockPad(
                                selectedPoints = patternSequence,
                                onPatternChanged = { updated ->
                                    patternSequence.clear()
                                    patternSequence.addAll(updated)
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            )

                            TextButton(onClick = { patternSequence.clear() }) {
                                Text("Deseni Temizle", color = Color(0xFFC084FC))
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                val candidate = if (selectedMode == SecretLockMode.PIN) {
                                    pinInput
                                } else {
                                    patternSequence.joinToString("-")
                                }

                                if (isSettingNewLock) {
                                    if (selectedMode == SecretLockMode.PIN && pinInput != pinConfirmInput) {
                                        errorMessage = "PIN kodları eşleşmiyor."
                                        return@Button
                                    }
                                    val saved = lockManager.setCredential(selectedMode, candidate)
                                    if (!saved) {
                                        errorMessage = if (selectedMode == SecretLockMode.PIN) {
                                            "PIN 4 ila 8 rakamdan oluşmalıdır."
                                        } else {
                                            "Desen en az 4 farklı noktadan oluşmalıdır."
                                        }
                                        return@Button
                                    }
                                    isSettingNewLock = false
                                    isUnlocked = true
                                    resetLockInputs()
                                    errorMessage = null
                                } else {
                                    val ok = lockManager.verifyCredential(candidate)
                                    if (ok) {
                                        isUnlocked = true
                                        resetLockInputs()
                                        errorMessage = null
                                    } else {
                                        errorMessage = "Şifre veya desen hatalı."
                                        resetLockInputs()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7C3AED),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSettingNewLock) "Kaydet ve Aç" else "Kilidi Aç", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    val activeEditingNote = secretNotes.firstOrNull { it.id == editingNoteId }
    if (isCreatingNewNote || activeEditingNote != null) {
        SecretNoteEditorView(
            initialNote = activeEditingNote,
            onBack = {
                isCreatingNewNote = false
                editingNoteId = null
            },
            onSave = { title, content, pinned ->
                if (activeEditingNote != null) {
                    val idx = secretNotes.indexOfFirst { it.id == activeEditingNote.id }
                    if (idx >= 0) {
                        secretNotes[idx] = activeEditingNote.copy(
                            title = title,
                            content = content,
                            isPinned = pinned,
                            dateStamp = currentSecretStamp()
                        )
                    }
                } else {
                    secretNotes.add(
                        0,
                        SecretNoteItem(
                            title = title,
                            content = content,
                            isPinned = pinned,
                            dateStamp = currentSecretStamp()
                        )
                    )
                }
                isCreatingNewNote = false
                editingNoteId = null
            },
            onDelete = { id ->
                secretNotes.removeAll { it.id == id }
                isCreatingNewNote = false
                editingNoteId = null
            }
        )
        return
    }

    val sortedAndFiltered = remember(secretNotes.toList(), searchQuery) {
        val q = searchQuery.trim()
        secretNotes
            .sortedByDescending { it.isPinned }
            .filter {
                q.isEmpty() ||
                        it.title.contains(q, ignoreCase = true) ||
                        it.content.contains(q, ignoreCase = true)
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gizli Notlar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                lockManager.clearCredential()
                                isSettingNewLock = true
                                isUnlocked = false
                                resetLockInputs()
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Şifre Sıfırla", color = Color(0xFFD6CEEE))
                        }
                        OutlinedButton(
                            onClick = {
                                isUnlocked = false
                                resetLockInputs()
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Kilitle", color = Color(0xFFD6CEEE))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "🔍  Ara",
                            color = Color(0xFFA89EC9)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = secretNoteFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (sortedAndFiltered.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124))
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Henüz gizli not yok. Sağ alttaki + butonuna basarak yeni gizli not ekleyebilirsin."
                            } else {
                                "Aramanla eşleşen gizli not bulunamadı."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC7BFE0),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(sortedAndFiltered, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
                        .clickable { editingNoteId = item.id },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161124))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title.ifBlank { "Başlıksız Gizli Not" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (item.isPinned) "📌" else "📍",
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .clickable {
                                        val idx = secretNotes.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) {
                                            secretNotes[idx] = item.copy(isPinned = !item.isPinned)
                                        }
                                    }
                                    .padding(start = 8.dp)
                            )
                        }

                        if (item.content.isNotBlank()) {
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD6CEEE),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.dateStamp.ifBlank { currentSecretStamp() },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA89EC9)
                            )
                            Text(
                                text = "Sil",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable {
                                    secretNotes.removeAll { it.id == item.id }
                                }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        FloatingActionButton(
            onClick = { isCreatingNewNote = true },
            shape = CircleShape,
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 8.dp)
                .size(56.dp)
        ) {
            Text(
                text = "+",
                fontSize = 28.sp,
                fontWeight = FontWeight.Light
            )
        }
    }
}

@Composable
private fun SecretNoteEditorView(
    initialNote: SecretNoteItem?,
    onBack: () -> Unit,
    onSave: (title: String, content: String, pinned: Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var title by remember(initialNote?.id) { mutableStateOf(initialNote?.title ?: "") }
    var content by remember(initialNote?.id) { mutableStateOf(initialNote?.content ?: "") }
    var isPinned by remember(initialNote?.id) { mutableStateOf(initialNote?.isPinned ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF110D1D))
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "←",
                        fontSize = 22.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clickable { onBack() }
                            .padding(end = 4.dp)
                    )
                    Text(
                        text = "Gizli Not",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = {
                        if (title.isNotBlank() || content.isNotBlank()) {
                            onSave(
                                title.trim().ifBlank { "Başlıksız Gizli Not" },
                                content.trim(),
                                isPinned
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7C3AED),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Kaydet", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = "Başlık",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFF8C82AD)
                    )
                },
                textStyle = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                ),
                singleLine = true,
                colors = secretNoteFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = {
                    Text(
                        text = "Gizli notunu buraya yaz...",
                        color = Color(0xFF8C82AD)
                    )
                },
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = Color(0xFFF5F3FF)
                ),
                minLines = 12,
                colors = secretNoteFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPinned) "📌 Sabitlendi" else "📍 Sabitle",
                color = if (isPinned) Color(0xFFC084FC) else Color(0xFFA89EC9),
                fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.clickable { isPinned = !isPinned }
            )

            if (initialNote != null) {
                Text(
                    text = "🗑 Sil",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clickable { onDelete(initialNote.id) }
                )
            }
        }
    }
}

@Composable
private fun PatternLockPad(
    selectedPoints: List<Int>,
    onPatternChanged: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = Color(0xFF9D6BFF)
    val inactiveColor = Color(0xFF5A4B82)
    val containerColor = Color(0xFF110D1D)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, Color(0xFF3A2F5A), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val hit = findNearestNode(offset, size.width.toFloat(), size.height.toFloat())
                        if (hit != null) {
                            onPatternChanged(listOf(hit))
                        } else {
                            onPatternChanged(emptyList())
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val hit = findNearestNode(change.position, size.width.toFloat(), size.height.toFloat())
                        if (hit != null && hit !in selectedPoints) {
                            onPatternChanged(selectedPoints + hit)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centers = getNodeCenters(size.width, size.height)

            for (i in 0 until (selectedPoints.size - 1)) {
                val start = centers[selectedPoints[i]]
                val end = centers[selectedPoints[i + 1]]
                drawLine(
                    color = activeColor,
                    start = start,
                    end = end,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
            }

            centers.forEachIndexed { idx, center ->
                val isSelected = idx in selectedPoints
                drawCircle(
                    color = if (isSelected) activeColor else inactiveColor,
                    radius = if (isSelected) 18f else 13f,
                    center = center
                )
            }
        }
    }
}

private fun getNodeCenters(width: Float, height: Float): List<Offset> {
    val colWidth = width / 3f
    val rowHeight = height / 3f
    return (0..8).map { index ->
        val row = index / 3
        val col = index % 3
        Offset(
            x = colWidth * (col + 0.5f),
            y = rowHeight * (row + 0.5f)
        )
    }
}

private fun findNearestNode(point: Offset, width: Float, height: Float): Int? {
    val centers = getNodeCenters(width, height)
    val hitRadius = minOf(width, height) * 0.12f
    return centers.indexOfFirst { hypot(point.x - it.x, point.y - it.y) <= hitRadius }
        .takeIf { it >= 0 }
}