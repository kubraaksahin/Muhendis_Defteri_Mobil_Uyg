package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.kubra.basemaster.notifications.TaskReminderScheduler
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

private fun currentNoteStamp(): String {
    val formatter = SimpleDateFormat("MM/dd/yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date())
}

private fun currentShortDate(): String {
    val formatter = SimpleDateFormat("MM/dd", Locale.getDefault())
    return formatter.format(Date())
}

private fun shareNoteAsText(context: Context, note: StudentNote) {
    val header = if (note.title.isNotBlank()) note.title.trim() else "Not"
    val meta = buildString {
        append("Klasör: ${note.courseTag.ifBlank { "Başlıksız" }}")
        if (note.dateStamp.isNotBlank()) append(" • ${note.dateStamp}")
    }
    val shareBody = "$header\n$meta\n\n${note.content.trim()}"

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, header)
        putExtra(Intent.EXTRA_TEXT, shareBody)
    }
    context.startActivity(Intent.createChooser(intent, "Notu Metin Olarak Paylaş"))
}

private fun shareNoteAsImage(context: Context, note: StudentNote) {
    try {
        val width = 1080
        val padding = 64
        val contentWidth = width - (padding * 2)

        val titleText = note.title.trim().ifBlank { "Not" }
        val folderText = "📁 ${note.courseTag.trim().ifBlank { "Başlıksız" }}"
        val stampText = note.dateStamp.ifBlank { currentNoteStamp() }
        val rawLines = note.content.replace("\r\n", "\n").split("\n")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 54f
            isFakeBoldText = true
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#C7BFE0")
            textSize = 30f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F5F3FF")
            textSize = 36f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#B388FF")
            textSize = 28f
            isFakeBoldText = true
        }

        fun wrapText(text: String, paint: Paint, maxWidth: Int): List<String> {
            if (text.isBlank()) return listOf("")
            val words = text.split(" ")
            val lines = mutableListOf<String>()
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) lines.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) lines.add(current)
            return lines
        }

        val wrappedTitle = wrapText(titleText, titlePaint, contentWidth)
        val wrappedBody = rawLines.flatMap { line -> wrapText(line, bodyPaint, contentWidth) }

        val titleHeight = wrappedTitle.size * 68
        val bodyHeight = wrappedBody.size * 50
        val totalHeight = (padding * 2 + titleHeight + 130 + bodyHeight + 110).coerceAtLeast(720)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(AndroidColor.parseColor("#110D1D"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1A142C")
        }
        canvas.drawRoundRect(32f, 32f, width - 32f, totalHeight - 32f, 36f, 36f, cardPaint)

        var y = padding + 42f
        canvas.drawText(folderText, padding.toFloat(), y, footerPaint)
        y += 66f

        for (line in wrappedTitle) {
            canvas.drawText(line, padding.toFloat(), y, titlePaint)
            y += 66f
        }

        canvas.drawText(stampText, padding.toFloat(), y, metaPaint)
        y += 58f

        for (line in wrappedBody) {
            canvas.drawText(line, padding.toFloat(), y, bodyPaint)
            y += 50f
        }

        y += 28f
        canvas.drawText("Mühendislik Defteri", padding.toFloat(), y, footerPaint)

        val imagesDir = File(context.cacheDir, "shared_notes").apply { mkdirs() }
        val outFile = File(imagesDir, "not_${note.id}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Notu Resim Olarak Paylaş"))
    } catch (e: Exception) {
        Toast.makeText(context, "Resim oluşturulamadı: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun noteTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF9D6BFF),
    unfocusedBorderColor = Color(0xFF3A2F5A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFF5F3FF),
    focusedLabelColor = Color(0xFFC084FC),
    unfocusedLabelColor = Color(0xFFA89EC9),
    cursorColor = Color(0xFFC084FC)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesSectionTab(
    notes: List<StudentNote>,
    onAddNote: (title: String, content: String, courseTag: String) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val context = LocalContext.current
    var showSecretSection by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pinnedIds by remember { mutableStateOf(setOf<Long>()) }
    var noteStamps by remember { mutableStateOf(mapOf<Long, String>()) }
    var editingNoteId by remember { mutableStateOf<Long?>(null) }
    var isCreatingNewNote by remember { mutableStateOf(false) }
    var longPressedNoteId by remember { mutableStateOf<Long?>(null) }

    val enrichedNotes = remember(notes, pinnedIds, noteStamps) {
        notes.map { note ->
            val stamp = noteStamps[note.id] ?: note.dateStamp.ifBlank { currentShortDate() }
            note.copy(
                isPinned = pinnedIds.contains(note.id),
                dateStamp = stamp
            )
        }.sortedByDescending { it.isPinned }
    }

    val filteredNotes = remember(enrichedNotes, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            enrichedNotes
        } else {
            enrichedNotes.filter {
                it.title.contains(q, ignoreCase = true) ||
                        it.content.contains(q, ignoreCase = true) ||
                        it.courseTag.contains(q, ignoreCase = true)
            }
        }
    }

    val activeEditingNote = enrichedNotes.firstOrNull { it.id == editingNoteId }

    if (showSecretSection) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = { showSecretSection = false },
                    label = { Text("Tüm Notlar") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color(0xFF1A142C),
                        labelColor = Color(0xFFD6CEEE)
                    )
                )
                FilterChip(
                    selected = true,
                    onClick = { },
                    label = { Text("Gizli Notlar") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF7C3AED),
                        selectedLabelColor = Color.White
                    )
                )
            }

            SecretNotesSection(modifier = Modifier.fillMaxSize())
        }
        return
    }

    if (isCreatingNewNote || activeEditingNote != null) {
        NoteEditorView(
            initialNote = activeEditingNote,
            onBack = {
                isCreatingNewNote = false
                editingNoteId = null
            },
            onSaveNote = { title, content, folder, pin ->
                if (activeEditingNote != null) {
                    onDeleteNote(activeEditingNote.id)
                }
                onAddNote(title, content, folder)
                val newId = notes.firstOrNull()?.id
                if (newId != null) {
                    noteStamps = noteStamps + (newId to currentNoteStamp())
                    if (pin) pinnedIds = pinnedIds + newId
                }
                isCreatingNewNote = false
                editingNoteId = null
            },
            onDeleteExisting = { existingId ->
                pinnedIds = pinnedIds - existingId
                noteStamps = noteStamps - existingId
                onDeleteNote(existingId)
                isCreatingNewNote = false
                editingNoteId = null
            },
            onShareText = { draftNote -> shareNoteAsText(context, draftNote) },
            onShareImage = { draftNote -> shareNoteAsImage(context, draftNote) }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Tüm Notlar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { showSecretSection = false },
                        label = { Text("Tüm Notlar") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF7C3AED),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showSecretSection = true },
                        label = { Text("Gizli Notlar") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF1A142C),
                            labelColor = Color(0xFFD6CEEE)
                        )
                    )
                }
                Spacer(Modifier.height(10.dp))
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
                    colors = noteTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredNotes.isEmpty()) {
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
                                "Henüz not yok. Sağ alttaki + butonuna basarak yeni not ekleyebilirsin."
                            } else {
                                "Aramanla eşleşen not bulunamadı."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC7BFE0),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(filteredNotes, key = { it.id }) { note ->
                val isSelectedForDelete = longPressedNoteId == note.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isSelectedForDelete) Color(0xFFE07A8C) else Color(0xFF332752),
                            RoundedCornerShape(18.dp)
                        )
                        .combinedClickable(
                            onClick = {
                                if (isSelectedForDelete) {
                                    longPressedNoteId = null
                                } else {
                                    editingNoteId = note.id
                                }
                            },
                            onLongClick = {
                                longPressedNoteId = if (isSelectedForDelete) null else note.id
                            }
                        ),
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
                                text = note.title.ifBlank { "Başlıksız Not" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelectedForDelete) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            pinnedIds = pinnedIds - note.id
                                            noteStamps = noteStamps - note.id
                                            longPressedNoteId = null
                                            onDeleteNote(note.id)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Sil",
                                            tint = Color(0xFFE07A8C),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { longPressedNoteId = null },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "İptal",
                                            tint = Color(0xFFA89EC9),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (note.isPinned) "📌" else "📍",
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .clickable {
                                            pinnedIds = if (note.isPinned) {
                                                pinnedIds - note.id
                                            } else {
                                                pinnedIds + note.id
                                            }
                                        }
                                        .padding(start = 8.dp)
                                )
                            }
                        }

                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD6CEEE),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (note.isPinned) {
                                Text(
                                    text = "📌",
                                    fontSize = 12.sp,
                                    color = Color(0xFF9D6BFF)
                                )
                            }
                            Text(
                                text = note.dateStamp,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA89EC9)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📁 ${note.courseTag.ifBlank { "Başlıksız" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB7AED4)
                            )
                            Text(
                                text = "Paylaş",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFC084FC),
                                modifier = Modifier.clickable {
                                    shareNoteAsText(context, note)
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { isCreatingNewNote = true },
            shape = CircleShape,
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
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

private data class RichFormatRange(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false
)

private fun buildFormattedAnnotatedString(
    text: String,
    ranges: List<RichFormatRange>,
    baseColor: Color = Color(0xFFF5F3FF)
): AnnotatedString {
    return buildAnnotatedString {
        append(text)
        ranges.forEach { r ->
            val safeStart = r.start.coerceIn(0, text.length)
            val safeEnd = r.end.coerceIn(safeStart, text.length)
            if (safeEnd > safeStart && (r.bold || r.italic || r.underline)) {
                addStyle(
                    style = SpanStyle(
                        color = baseColor,
                        fontWeight = if (r.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (r.italic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (r.underline) TextDecoration.Underline else TextDecoration.None
                    ),
                    start = safeStart,
                    end = safeEnd
                )
            }
        }
    }
}

private fun adjustRangesForEdit(
    oldText: String,
    newText: String,
    ranges: List<RichFormatRange>
): List<RichFormatRange> {
    if (oldText == newText) return ranges
    var prefix = 0
    val minLen = minOf(oldText.length, newText.length)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
        prefix++
    }
    var oldSuffix = oldText.length
    var newSuffix = newText.length
    while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
        oldSuffix--
        newSuffix--
    }
    val delta = (newSuffix - prefix) - (oldSuffix - prefix)
    return ranges.mapNotNull { r ->
        val newStart = when {
            r.end <= prefix -> r.start
            r.start >= oldSuffix -> (r.start + delta).coerceAtLeast(0)
            else -> prefix
        }
        val newEnd = when {
            r.end <= prefix -> r.end
            r.start >= oldSuffix -> (r.end + delta).coerceAtLeast(newStart)
            else -> (r.end + delta).coerceAtLeast(newStart)
        }.coerceAtMost(newText.length)
        if (newEnd > newStart) r.copy(start = newStart, end = newEnd) else null
    }
}

@Composable
private fun NoteEditorView(
    initialNote: StudentNote?,
    onBack: () -> Unit,
    onSaveNote: (title: String, content: String, folder: String, pin: Boolean) -> Unit,
    onDeleteExisting: (Long) -> Unit,
    onShareText: (StudentNote) -> Unit,
    onShareImage: (StudentNote) -> Unit
) {
    val context = LocalContext.current
    val folders = listOf("Başlıksız", "Ders Notları", "Lab & Deney", "Proje", "Sınav")

    val initTitle = initialNote?.title ?: ""
    val initContent = initialNote?.content ?: ""

    var title by remember(initialNote?.id) { mutableStateOf(initTitle) }
    var contentFieldValue by remember(initialNote?.id) {
        mutableStateOf(TextFieldValue(text = initContent))
    }
    var formatRanges by remember(initialNote?.id) {
        mutableStateOf(listOf<RichFormatRange>())
    }

    var folder by remember(initialNote?.id) {
        mutableStateOf(initialNote?.courseTag?.ifBlank { "Başlıksız" } ?: "Başlıksız")
    }
    var isPinned by remember(initialNote?.id) { mutableStateOf(initialNote?.isPinned ?: false) }

    var showAaBar by remember(initialNote?.id) { mutableStateOf(false) }
    var boldActive by remember(initialNote?.id) { mutableStateOf(false) }
    var italicActive by remember(initialNote?.id) { mutableStateOf(false) }
    var underlineActive by remember(initialNote?.id) { mutableStateOf(false) }
    var checklistMode by remember(initialNote?.id) { mutableStateOf(false) }

    val undoStack = remember(initialNote?.id) { mutableStateListOf<Triple<String, String, List<RichFormatRange>>>() }
    val redoStack = remember(initialNote?.id) { mutableStateListOf<Triple<String, String, List<RichFormatRange>>>() }

    var folderMenuExpanded by remember { mutableStateOf(false) }

    val stampText = remember(initialNote?.id) {
        initialNote?.dateStamp?.ifBlank { currentNoteStamp() } ?: currentNoteStamp()
    }

    val hasWrittenText = title.isNotBlank() || contentFieldValue.text.isNotBlank()

    fun pushHistory(
        prevTitle: String,
        prevContent: String,
        prevRanges: List<RichFormatRange>
    ) {
        val snapshot = Triple(prevTitle, prevContent, prevRanges.toList())
        if (undoStack.lastOrNull() != snapshot) {
            undoStack.add(snapshot)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    fun applyFormatToSelection(
        toggleBold: Boolean = false,
        toggleItalic: Boolean = false,
        toggleUnderline: Boolean = false
    ) {
        val nextBold = if (toggleBold) !boldActive else boldActive
        val nextItalic = if (toggleItalic) !italicActive else italicActive
        val nextUnderline = if (toggleUnderline) !underlineActive else underlineActive
        boldActive = nextBold
        italicActive = nextItalic
        underlineActive = nextUnderline

        val sel = contentFieldValue.selection
        if (!sel.collapsed) {
            pushHistory(title, contentFieldValue.text, formatRanges)
            val start = minOf(sel.start, sel.end)
            val end = maxOf(sel.start, sel.end)
            val filtered = formatRanges.filterNot { it.start == start && it.end == end }.toMutableList()
            if (nextBold || nextItalic || nextUnderline) {
                filtered.add(
                    RichFormatRange(
                        start = start,
                        end = end,
                        bold = nextBold,
                        italic = nextItalic,
                        underline = nextUnderline
                    )
                )
            }
            formatRanges = filtered
        }
    }

    fun buildDraftNote(): StudentNote {
        return StudentNote(
            id = initialNote?.id ?: System.currentTimeMillis(),
            title = title.ifBlank { "Not" },
            content = contentFieldValue.text,
            courseTag = folder,
            isPinned = isPinned,
            dateStamp = stampText
        )
    }

    fun saveCurrentNote() {
        val cleanTitle = title.trim()
        val cleanContent = contentFieldValue.text.trim()
        if (cleanTitle.isNotBlank() || cleanContent.isNotBlank()) {
            onSaveNote(
                cleanTitle.ifBlank { "Başlıksız Not" },
                cleanContent,
                folder,
                isPinned
            )
        } else {
            onBack()
        }
    }

    val visualTransformation = remember(formatRanges) {
        VisualTransformation { annotated ->
            TransformedText(
                text = buildFormattedAnnotatedString(
                    text = annotated.text,
                    ranges = formatRanges,
                    baseColor = Color(0xFFF5F3FF)
                ),
                offsetMapping = OffsetMapping.Identity
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF110D1D))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { saveCurrentNote() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Not",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(Triple(title, contentFieldValue.text, formatRanges.toList()))
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            title = prev.first
                            contentFieldValue = TextFieldValue(
                                text = prev.second,
                                selection = androidx.compose.ui.text.TextRange(prev.second.length)
                            )
                            formatRanges = prev.third
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Geri Al",
                        tint = if (undoStack.isNotEmpty()) Color.White else Color(0xFF5A5175)
                    )
                }

                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(Triple(title, contentFieldValue.text, formatRanges.toList()))
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            title = next.first
                            contentFieldValue = TextFieldValue(
                                text = next.second,
                                selection = androidx.compose.ui.text.TextRange(next.second.length)
                            )
                            formatRanges = next.third
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "İleri Al",
                        tint = if (redoStack.isNotEmpty()) Color.White else Color(0xFF5A5175)
                    )
                }

                if (hasWrittenText) {
                    IconButton(onClick = { saveCurrentNote() }) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Kaydet",
                            tint = Color(0xFFC084FC)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF332752), RoundedCornerShape(10.dp))
                        .background(Color(0xFF191329))
                        .clickable { folderMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = Color(0xFFC7BFE0),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$folder ▾",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFE6E0F5)
                    )
                }

                DropdownMenu(
                    expanded = folderMenuExpanded,
                    onDismissRequest = { folderMenuExpanded = false },
                    containerColor = Color(0xFF1B152C)
                ) {
                    folders.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item, color = Color.White) },
                            onClick = {
                                folder = item
                                folderMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { newVal ->
                    pushHistory(title, contentFieldValue.text, formatRanges)
                    title = newVal
                },
                placeholder = {
                    Text(
                        text = "Başlık",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF8C82AD)
                    )
                },
                textStyle = TextStyle(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFFC084FC)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stampText,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9C91BE)
            )

            OutlinedTextField(
                value = contentFieldValue,
                onValueChange = { newFieldValue ->
                    val oldText = contentFieldValue.text
                    val newText = newFieldValue.text
                    val updatedRanges = if (oldText != newText) {
                        pushHistory(title, oldText, formatRanges)
                        val shifted = adjustRangesForEdit(oldText, newText, formatRanges).toMutableList()
                        if (newText.length > oldText.length && (boldActive || italicActive || underlineActive)) {
                            val selEnd = maxOf(newFieldValue.selection.start, newFieldValue.selection.end)
                            val addedLen = newText.length - oldText.length
                            val insStart = (selEnd - addedLen).coerceIn(0, newText.length)
                            val insEnd = selEnd.coerceIn(insStart, newText.length)
                            if (insEnd > insStart) {
                                shifted.add(
                                    RichFormatRange(
                                        start = insStart,
                                        end = insEnd,
                                        bold = boldActive,
                                        italic = italicActive,
                                        underline = underlineActive
                                    )
                                )
                            }
                        }
                        shifted
                    } else {
                        formatRanges
                    }
                    formatRanges = updatedRanges
                    contentFieldValue = newFieldValue
                },
                placeholder = {
                    Text(
                        text = "Bir şeyler not alın",
                        fontSize = 16.sp,
                        color = Color(0xFF8C82AD)
                    )
                },
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = Color(0xFFF5F3FF)
                ),
                visualTransformation = visualTransformation,
                minLines = 14,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color(0xFFF5F3FF),
                    unfocusedTextColor = Color(0xFFF5F3FF),
                    cursorColor = Color(0xFFC084FC)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showAaBar) {
            HorizontalDivider(color = Color(0xFF261D3D), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A142C))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "B",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (boldActive) Color(0xFFC084FC) else Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (boldActive) Color(0xFF2E224F) else Color.Transparent)
                            .clickable { applyFormatToSelection(toggleBold = true) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    Text(
                        text = "I",
                        fontSize = 20.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        color = if (italicActive) Color(0xFFC084FC) else Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (italicActive) Color(0xFF2E224F) else Color.Transparent)
                            .clickable { applyFormatToSelection(toggleItalic = true) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    Text(
                        text = "U",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                        color = if (underlineActive) Color(0xFFC084FC) else Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (underlineActive) Color(0xFF2E224F) else Color.Transparent)
                            .clickable { applyFormatToSelection(toggleUnderline = true) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(Color(0xFF3A2F5A))
                    )
                    Spacer(Modifier.width(14.dp))
                    IconButton(
                        onClick = { showAaBar = false },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Kapat",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFF261D3D), thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140F23))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { isPinned = !isPinned }) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = "Sabitle",
                    tint = if (isPinned) Color(0xFFC084FC) else Color(0xFFA89EC9)
                )
            }

            IconButton(onClick = { onShareText(buildDraftNote()) }) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Metin Olarak Paylaş",
                    tint = Color(0xFFA89EC9)
                )
            }

            IconButton(onClick = { showAaBar = !showAaBar }) {
                Text(
                    text = "Aa",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showAaBar) Color(0xFFC084FC) else Color(0xFFA89EC9)
                )
            }

            IconButton(
                onClick = {
                    checklistMode = !checklistMode
                    val curText = contentFieldValue.text
                    pushHistory(title, curText, formatRanges)
                    val nextText = if (curText.isBlank()) "☐ " else "$curText\n☐ "
                    contentFieldValue = TextFieldValue(
                        text = nextText,
                        selection = androidx.compose.ui.text.TextRange(nextText.length)
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Kontrol Listesi",
                    tint = if (checklistMode) Color(0xFFC084FC) else Color(0xFFA89EC9)
                )
            }

            if (initialNote != null) {
                IconButton(onClick = { onDeleteExisting(initialNote.id) }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Sil",
                        tint = Color(0xFFE07A8C)
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternGrid3x3(
    selectedNodes: List<Int>,
    onPatternChange: (List<Int>) -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTrail = remember { mutableStateListOf<Int>() }
    var currentDragOffset by remember { mutableStateOf<Offset?>(null) }

    fun nodeCenter(index: Int, width: Float, height: Float): Offset {
        val col = index % 3
        val row = index / 3
        val x = width * ((col * 2 + 1) / 6f)
        val y = height * ((row * 2 + 1) / 6f)
        return Offset(x, y)
    }

    fun hitNode(point: Offset, width: Float, height: Float, radiusPx: Float): Int? {
        for (i in 0 until 9) {
            val c = nodeCenter(i, width, height)
            if (hypot(point.x - c.x, point.y - c.y) <= radiusPx) {
                return i
            }
        }
        return null
    }

    Box(
        modifier = modifier
            .size(240.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF181229))
            .border(1.dp, Color(0xFF3A2F5A), RoundedCornerShape(22.dp))
            .padding(12.dp)
    ) {
        ComposeCanvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val hitRadius = minOf(w, h) * 0.13f

                    detectDragGestures(
                        onDragStart = { startOffset ->
                            activeTrail.clear()
                            currentDragOffset = startOffset
                            val hit = hitNode(startOffset, w, h, hitRadius)
                            if (hit != null) {
                                activeTrail.add(hit)
                                onPatternChange(activeTrail.toList())
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pos = change.position
                            currentDragOffset = pos
                            val hit = hitNode(pos, w, h, hitRadius)
                            if (hit != null && !activeTrail.contains(hit)) {
                                activeTrail.add(hit)
                                onPatternChange(activeTrail.toList())
                            }
                        },
                        onDragEnd = {
                            val finished = activeTrail.toList()
                            activeTrail.clear()
                            currentDragOffset = null
                            if (finished.isNotEmpty()) {
                                onPatternComplete(finished)
                            }
                        },
                        onDragCancel = {
                            activeTrail.clear()
                            currentDragOffset = null
                            onPatternChange(emptyList())
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val displayedNodes = if (activeTrail.isNotEmpty()) activeTrail else selectedNodes

            for (i in 0 until displayedNodes.size - 1) {
                val p1 = nodeCenter(displayedNodes[i], w, h)
                val p2 = nodeCenter(displayedNodes[i + 1], w, h)
                drawLine(
                    color = Color(0xFFC084FC),
                    start = p1,
                    end = p2,
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }

            val dragPos = currentDragOffset
            if (activeTrail.isNotEmpty() && dragPos != null) {
                val lastPoint = nodeCenter(activeTrail.last(), w, h)
                drawLine(
                    color = Color(0xFF9D6BFF),
                    start = lastPoint,
                    end = dragPos,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
            }

            for (i in 0 until 9) {
                val center = nodeCenter(i, w, h)
                val isSelected = displayedNodes.contains(i)
                drawCircle(
                    color = if (isSelected) Color(0xFF35235E) else Color(0xFF231B38),
                    radius = 24f,
                    center = center
                )
                drawCircle(
                    color = if (isSelected) Color(0xFFC084FC) else Color(0xFF8C82AD),
                    radius = if (isSelected) 11f else 8f,
                    center = center
                )
            }
        }
    }
}

@Composable
private fun SecretNotesLockScreen(
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var hasPin by remember { mutableStateOf(NotesAndTasksStorage.hasSecretPin(context)) }
    var hasPattern by remember { mutableStateOf(NotesAndTasksStorage.hasSecretPattern(context)) }

    val isFirstTimeSetup = !hasPin && !hasPattern
    var mode by remember(isFirstTimeSetup) {
        mutableStateOf(if (hasPin) "PIN" else "PATTERN")
    }

    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pendingPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var livePattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var statusMessage by remember {
        mutableStateOf(
            if (isFirstTimeSetup) {
                "Gizli notlar için en az 4 haneli PIN veya en az 4 noktalı 3x3 desen belirle."
            } else if (hasPin) {
                "PIN girin veya 3x3 desen çizin."
            } else {
                "3x3 desen çizin veya PIN girin."
            }
        )
    }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161124))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = Color(0xFFC084FC),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = if (isFirstTimeSetup) "Gizli Not Kilidi Oluştur" else "Gizli Notlar Kilitli",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) Color(0xFFE07A8C) else Color(0xFFC7BFE0),
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = mode == "PIN",
                        onClick = {
                            mode = "PIN"
                            isError = false
                        },
                        label = { Text("PIN") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF7C3AED),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1A142C),
                            labelColor = Color(0xFFD6CEEE)
                        )
                    )
                    FilterChip(
                        selected = mode == "PATTERN",
                        onClick = {
                            mode = "PATTERN"
                            isError = false
                        },
                        label = { Text("3x3 Desen") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF7C3AED),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1A142C),
                            labelColor = Color(0xFFD6CEEE)
                        )
                    )
                }
            }
        }

        if (mode == "PIN") {
            OutlinedTextField(
                value = pinInput,
                onValueChange = { raw ->
                    pinInput = raw.filter { it.isDigit() }.take(8)
                    isError = false
                },
                label = { Text(if (isFirstTimeSetup) "Yeni PIN (en az 4 rakam)" else "PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                colors = noteTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (isFirstTimeSetup) {
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { raw ->
                        confirmPinInput = raw.filter { it.isDigit() }.take(8)
                        isError = false
                    },
                    label = { Text("PIN Tekrar") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = noteTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    if (isFirstTimeSetup) {
                        if (pinInput.length < 4) {
                            isError = true
                            statusMessage = "PIN en az 4 rakam olmalı."
                        } else if (pinInput != confirmPinInput) {
                            isError = true
                            statusMessage = "PIN değerleri uyuşmuyor."
                        } else {
                            NotesAndTasksStorage.saveSecretPin(context, pinInput)
                            hasPin = true
                            pinInput = ""
                            confirmPinInput = ""
                            isError = false
                            onUnlocked()
                        }
                    } else {
                        if (!hasPin) {
                            isError = true
                            statusMessage = "Kayıtlı PIN yok; 3x3 desen kullan veya içeriden PIN Sıfırla ile ayarla."
                        } else if (NotesAndTasksStorage.verifySecretPin(context, pinInput)) {
                            pinInput = ""
                            isError = false
                            onUnlocked()
                        } else {
                            isError = true
                            statusMessage = "PIN hatalı."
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
                Text(
                    text = if (isFirstTimeSetup) "PIN Kaydet ve Aç" else "PIN ile Aç",
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            PatternGrid3x3(
                selectedNodes = livePattern,
                onPatternChange = { nodes -> livePattern = nodes },
                onPatternComplete = { nodes ->
                    livePattern = emptyList()
                    if (isFirstTimeSetup) {
                        if (nodes.size < 4) {
                            isError = true
                            statusMessage = "Desen en az 4 noktadan oluşmalı."
                            return@PatternGrid3x3
                        }
                        if (pendingPattern.isEmpty()) {
                            pendingPattern = nodes
                            isError = false
                            statusMessage = "Deseni doğrulamak için aynı 3x3 deseni tekrar çiz."
                        } else if (pendingPattern == nodes) {
                            NotesAndTasksStorage.saveSecretPattern(context, nodes)
                            hasPattern = true
                            pendingPattern = emptyList()
                            isError = false
                            onUnlocked()
                        } else {
                            pendingPattern = emptyList()
                            isError = true
                            statusMessage = "Çizilen desen ilk desenle eşleşmedi; baştan çiz."
                        }
                    } else {
                        if (!hasPattern) {
                            isError = true
                            statusMessage = "Kayıtlı 3x3 desen yok; PIN kullan veya içeriden PIN Sıfırla ile ayarla."
                        } else if (NotesAndTasksStorage.verifySecretPattern(context, nodes)) {
                            isError = false
                            onUnlocked()
                        } else {
                            isError = true
                            statusMessage = "3x3 desen hatalı, tekrar dene."
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SecretNotesSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isUnlocked by remember { mutableStateOf(false) }

    if (!isUnlocked) {
        Box(modifier = modifier.fillMaxSize()) {
            SecretNotesLockScreen(onUnlocked = { isUnlocked = true })
        }
        return
    }

    var secretNotes by remember {
        mutableStateOf(NotesAndTasksStorage.loadSecretNotes(context))
    }
    var searchQuery by remember { mutableStateOf("") }
    var editingNoteId by remember { mutableStateOf<Long?>(null) }
    var isCreatingNewNote by remember { mutableStateOf(false) }
    var longPressedNoteId by remember { mutableStateOf<Long?>(null) }

    fun updateAndPersist(nextList: List<SecretNote>) {
        secretNotes = nextList
        NotesAndTasksStorage.saveSecretNotes(context, nextList)
    }

    val sortedNotes = remember(secretNotes) {
        secretNotes.sortedByDescending { it.isPinned }
    }

    val filteredNotes = remember(sortedNotes, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            sortedNotes
        } else {
            sortedNotes.filter {
                it.title.contains(q, ignoreCase = true) ||
                        it.content.contains(q, ignoreCase = true) ||
                        it.courseTag.contains(q, ignoreCase = true)
            }
        }
    }

    val activeEditingNote = sortedNotes.firstOrNull { it.id == editingNoteId }

    if (isCreatingNewNote || activeEditingNote != null) {
        val mappedInitial = activeEditingNote?.let {
            StudentNote(
                id = it.id,
                title = it.title,
                content = it.content,
                courseTag = it.courseTag,
                isPinned = it.isPinned,
                dateStamp = it.dateStamp
            )
        }

        NoteEditorView(
            initialNote = mappedInitial,
            onBack = {
                isCreatingNewNote = false
                editingNoteId = null
            },
            onSaveNote = { title, content, folder, pin ->
                val stamp = currentNoteStamp()
                val newItem = SecretNote(
                    id = activeEditingNote?.id ?: (System.currentTimeMillis() + (0..999).random()),
                    title = title,
                    content = content,
                    courseTag = folder,
                    isPinned = pin,
                    dateStamp = stamp
                )
                val baseList = if (activeEditingNote != null) {
                    secretNotes.filterNot { it.id == activeEditingNote.id }
                } else {
                    secretNotes
                }
                updateAndPersist(listOf(newItem) + baseList)
                isCreatingNewNote = false
                editingNoteId = null
            },
            onDeleteExisting = { existingId ->
                updateAndPersist(secretNotes.filterNot { it.id == existingId })
                isCreatingNewNote = false
                editingNoteId = null
            },
            onShareText = { draftNote -> shareNoteAsText(context, draftNote) },
            onShareImage = { draftNote -> shareNoteAsImage(context, draftNote) }
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = {
                                NotesAndTasksStorage.clearSecretPin(context)
                                NotesAndTasksStorage.clearSecretPattern(context)
                                isUnlocked = false
                            }
                        ) {
                            Text("PIN Sıfırla", color = Color(0xFFE07A8C))
                        }
                        TextButton(onClick = { isUnlocked = false }) {
                            Text("Kilitle", color = Color(0xFFC084FC))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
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
                    colors = noteTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredNotes.isEmpty()) {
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

            items(filteredNotes, key = { it.id }) { note ->
                val isSelectedForDelete = longPressedNoteId == note.id
                val stampDisplay = note.dateStamp.ifBlank { currentShortDate() }
                val shareModel = StudentNote(
                    id = note.id,
                    title = note.title,
                    content = note.content,
                    courseTag = note.courseTag,
                    isPinned = note.isPinned,
                    dateStamp = stampDisplay
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isSelectedForDelete) Color(0xFFE07A8C) else Color(0xFF332752),
                            RoundedCornerShape(18.dp)
                        )
                        .combinedClickable(
                            onClick = {
                                if (isSelectedForDelete) {
                                    longPressedNoteId = null
                                } else {
                                    editingNoteId = note.id
                                }
                            },
                            onLongClick = {
                                longPressedNoteId = if (isSelectedForDelete) null else note.id
                            }
                        ),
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
                                text = note.title.ifBlank { "Başlıksız Not" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelectedForDelete) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            longPressedNoteId = null
                                            updateAndPersist(secretNotes.filterNot { it.id == note.id })
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Sil",
                                            tint = Color(0xFFE07A8C),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { longPressedNoteId = null },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "İptal",
                                            tint = Color(0xFFA89EC9),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (note.isPinned) "📌" else "📍",
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .clickable {
                                            val updated = secretNotes.map { item ->
                                                if (item.id == note.id) item.copy(isPinned = !item.isPinned)
                                                else item
                                            }
                                            updateAndPersist(updated)
                                        }
                                        .padding(start = 8.dp)
                                )
                            }
                        }

                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD6CEEE),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (note.isPinned) {
                                Text(
                                    text = "📌",
                                    fontSize = 12.sp,
                                    color = Color(0xFF9D6BFF)
                                )
                            }
                            Text(
                                text = stampDisplay,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA89EC9)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📁 ${note.courseTag.ifBlank { "Başlıksız" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB7AED4)
                            )
                            Text(
                                text = "Paylaş",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFC084FC),
                                modifier = Modifier.clickable {
                                    shareNoteAsText(context, shareModel)
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { isCreatingNewNote = true },
            shape = CircleShape,
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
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

private data class TaskReminderInfo(
    val hour: Int,
    val minute: Int,
    val year: Int
)

private fun loadPersistedReminderInfoMap(context: Context): Map<Long, TaskReminderInfo> {
    val prefs = context.getSharedPreferences("task_reminder_times_prefs", Context.MODE_PRIVATE)
    val result = mutableMapOf<Long, TaskReminderInfo>()
    prefs.all.forEach { (key, value) ->
        val taskId = key.removePrefix("time_").toLongOrNull() ?: return@forEach
        val raw = value as? String ?: return@forEach
        val parts = raw.split("|")
        if (parts.size >= 3) {
            val h = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val y = parts[2].toIntOrNull()
            if (h != null && m != null && y != null) {
                result[taskId] = TaskReminderInfo(hour = h, minute = m, year = y)
            }
        }
    }
    return result
}

private fun savePersistedReminderInfo(context: Context, taskId: Long, info: TaskReminderInfo) {
    context.getSharedPreferences("task_reminder_times_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("time_$taskId", "${info.hour}|${info.minute}|${info.year}")
        .apply()
}

private fun removePersistedReminderInfo(context: Context, taskId: Long) {
    context.getSharedPreferences("task_reminder_times_prefs", Context.MODE_PRIVATE)
        .edit()
        .remove("time_$taskId")
        .apply()
}

private data class TaskWheelDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val dayMonthText: String,
    val fullDateHeader: String
)

private fun buildTaskWheelDates(
    daysBefore: Int = 30,
    daysAfter: Int = 30
): Pair<List<TaskWheelDate>, Int> {
    val months = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    val weekdays = listOf(
        "Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"
    )
    val base = Calendar.getInstance()
    val list = (-daysBefore..daysAfter).map { offset ->
        val cal = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val mName = months[(m - 1).coerceIn(0, 11)]
        val wName = weekdays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        TaskWheelDate(
            year = y,
            month = m,
            day = d,
            dayMonthText = "$d $mName",
            fullDateHeader = "$d $mName $y $wName"
        )
    }
    return list to daysBefore
}

@Composable
fun EditTaskDialog(
    task: StudentTask,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (
        taskId: Long,
        newTitle: String,
        newDay: Int,
        newMonth: Int,
        newHour: Int,
        newMinute: Int
    ) -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var dayText by remember(task.id) { mutableStateOf(task.day.toString()) }
    var monthText by remember(task.id) { mutableStateOf(task.month.toString()) }
    var hourText by remember(task.id) {
        mutableStateOf(String.format(Locale.getDefault(), "%02d", initialHour.coerceIn(0, 23)))
    }
    var minuteText by remember(task.id) {
        mutableStateOf(String.format(Locale.getDefault(), "%02d", initialMinute.coerceIn(0, 59)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF181229),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFF5F3FF),
        title = { Text("Görevi Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Görev Başlığı") },
                    singleLine = true,
                    colors = noteTextFieldColors()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Gün (1-31)") },
                        singleLine = true,
                        colors = noteTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthText,
                        onValueChange = { monthText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Ay (1-12)") },
                        singleLine = true,
                        colors = noteTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Saat (0-23)") },
                        singleLine = true,
                        colors = noteTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Dakika (0-59)") },
                        singleLine = true,
                        colors = noteTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val day = (dayText.toIntOrNull() ?: task.day).coerceIn(1, 31)
                    val month = (monthText.toIntOrNull() ?: task.month).coerceIn(1, 12)
                    val hour = (hourText.toIntOrNull() ?: initialHour).coerceIn(0, 23)
                    val minute = (minuteText.toIntOrNull() ?: initialMinute).coerceIn(0, 59)
                    if (title.isNotBlank()) {
                        onSave(task.id, title.trim(), day, month, hour, minute)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF7C3AED),
                    contentColor = Color.White
                )
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = Color(0xFFC7BFE0))
            }
        }
    )
}

@Composable
fun TasksSectionTab(
    tasks: List<StudentTask>,
    onAddTask: (title: String, day: Int, month: Int, reminderEnabled: Boolean) -> Unit,
    onToggleTaskComplete: (Long) -> Unit,
    onToggleTaskReminder: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onEditTask: (Long, String, Int, Int) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val months = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )

    var searchQuery by remember { mutableStateOf("") }
    var isAddingTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudentTask?>(null) }
    var reminderInfoMap by remember { mutableStateOf(loadPersistedReminderInfoMap(context)) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingAction?.invoke()
        pendingAction = null
    }

    fun runWithPermissionIfNeeded(needsNotification: Boolean, action: () -> Unit) {
        if (!needsNotification || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            action()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val filteredTasks = remember(tasks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) tasks
        else tasks.filter { it.title.contains(q, ignoreCase = true) }
    }

    editingTask?.let { currentTask ->
        val existingInfo = reminderInfoMap[currentTask.id]
        val nowCal = Calendar.getInstance()
        val initHour = existingInfo?.hour ?: nowCal.get(Calendar.HOUR_OF_DAY)
        val initMinute = existingInfo?.minute ?: nowCal.get(Calendar.MINUTE)
        val initYear = existingInfo?.year ?: nowCal.get(Calendar.YEAR)

        EditTaskDialog(
            task = currentTask,
            initialHour = initHour,
            initialMinute = initMinute,
            onDismiss = { editingTask = null },
            onSave = { taskId, newTitle, newDay, newMonth, newHour, newMinute ->
                onEditTask(taskId, newTitle, newDay, newMonth)
                val updatedInfo = TaskReminderInfo(
                    hour = newHour,
                    minute = newMinute,
                    year = initYear
                )
                reminderInfoMap = reminderInfoMap + (taskId to updatedInfo)
                savePersistedReminderInfo(context, taskId, updatedInfo)

                if (currentTask.reminderEnabled) {
                    val mText = months.getOrElse(newMonth - 1) { "$newMonth. Ay" }
                    val timeDot = String.format(Locale.getDefault(), "%02d.%02d", newHour, newMinute)
                    TaskReminderScheduler.scheduleDateTimeReminder(
                        context = context.applicationContext,
                        taskId = taskId,
                        title = newTitle,
                        day = newDay,
                        month = newMonth,
                        hourOfDay = newHour,
                        minute = newMinute,
                        dateLabel = "$newDay $mText  $timeDot"
                    )
                }
            }
        )
    }

    LaunchedEffect(tasks, isAddingTask, editingTask) {
        val completedPrefs = context.getSharedPreferences("completed_tasks_prefs", Context.MODE_PRIVATE)
        val completedIds = completedPrefs.getStringSet("completed_ids", emptySet()).orEmpty()
        if (completedIds.isNotEmpty() && tasks.isNotEmpty()) {
            completedIds.forEach { idStr ->
                val idLong = idStr.toLongOrNull()
                if (idLong != null) {
                    val target = tasks.find { it.id == idLong }
                    if (target != null && !target.isCompleted) {
                        onToggleTaskComplete(idLong)
                    }
                }
            }
            completedPrefs.edit().remove("completed_ids").apply()
        }

        val snoozePrefs = context.getSharedPreferences("snoozed_tasks_prefs", Context.MODE_PRIVATE)
        val snoozedIds = snoozePrefs.getStringSet("snoozed_ids", emptySet()).orEmpty()
        if (snoozedIds.isNotEmpty()) {
            val updatedMap = reminderInfoMap.toMutableMap()
            val consumedIds = mutableSetOf<String>()

            snoozedIds.forEach { idStr ->
                val idLong = idStr.toLongOrNull() ?: return@forEach
                val raw = snoozePrefs.getString("snooze_$idStr", null) ?: return@forEach
                val parts = raw.split("|")
                if (parts.size >= 4) {
                    val sDay = parts[0].toIntOrNull()
                    val sMonth = parts[1].toIntOrNull()
                    val sHour = parts[2].toIntOrNull()
                    val sMinute = parts[3].toIntOrNull()
                    val sYear = parts.getOrNull(4)?.toIntOrNull()
                        ?: (updatedMap[idLong]?.year ?: Calendar.getInstance().get(Calendar.YEAR))

                    if (sDay != null && sMonth != null && sHour != null && sMinute != null) {
                        val snoozeInfo = TaskReminderInfo(
                            hour = sHour,
                            minute = sMinute,
                            year = sYear
                        )
                        updatedMap[idLong] = snoozeInfo
                        savePersistedReminderInfo(context, idLong, snoozeInfo)

                        val matchingTask = tasks.find { it.id == idLong }
                        if (matchingTask != null && (matchingTask.day != sDay || matchingTask.month != sMonth)) {
                            onEditTask(idLong, matchingTask.title, sDay, sMonth)
                        }
                        consumedIds.add(idStr)
                    }
                }
            }

            if (updatedMap != reminderInfoMap) {
                reminderInfoMap = updatedMap
            }
            if (consumedIds.isNotEmpty()) {
                val remaining = snoozedIds.toMutableSet().apply { removeAll(consumedIds) }
                val editor = snoozePrefs.edit().putStringSet("snoozed_ids", remaining)
                consumedIds.forEach { editor.remove("snooze_$it") }
                editor.apply()
            }
        }
    }

    if (isAddingTask) {
        NewTodoModalScreen(
            onClose = { isAddingTask = false },
            onSaveTodo = { title, day, month, year, hour, minute, reminderEnabled ->
                runWithPermissionIfNeeded(needsNotification = reminderEnabled) {
                    val tempId = System.currentTimeMillis()
                    onAddTask(title, day, month, reminderEnabled)
                    val targetId = tasks.firstOrNull()?.id ?: tempId
                    val newInfo = TaskReminderInfo(hour, minute, year)
                    reminderInfoMap = reminderInfoMap + (targetId to newInfo)
                    savePersistedReminderInfo(context, targetId, newInfo)

                    if (reminderEnabled) {
                        val mText = months.getOrElse(month - 1) { "$month. Ay" }
                        val timeDot = String.format(Locale.getDefault(), "%02d.%02d", hour, minute)
                        TaskReminderScheduler.scheduleDateTimeReminder(
                            context = context.applicationContext,
                            taskId = targetId,
                            title = title,
                            day = day,
                            month = month,
                            hourOfDay = hour,
                            minute = minute,
                            dateLabel = "$day $mText  $timeDot"
                        )
                    }
                    isAddingTask = false
                }
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Tüm Görevler",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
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
                    colors = noteTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredTasks.isEmpty()) {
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
                                "Henüz görev yok. Sağ alttaki + butonuna basarak yeni yapılacak iş ekleyebilirsin."
                            } else {
                                "Aramanla eşleşen görev bulunamadı."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC7BFE0),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(filteredTasks, key = { it.id }) { task ->
                val monthLabel = months.getOrElse(task.month - 1) { "${task.month}. Ay" }
                val info = reminderInfoMap[task.id]
                val subtitleText = if (info != null) {
                    val hmDot = String.format(Locale.getDefault(), "%02d.%02d", info.hour, info.minute)
                    "${task.day} $monthLabel  $hmDot"
                } else {
                    "${task.day} $monthLabel"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161124))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggleTaskComplete(task.id) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color(0xFF7C3AED),
                                        uncheckedColor = Color(0xFFA89EC9)
                                    )
                                )
                                Column {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = if (task.reminderEnabled) "⏰ $subtitleText" else "🔕 $subtitleText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (task.reminderEnabled) Color(0xFFC084FC) else Color(0xFFA89EC9)
                                    )
                                }
                            }
                            Switch(
                                checked = task.reminderEnabled,
                                onCheckedChange = { enableNext ->
                                    runWithPermissionIfNeeded(needsNotification = enableNext) {
                                        onToggleTaskReminder(task.id)
                                        if (enableNext && info != null) {
                                            val hmDot = String.format(
                                                Locale.getDefault(),
                                                "%02d.%02d",
                                                info.hour,
                                                info.minute
                                            )
                                            TaskReminderScheduler.scheduleDateTimeReminder(
                                                context = context.applicationContext,
                                                taskId = task.id,
                                                title = task.title,
                                                day = task.day,
                                                month = task.month,
                                                hourOfDay = info.hour,
                                                minute = info.minute,
                                                dateLabel = "${task.day} $monthLabel  $hmDot"
                                            )
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF7C3AED)
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { editingTask = task }
                            ) {
                                Text("Düzenle", color = Color(0xFFC084FC))
                            }
                            OutlinedButton(
                                onClick = {
                                    reminderInfoMap = reminderInfoMap - task.id
                                    removePersistedReminderInfo(context, task.id)
                                    onDeleteTask(task.id)
                                }
                            ) {
                                Text("Sil", color = Color(0xFFE9D5FF))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { isAddingTask = true },
            shape = CircleShape,
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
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
private fun NewTodoModalScreen(
    onClose: () -> Unit,
    onSaveTodo: (
        title: String,
        day: Int,
        month: Int,
        year: Int,
        hour: Int,
        minute: Int,
        reminderEnabled: Boolean
    ) -> Unit
) {
    val wheelData = remember { buildTaskWheelDates(daysBefore = 30, daysAfter = 30) }
    val wheelDates = wheelData.first
    val initialDateIndex = wheelData.second
    val now = remember { Calendar.getInstance() }

    var todoText by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var pickerVisible by remember { mutableStateOf(false) }

    var selectedDateIdx by remember { mutableIntStateOf(initialDateIndex) }
    var selectedHour by remember { mutableIntStateOf(now.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(now.get(Calendar.MINUTE)) }

    val currentDate = wheelDates.getOrElse(selectedDateIdx) { wheelDates.first() }
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
    val canSave = todoText.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF110D1D))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    text = "✕",
                    fontSize = 20.sp,
                    color = Color.White,
                    modifier = Modifier
                        .clickable { onClose() }
                        .padding(end = 4.dp)
                )
                Text(
                    text = "Yeni Yapılacak İş",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = "Kaydet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (canSave) Color(0xFFB388FF) else Color(0xFF6B5F8A),
                modifier = Modifier
                    .clickable(enabled = canSave) {
                        onSaveTodo(
                            todoText.trim(),
                            currentDate.day,
                            currentDate.month,
                            currentDate.year,
                            selectedHour,
                            selectedMinute,
                            reminderEnabled
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142C)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF332752), RoundedCornerShape(18.dp))
        ) {
            OutlinedTextField(
                value = todoText,
                onValueChange = { todoText = it },
                placeholder = {
                    Text(
                        text = "Yapılacak öğesi ekle",
                        color = Color(0xFF9C91BE)
                    )
                },
                textStyle = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    color = Color.White
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Sentences
                ),
                singleLine = true,
                colors = noteTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF221A38),
                modifier = Modifier
                    .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(50))
                    .clickable {
                        reminderEnabled = true
                        pickerVisible = !pickerVisible
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "⏰", fontSize = 15.sp)
                    Text(
                        text = if (reminderEnabled) {
                            "Uyarıları ayarla • ${currentDate.dayMonthText} $timeFormatted"
                        } else {
                            "Uyarı kapalı"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Switch(
                checked = reminderEnabled,
                onCheckedChange = { checked ->
                    reminderEnabled = checked
                    if (checked) pickerVisible = true
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF7C3AED)
                )
            )
        }

        if (pickerVisible && reminderEnabled) {
            TaskAlarmWheelCard(
                dates = wheelDates,
                selectedDateIdx = selectedDateIdx,
                selectedHour = selectedHour,
                selectedMinute = selectedMinute,
                onSelectDateIdx = { selectedDateIdx = it },
                onSelectHour = { selectedHour = it },
                onSelectMinute = { selectedMinute = it },
                onCancel = { pickerVisible = false },
                onDone = { pickerVisible = false }
            )
        }
    }
}

@Composable
private fun ScrollWheelColumn(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 40.dp
    val wheelHeight = itemHeight * 3
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(selectedIndex) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != selectedIndex) {
            listState.scrollToItem(selectedIndex)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            if (info.visibleItemsInfo.isEmpty()) {
                listState.firstVisibleItemIndex
            } else {
                val centerPx = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                val closest = info.visibleItemsInfo.minByOrNull { item ->
                    abs((item.offset + item.size / 2f) - centerPx)
                }
                closest?.index ?: listState.firstVisibleItemIndex
            }
        }.collect { idx ->
            val safeIdx = idx.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
            if (safeIdx != selectedIndex) {
                onSelectedIndexChange(safeIdx)
            }
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        modifier = modifier.height(wheelHeight)
    ) {
        items(items.size) { index ->
            val isSelected = index == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color(0xFF2B1D4F) else Color.Transparent)
                    .clickable {
                        onSelectedIndexChange(index)
                    }
            ) {
                Text(
                    text = items[index],
                    fontSize = if (isSelected) 19.sp else 15.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (isSelected) Color.White else Color(0xFF8C82AD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TaskAlarmWheelCard(
    dates: List<TaskWheelDate>,
    selectedDateIdx: Int,
    selectedHour: Int,
    selectedMinute: Int,
    onSelectDateIdx: (Int) -> Unit,
    onSelectHour: (Int) -> Unit,
    onSelectMinute: (Int) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val active = dates.getOrElse(selectedDateIdx) { dates.first() }
    val timeStr = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
    val hourLabels = remember { (0..23).map { String.format(Locale.getDefault(), "%02d", it) } }
    val minuteLabels = remember { (0..59).map { String.format(Locale.getDefault(), "%02d", it) } }
    val dateLabels = remember(dates) { dates.map { it.dayMonthText } }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181229)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${active.fullDateHeader} $timeStr",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScrollWheelColumn(
                    items = dateLabels,
                    selectedIndex = selectedDateIdx,
                    onSelectedIndexChange = onSelectDateIdx,
                    modifier = Modifier.weight(1.3f)
                )
                ScrollWheelColumn(
                    items = hourLabels,
                    selectedIndex = selectedHour,
                    onSelectedIndexChange = onSelectHour,
                    modifier = Modifier.weight(0.7f)
                )
                ScrollWheelColumn(
                    items = minuteLabels,
                    selectedIndex = selectedMinute,
                    onSelectedIndexChange = onSelectMinute,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "İptal",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFA89EC9),
                    modifier = Modifier
                        .clickable { onCancel() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7C3AED),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Bitti", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}