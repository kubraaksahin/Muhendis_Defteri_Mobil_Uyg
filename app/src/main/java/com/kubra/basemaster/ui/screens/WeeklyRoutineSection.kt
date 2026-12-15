package com.kubra.basemaster.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class RoutineBlock(
    val id: Long,
    val dayIndex: Int, // 0 = Pzt .. 6 = Paz
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val title: String,
    val tag: String
)

private const val ROUTINE_PREFS_NAME = "basemaster_weekly_routine_storage"
private const val KEY_ROUTINE_BLOCKS_JSON = "saved_routine_blocks_json"

private fun saveRoutineBlocks(context: Context, blocks: List<RoutineBlock>) {
    val array = JSONArray()
    blocks.forEach { block ->
        val obj = JSONObject().apply {
            put("id", block.id)
            put("dayIndex", block.dayIndex)
            put("startHour", block.startHour)
            put("startMinute", block.startMinute)
            put("endHour", block.endHour)
            put("endMinute", block.endMinute)
            put("title", block.title)
            put("tag", block.tag)
        }
        array.put(obj)
    }
    context.applicationContext
        .getSharedPreferences(ROUTINE_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_ROUTINE_BLOCKS_JSON, array.toString())
        .apply()
}

private fun loadRoutineBlocks(context: Context): List<RoutineBlock> {
    val raw = context.applicationContext
        .getSharedPreferences(ROUTINE_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_ROUTINE_BLOCKS_JSON, null) ?: return emptyList()

    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            val title = obj.optString("title", "")
            if (title.isBlank()) return@mapNotNull null
            RoutineBlock(
                id = obj.optLong("id", 0L),
                dayIndex = obj.optInt("dayIndex", 0).coerceIn(0, 6),
                startHour = obj.optInt("startHour", 10).coerceIn(0, 23),
                startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                endHour = obj.optInt("endHour", 11).coerceIn(0, 23),
                endMinute = obj.optInt("endMinute", 30).coerceIn(0, 59),
                title = title,
                tag = obj.optString("tag", "Ders")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private val weekDaysShort = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
private val weekDaysFull = listOf(
    "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
)

private fun currentDayIndexMondayFirst(): Int {
    val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return when (dow) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }
}

private fun formatClock(hour: Int, minute: Int): String {
    return String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
}

@Composable
private fun routineFieldColors() = OutlinedTextFieldDefaults.colors(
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
fun WeeklyRoutineSection(
    onSelectBlockForFocus: ((title: String, durationMinutes: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isCompactScreen = LocalConfiguration.current.screenWidthDp < 380
    val tags = listOf("Ders", "Lab", "Çalışma", "Rutin")
    var selectedDayIndex by remember { mutableIntStateOf(currentDayIndexMondayFirst()) }
    var isAddingBlock by remember { mutableStateOf(false) }

    var blocks by remember { mutableStateOf(emptyList<RoutineBlock>()) }

    var newTitle by remember { mutableStateOf("") }
    var newTag by remember { mutableStateOf("Ders") }
    var startHour by remember { mutableIntStateOf(10) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(11) }
    var endMinute by remember { mutableIntStateOf(30) }

    LaunchedEffect(Unit) {
        blocks = loadRoutineBlocks(context)
    }

    val dayBlocks = remember(blocks, selectedDayIndex) {
        blocks
            .filter { it.dayIndex == selectedDayIndex }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(if (isCompactScreen) 12.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Haftalık Ders & Rutin Programı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = weekDaysFull[selectedDayIndex],
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC084FC)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF241A3D),
                    modifier = Modifier
                        .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(50))
                        .clickable { isAddingBlock = !isAddingBlock }
                ) {
                    Text(
                        text = if (isAddingBlock) "Kapat" else "+ Blok Ekle",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE9D5FF),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(
                            horizontal = if (isCompactScreen) 10.dp else 12.dp,
                            vertical = 6.dp
                        )
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(if (isCompactScreen) 4.dp else 6.dp)
            ) {
                items(weekDaysShort.indices.toList()) { idx ->
                    val selected = idx == selectedDayIndex
                    FilterChip(
                        selected = selected,
                        onClick = { selectedDayIndex = idx },
                        label = {
                            Text(
                                text = weekDaysShort[idx],
                                maxLines = 1,
                                softWrap = false,
                                fontSize = if (isCompactScreen) 12.sp else 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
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

            if (isAddingBlock) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1630)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF3A2F5A), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("Ders veya Rutin Adı") },
                            singleLine = true,
                            colors = routineFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { tag ->
                                FilterChip(
                                    selected = newTag == tag,
                                    onClick = { newTag = tag },
                                    label = { Text(tag, maxLines = 1, softWrap = false) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color(0xFF151024),
                                        labelColor = Color(0xFFD6CEEE),
                                        selectedContainerColor = Color(0xFF6D28D9),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Başlangıç: ${formatClock(startHour, startMinute)}",
                                color = Color(0xFFE9D5FF),
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        startHour = (startHour + 23) % 24
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("-1sa", fontSize = 12.sp, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        startHour = (startHour + 1) % 24
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("+1sa", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bitiş: ${formatClock(endHour, endMinute)}",
                                color = Color(0xFFE9D5FF),
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        endMinute = (endMinute + 30) % 60
                                        if (endMinute == 0) endHour = (endHour + 1) % 24
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("+30dk", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (newTitle.isNotBlank()) {
                                    val created = RoutineBlock(
                                        id = System.currentTimeMillis(),
                                        dayIndex = selectedDayIndex,
                                        startHour = startHour,
                                        startMinute = startMinute,
                                        endHour = endHour,
                                        endMinute = endMinute,
                                        title = newTitle.trim(),
                                        tag = newTag
                                    )
                                    val updated = blocks + created
                                    blocks = updated
                                    saveRoutineBlocks(context, updated)
                                    newTitle = ""
                                    isAddingBlock = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7C3AED),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bloğu Kaydet", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (dayBlocks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A142C))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "${weekDaysFull[selectedDayIndex]} için kayıtlı ders veya rutin bloğu yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFC7BFE0)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayBlocks.forEach { block ->
                        val startTotal = block.startHour * 60 + block.startMinute
                        val endTotal = block.endHour * 60 + block.endMinute
                        val diffMinutes = if (endTotal > startTotal) {
                            (endTotal - startTotal).coerceIn(15, 180)
                        } else {
                            45
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1B152C))
                                .border(1.dp, Color(0xFF332752), RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectBlockForFocus?.invoke(block.title, diffMinutes)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatClock(block.startHour, block.startMinute)} - ${formatClock(block.endHour, block.endMinute)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFC084FC),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF2B1D4F)
                                ) {
                                    Text(
                                        text = block.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE9D5FF),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "✕",
                                    color = Color(0xFFA89EC9),
                                    fontSize = 14.sp,
                                    modifier = Modifier
                                        .clickable {
                                            val updated = blocks.filterNot { it.id == block.id }
                                            blocks = updated
                                            saveRoutineBlocks(context, updated)
                                        }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}