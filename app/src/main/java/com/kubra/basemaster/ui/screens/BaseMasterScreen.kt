package com.kubra.basemaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kubra.basemaster.TaskNotificationEvents
import com.kubra.basemaster.engine.BitwiseAndSignedEngine
import com.kubra.basemaster.viewmodel.BaseMasterUiState
import com.kubra.basemaster.viewmodel.BaseMasterViewModel
import com.kubra.basemaster.viewmodel.EngineeringTool

private val StudioDarkColors = darkColorScheme(
    primary = Color(0xFF9D6BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281845),
    onPrimaryContainer = Color(0xFFEDE4FF),
    secondary = Color(0xFFC084FC),
    onSecondary = Color(0xFF1A0B2E),
    background = Color(0xFF09070F),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF110D1D),
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF1B152C),
    onSurfaceVariant = Color(0xFFC7BFE0),
    outline = Color(0xFF3A2F5A)
)

private enum class BottomNavSection(
    val label: String,
    val iconGlyph: String,
    val defaultTool: EngineeringTool,
    val tools: List<EngineeringTool>
) {
    LOGIC_LAB(
        label = "LogicLab",
        iconGlyph = "⚡",
        defaultTool = EngineeringTool.BASE_CONVERTER,
        tools = listOf(
            EngineeringTool.BASE_CONVERTER,
            EngineeringTool.SIGNED_BITWISE,
            EngineeringTool.IEEE_754,
            EngineeringTool.RGB_565,
            EngineeringTool.LOGIC_KMAP
        )
    ),
    ELECTRONICS(
        label = "Elektronik",
        iconGlyph = "🔌",
        defaultTool = EngineeringTool.ELECTRONICS_LAB,
        tools = listOf(EngineeringTool.ELECTRONICS_LAB)
    ),
    PDF_SCAN(
        label = "PDF Tarama",
        iconGlyph = "📄",
        defaultTool = EngineeringTool.PDF_SCANNER,
        tools = listOf(
            EngineeringTool.PDF_SCANNER
        )
    ),
    NOTES(
        label = "Notlar",
        iconGlyph = "📝",
        defaultTool = EngineeringTool.NOTES,
        tools = listOf(EngineeringTool.NOTES)
    ),
    TASKS(
        label = "Görevler",
        iconGlyph = "🔔",
        defaultTool = EngineeringTool.TASKS,
        tools = listOf(EngineeringTool.TASKS)
    ),
    FOCUS(
        label = "Odak",
        iconGlyph = "⏱",
        defaultTool = EngineeringTool.POMODORO,
        tools = listOf(EngineeringTool.POMODORO)
    );

    companion object {
        fun fromTool(tool: EngineeringTool): BottomNavSection {
            return entries.firstOrNull { tool in it.tools } ?: LOGIC_LAB
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BaseMasterScreen(
    openTasksTabFromNotification: Boolean = false,
    onConsumeTasksTabNotification: () -> Unit = {},
    viewModel: BaseMasterViewModel = viewModel()
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val state by viewModel.uiState.collectAsState()
    val currentSection = BottomNavSection.fromTool(state.selectedTool)
    val activeCategoryTools = currentSection.tools

    val screenScale = remember(configuration.screenWidthDp) {
        (configuration.screenWidthDp / 390f).coerceIn(0.82f, 1.05f)
    }

    val scaledTypography = remember(screenScale) {
        val base = Typography()
        Typography(
            headlineMedium = base.headlineMedium.copy(
                fontSize = (28f * screenScale).sp,
                lineHeight = (34f * screenScale).sp
            ),
            headlineSmall = base.headlineSmall.copy(
                fontSize = (22f * screenScale).sp,
                lineHeight = (28f * screenScale).sp
            ),
            titleLarge = base.titleLarge.copy(
                fontSize = (20f * screenScale).sp,
                lineHeight = (26f * screenScale).sp
            ),
            titleMedium = base.titleMedium.copy(
                fontSize = (15.5f * screenScale).sp,
                lineHeight = (21f * screenScale).sp
            ),
            bodyMedium = base.bodyMedium.copy(
                fontSize = (13.5f * screenScale).sp,
                lineHeight = (19f * screenScale).sp
            ),
            bodySmall = base.bodySmall.copy(
                fontSize = (11.5f * screenScale).sp,
                lineHeight = (16f * screenScale).sp
            ),
            labelLarge = base.labelLarge.copy(
                fontSize = (13f * screenScale).sp,
                lineHeight = (17f * screenScale).sp
            ),
            labelMedium = base.labelMedium.copy(
                fontSize = (11.5f * screenScale).sp,
                lineHeight = (15f * screenScale).sp
            ),
            labelSmall = base.labelSmall.copy(
                fontSize = (10.5f * screenScale).sp,
                lineHeight = (14f * screenScale).sp
            )
        )
    }

    // 1. Uygulama açıldığında kayıtlı not ve görevleri yükle
    LaunchedEffect(Unit) {
        viewModel.loadSavedData(context)
    }

    // 2. Bildirime tıklandığında doğrudan Görevler sekmesine ve kategorisine geç
    LaunchedEffect(openTasksTabFromNotification) {
        if (openTasksTabFromNotification) {
            viewModel.selectCategory(EngineeringTool.TASKS.category)
            viewModel.selectTool(EngineeringTool.TASKS)
            onConsumeTasksTabNotification()
        }
    }

    // 3. Uygulama açıkken bildirimden "Tamamlandı olarak işaretle"ye basılırsa görevi tamamla
    LaunchedEffect(Unit) {
        TaskNotificationEvents.completedTaskIds.collect { completedTaskId ->
            val taskIdLong = completedTaskId.toLongOrNull() ?: return@collect
            val task = state.tasks.find { it.id == taskIdLong }
            if (task == null || !task.isCompleted) {
                viewModel.toggleTaskComplete(context, taskIdLong)
            }
        }
    }

    MaterialTheme(
        colorScheme = StudioDarkColors,
        typography = scaledTypography
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1F123E),
                                    Color(0xFF110D1D)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(top = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                style = SpanStyle(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White
                                )
                            ) {
                                append("MÜHENDİS ")
                            }
                            withStyle(
                                style = SpanStyle(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFFB388FF)
                                )
                            ) {
                                append("DEFTERİ ✦")
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (activeCategoryTools.size > 1) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeCategoryTools.forEach { tool ->
                                val isToolSelected = state.selectedTool == tool
                                FilterChip(
                                    selected = isToolSelected,
                                    onClick = { viewModel.selectTool(tool) },
                                    label = {
                                        Text(
                                            text = tool.title,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color(0xFF141022),
                                        labelColor = Color(0xFFB7AED4),
                                        selectedContainerColor = Color(0xFF6D28D9),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF100C1C),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    BottomNavSection.entries.forEach { section ->
                        val isSelected = currentSection == section
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                viewModel.selectCategory(section.defaultTool.category)
                                viewModel.selectTool(section.defaultTool)
                            },
                            icon = {
                                Text(
                                    text = section.iconGlyph,
                                    fontSize = (15.5f * screenScale).sp
                                )
                            },
                            label = {
                                Text(
                                    text = section.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = (10.5f * screenScale).sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color(0xFF261742),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF170E2E),
                                Color(0xFF09070F),
                                Color(0xFF07050C)
                            )
                        )
                    )
                    .padding(innerPadding)
            ) {
                when (state.selectedTool) {
                    EngineeringTool.BASE_CONVERTER -> BaseConverterTab(state, viewModel)
                    EngineeringTool.SIGNED_BITWISE -> SignedAndBitwiseTab(state, viewModel)
                    EngineeringTool.IEEE_754 -> Ieee754Tab(state, viewModel)
                    EngineeringTool.RGB_565 -> Rgb565Tab(state, viewModel)
                    EngineeringTool.LOGIC_KMAP -> LogicDesignTab()
                    EngineeringTool.ELECTRONICS_LAB -> ElectronicsTab()
                    EngineeringTool.PDF_SCANNER -> PdfScannerTab(
                        onSendNumberToConverter = { value ->
                            viewModel.updateBaseInput(value, 10)
                            viewModel.selectTool(EngineeringTool.BASE_CONVERTER)
                        },
                        onSendNumberToIeee754 = { floatVal ->
                            viewModel.updateFloatInput(floatVal)
                            viewModel.selectTool(EngineeringTool.IEEE_754)
                        }
                    )
                    EngineeringTool.NOTES -> NotesSectionTab(
                        notes = state.notes,
                        onAddNote = { title, content, courseTag ->
                            viewModel.addNote(context, title, content, courseTag)
                        },
                        onDeleteNote = { noteId ->
                            viewModel.deleteNote(context, noteId)
                        }
                    )
                    EngineeringTool.TASKS -> TasksSectionTab(
                        tasks = state.tasks,
                        onAddTask = { title, day, month, reminderEnabled ->
                            viewModel.addTask(context, title, day, month, reminderEnabled)
                        },
                        onEditTask = { taskId, newTitle, newDay, newMonth ->
                            viewModel.editTask(context, taskId, newTitle, newDay, newMonth)
                        },
                        onToggleTaskComplete = { taskId ->
                            viewModel.toggleTaskComplete(context, taskId)
                        },
                        onToggleTaskReminder = { taskId ->
                            viewModel.toggleTaskReminder(context, taskId)
                        },
                        onDeleteTask = { taskId ->
                            viewModel.deleteTask(context, taskId)
                        }
                    )
                    EngineeringTool.POMODORO -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            WeeklyRoutineSection()
                        }
                        item {
                            FocusTimerSection()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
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
private fun BaseConverterTab(
    state: BaseMasterUiState,
    viewModel: BaseMasterViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Giriş Tabanı",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD8B4FE)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 8, 10, 16).forEach { base ->
                            FilterChip(
                                selected = state.selectedBase == base,
                                onClick = { viewModel.updateBaseInput(state.baseInput, base) },
                                label = {
                                    Text(
                                        text = "Taban $base",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.sp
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
                    OutlinedTextField(
                        value = state.baseInput,
                        onValueChange = { viewModel.updateBaseInput(it, state.selectedBase) },
                        label = { Text("Değer Girin") },
                        singleLine = true,
                        isError = state.baseError != null,
                        colors = studioTextFieldColors(),
                        supportingText = {
                            state.baseError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        state.baseResult?.let { result ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142C))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Dönüşüm Sonuçları",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        ResultRow("DEC (10)", result.decimalValue.toString())
                        ResultRow("BIN (2)", result.binaryValue)
                        ResultRow("OCT (8)", result.octalValue)
                        ResultRow("HEX (16)", result.hexadecimalValue)
                    }
                }
            }
        }

        item {
            Text(
                "Adım Adım Bölme Tabanı",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFD8B4FE)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 8, 16).forEach { target ->
                    FilterChip(
                        selected = state.stepTargetBase == target,
                        onClick = { viewModel.updateStepTargetBase(target) },
                        label = {
                            Text(
                                text = "→ $target",
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF191329),
                            labelColor = Color(0xFFD6CEEE),
                            selectedContainerColor = Color(0xFF7C3AED),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        items(state.conversionSteps, key = { it.stepNumber }) { step ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF2A2044), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141022))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${step.stepNumber}: ${step.dividend} ÷ ${step.divisor}",
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE9D5FF)
                    )
                    Text(
                        text = "Bölüm=${step.quotient} | Kalan=${step.remainderDigit}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedAndBitwiseTab(
    state: BaseMasterUiState,
    viewModel: BaseMasterViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Bit Genişliği",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD8B4FE)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 8, 16, 32).forEach { width ->
                            FilterChip(
                                selected = state.bitWidth == width,
                                onClick = {
                                    viewModel.updateSignedAnalysis(state.signedInput, width)
                                    viewModel.updateBitwise(width = width)
                                },
                                label = { Text("${width}-bit", maxLines = 1, softWrap = false) },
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
                        value = state.signedInput,
                        onValueChange = { viewModel.updateSignedAnalysis(it, state.bitWidth) },
                        label = { Text("İşaretli Ondalık Sayı (örn. -42)") },
                        singleLine = true,
                        colors = studioTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        state.signedResult?.let { signed ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142C))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (signed.isInRange) "Aralık Uygun (${signed.bitWidth}-bit)" else "Uyarı: ${signed.bitWidth}-bit Sınır Dışı",
                            fontWeight = FontWeight.SemiBold,
                            color = if (signed.isInRange) Color(0xFFC084FC) else MaterialTheme.colorScheme.error
                        )
                        ResultRow("Sign-Mag", signed.signMagnitudeBin)
                        ResultRow("1's Comp", signed.onesComplementBin)
                        ResultRow("2's Comp", signed.twosComplementBin)
                        ResultRow("2's Hex", "0x${signed.twosComplementHex}")
                    }
                }
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Bitwise İşlem",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD8B4FE)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BitwiseAndSignedEngine.BitwiseOp.entries.take(4).forEach { op ->
                            FilterChip(
                                selected = state.bitwiseOp == op,
                                onClick = { viewModel.updateBitwise(op = op) },
                                label = { Text(op.name, maxLines = 1, softWrap = false) },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BitwiseAndSignedEngine.BitwiseOp.entries.drop(4).forEach { op ->
                            FilterChip(
                                selected = state.bitwiseOp == op,
                                onClick = { viewModel.updateBitwise(op = op) },
                                label = { Text(op.name, maxLines = 1, softWrap = false) },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.operandA,
                            onValueChange = { viewModel.updateBitwise(aText = it) },
                            label = { Text("A") },
                            singleLine = true,
                            colors = studioTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        if (state.bitwiseOp != BitwiseAndSignedEngine.BitwiseOp.NOT) {
                            OutlinedTextField(
                                value = state.operandB,
                                onValueChange = { viewModel.updateBitwise(bText = it) },
                                label = { Text("B / Kaydırma") },
                                singleLine = true,
                                colors = studioTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF22193B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Bitwise Sonuç",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD8B4FE)
                            )
                            Text(
                                text = state.bitwiseResultText,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Ieee754Tab(
    state: BaseMasterUiState,
    viewModel: BaseMasterViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = state.floatInput,
            onValueChange = { viewModel.updateFloatInput(it) },
            label = { Text("Float Değer (örn. -13.625)") },
            singleLine = true,
            isError = state.floatError != null,
            colors = studioTextFieldColors(),
            supportingText = {
                state.floatError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        state.ieeeResult?.let { ieee ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142C))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "IEEE 754 Single Precision (32-bit)",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    ResultRow("İşaret (1b)", ieee.signBit)
                    ResultRow("Üs Bit (8b)", ieee.exponentBits)
                    ResultRow("Bias / Gerçek Üs", "${ieee.biasedExponentDec} / ${ieee.actualExponent}")
                    ResultRow("Mantissa (23b)", ieee.mantissaBits)
                    ResultRow("Hex (32-bit)", "0x${ieee.hexRepresentation}")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "32-Bit Binary",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD8B4FE)
                    )
                    Text(
                        text = ieee.fullBinary32,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun Rgb565Tab(
    state: BaseMasterUiState,
    viewModel: BaseMasterViewModel
) {
    val rgb = state.rgb565Result
    val previewColor = Color(
        red = rgb.red8 / 255f,
        green = rgb.green8 / 255f,
        blue = rgb.blue8 / 255f
    )
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color(0xFFC084FC),
        activeTrackColor = Color(0xFF8B5CF6),
        inactiveTrackColor = Color(0xFF2B2145)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161124)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF332752), RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewColor)
                        .border(1.5.dp, Color(0xFFD8B4FE), RoundedCornerShape(14.dp))
                )
                Column {
                    Text(
                        "RGB565: ${rgb.hexString}",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                    Text(
                        "R5=${rgb.red5} | G6=${rgb.green6} | B5=${rgb.blue5}",
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFD6CEEE)
                    )
                }
            }
        }

        Text("Red (8-bit): ${rgb.red8}", color = Color(0xFFF5F3FF))
        Slider(
            value = rgb.red8.toFloat(),
            onValueChange = { viewModel.updateRgb888(r = it.toInt()) },
            valueRange = 0f..255f,
            colors = sliderColors
        )

        Text("Green (8-bit): ${rgb.green8}", color = Color(0xFFF5F3FF))
        Slider(
            value = rgb.green8.toFloat(),
            onValueChange = { viewModel.updateRgb888(g = it.toInt()) },
            valueRange = 0f..255f,
            colors = sliderColors
        )

        Text("Blue (8-bit): ${rgb.blue8}", color = Color(0xFFF5F3FF))
        Slider(
            value = rgb.blue8.toFloat(),
            onValueChange = { viewModel.updateRgb888(b = it.toInt()) },
            valueRange = 0f..255f,
            colors = sliderColors
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF4C3582), RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142C))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "16-Bit Binary: ${rgb.binary16}",
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFE9D5FF)
                )
                Text(
                    rgb.cDefineSnippet,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFC7BFE0)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            color = Color.White
        )
    }
}