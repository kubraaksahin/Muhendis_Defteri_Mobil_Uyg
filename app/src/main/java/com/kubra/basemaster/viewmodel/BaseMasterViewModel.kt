package com.kubra.basemaster.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.kubra.basemaster.engine.BaseConverterEngine
import com.kubra.basemaster.engine.BitwiseAndSignedEngine
import com.kubra.basemaster.engine.CalculationHistoryItem
import com.kubra.basemaster.engine.Ieee754Engine
import com.kubra.basemaster.engine.Rgb565Engine
import com.kubra.basemaster.engine.StepByStepEngine
import com.kubra.basemaster.engine.StudyAndExportEngine
import com.kubra.basemaster.model.BaseConversionResult
import com.kubra.basemaster.model.ConversionStep
import com.kubra.basemaster.model.Ieee754Breakdown
import com.kubra.basemaster.model.Rgb565Result
import com.kubra.basemaster.model.SignedRepresentation
import com.kubra.basemaster.notifications.TaskReminderScheduler
import com.kubra.basemaster.ui.screens.NotesAndTasksStorage
import com.kubra.basemaster.ui.screens.StudentNote
import com.kubra.basemaster.ui.screens.StudentTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class EngineeringCategory(val title: String) {
    NUMERICAL_LOGIC("Sayısal & Mantık"),
    ELECTRONICS("Elektronik"),
    PDF_AI("PDF & AI"),
    NOTES_TASKS("Not & Görev"),
    FOCUS("Odak")
}

enum class EngineeringTool(
    val title: String,
    val category: EngineeringCategory
) {
    BASE_CONVERTER("Taban & Adım", EngineeringCategory.NUMERICAL_LOGIC),
    SIGNED_BITWISE("İşaretli & Bit", EngineeringCategory.NUMERICAL_LOGIC),
    IEEE_754("IEEE 754 Float", EngineeringCategory.NUMERICAL_LOGIC),
    RGB_565("RGB565 Renk", EngineeringCategory.NUMERICAL_LOGIC),
    LOGIC_KMAP("Boolean & K-Map", EngineeringCategory.NUMERICAL_LOGIC),
    ELECTRONICS_LAB("UART / Direnç / ADC", EngineeringCategory.ELECTRONICS),
    PDF_SCANNER("Belge Tara & PDF", EngineeringCategory.PDF_AI),
    NOTES("Not Defteri", EngineeringCategory.NOTES_TASKS),
    TASKS("Görev & Bildirim", EngineeringCategory.NOTES_TASKS),
    POMODORO("Pomodoro Sayaç", EngineeringCategory.FOCUS)
}

data class BaseMasterUiState(
    val selectedCategory: EngineeringCategory = EngineeringCategory.NUMERICAL_LOGIC,
    val selectedTool: EngineeringTool = EngineeringTool.BASE_CONVERTER,
    // Taban Dönüşümü & Adımlar
    val baseInput: String = "",
    val selectedBase: Int = 10,
    val stepTargetBase: Int = 2,
    val baseResult: BaseConversionResult? = null,
    val conversionSteps: List<ConversionStep> = emptyList(),
    val baseError: String? = null,
    // İşaretli Sayılar & Bit İşlemleri
    val signedInput: String = "",
    val bitWidth: Int = 8,
    val signedResult: SignedRepresentation? = null,
    val bitwiseOp: BitwiseAndSignedEngine.BitwiseOp = BitwiseAndSignedEngine.BitwiseOp.AND,
    val operandA: String = "",
    val operandB: String = "",
    val bitwiseResultText: String = "",
    // IEEE 754 Float
    val floatInput: String = "",
    val ieeeResult: Ieee754Breakdown? = null,
    val floatError: String? = null,
    // RGB565
    val red8: Int = 255,
    val green8: Int = 128,
    val blue8: Int = 64,
    val rgb565Result: Rgb565Result = Rgb565Engine.fromRgb888(255, 128, 64),
    // Not Defteri & Görevler
    val notes: List<StudentNote> = emptyList(),
    val tasks: List<StudentTask> = emptyList(),
    // Geçmiş
    val history: List<CalculationHistoryItem> = emptyList()
)

class BaseMasterViewModel : ViewModel() {

    private val monthNames = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )

    private val _uiState = MutableStateFlow(BaseMasterUiState())
    val uiState: StateFlow<BaseMasterUiState> = _uiState.asStateFlow()

    fun selectCategory(category: EngineeringCategory) {
        val firstInCategory = EngineeringTool.entries.firstOrNull { it.category == category }
            ?: EngineeringTool.BASE_CONVERTER
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedTool = firstInCategory
            )
        }
    }

    fun selectTool(tool: EngineeringTool) {
        _uiState.update {
            it.copy(
                selectedCategory = tool.category,
                selectedTool = tool
            )
        }
    }

    fun updateBaseInput(input: String, base: Int = _uiState.value.selectedBase) {
        val targetBase = _uiState.value.stepTargetBase
        val valid = BaseConverterEngine.isValidInput(input, base)
        if (!valid) {
            _uiState.update {
                it.copy(
                    baseInput = input,
                    selectedBase = base,
                    baseResult = null,
                    conversionSteps = emptyList(),
                    baseError = if (input.isBlank()) null else "$base tabanı için geçersiz karakter"
                )
            }
            return
        }

        val converted = BaseConverterEngine.convertFromBase(input, base)
        val steps = if (converted != null) {
            StepByStepEngine.generateDivisionSteps(converted.decimalValue, targetBase)
        } else {
            emptyList()
        }

        _uiState.update {
            it.copy(
                baseInput = input,
                selectedBase = base,
                baseResult = converted,
                conversionSteps = steps,
                baseError = if (converted == null) "Sayı taşması veya geçersiz format" else null
            )
        }
    }

    fun updateStepTargetBase(targetBase: Int) {
        val currentDec = _uiState.value.baseResult?.decimalValue
        val steps = if (currentDec != null) {
            StepByStepEngine.generateDivisionSteps(currentDec, targetBase)
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(stepTargetBase = targetBase, conversionSteps = steps)
        }
    }

    fun updateSignedAnalysis(input: String, width: Int = _uiState.value.bitWidth) {
        val parsed = input.trim().toLongOrNull()
        _uiState.update {
            it.copy(
                signedInput = input,
                bitWidth = width,
                signedResult = parsed?.let { value -> BitwiseAndSignedEngine.analyzeSigned(value, width) }
            )
        }
    }

    fun updateBitwise(
        op: BitwiseAndSignedEngine.BitwiseOp = _uiState.value.bitwiseOp,
        aText: String = _uiState.value.operandA,
        bText: String = _uiState.value.operandB,
        width: Int = _uiState.value.bitWidth
    ) {
        val aVal = aText.trim().toLongOrNull() ?: 0L
        val bVal = bText.trim().toLongOrNull() ?: 0L
        val (resDec, resBin) = BitwiseAndSignedEngine.computeBitwise(op, aVal, bVal, width)
        _uiState.update {
            it.copy(
                bitwiseOp = op,
                operandA = aText,
                operandB = bText,
                bitwiseResultText = "$resDec ($resBin)"
            )
        }
    }

    fun updateFloatInput(input: String) {
        val trimmed = input.trim().replace(',', '.')
        val parsed = trimmed.toFloatOrNull()
        if (parsed == null || parsed.isNaN()) {
            _uiState.update {
                it.copy(
                    floatInput = input,
                    ieeeResult = null,
                    floatError = if (input.isBlank()) null else "Geçerli bir ondalıklı sayı gir"
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                floatInput = input,
                ieeeResult = Ieee754Engine.analyzeFloat(parsed),
                floatError = null
            )
        }
    }

    fun updateRgb888(r: Int = _uiState.value.red8, g: Int = _uiState.value.green8, b: Int = _uiState.value.blue8) {
        val cr = r.coerceIn(0, 255)
        val cg = g.coerceIn(0, 255)
        val cb = b.coerceIn(0, 255)
        _uiState.update {
            it.copy(
                red8 = cr,
                green8 = cg,
                blue8 = cb,
                rgb565Result = Rgb565Engine.fromRgb888(cr, cg, cb)
            )
        }
    }

    fun loadSavedData(context: Context) {
        val savedNotes = NotesAndTasksStorage.loadNotes(context)
        val savedTasks = NotesAndTasksStorage.loadTasks(context)
        _uiState.update { current ->
            current.copy(
                notes = if (savedNotes.isNotEmpty()) savedNotes else current.notes,
                tasks = if (savedTasks.isNotEmpty()) savedTasks else current.tasks
            )
        }
    }

    fun addNote(context: Context, title: String, content: String, courseTag: String) {
        val newNote = StudentNote(
            id = System.currentTimeMillis(),
            title = title,
            content = content,
            courseTag = courseTag
        )
        _uiState.update { state ->
            val updated = listOf(newNote) + state.notes
            NotesAndTasksStorage.saveNotes(context, updated)
            state.copy(notes = updated)
        }
    }

    fun deleteNote(context: Context, noteId: Long) {
        _uiState.update { state ->
            val updated = state.notes.filterNot { it.id == noteId }
            NotesAndTasksStorage.saveNotes(context, updated)
            state.copy(notes = updated)
        }
    }

    fun addTask(context: Context, title: String, day: Int, month: Int, reminderEnabled: Boolean) {
        val newTask = StudentTask(
            id = System.currentTimeMillis(),
            title = title,
            day = day,
            month = month,
            reminderEnabled = reminderEnabled,
            isCompleted = false
        )
        _uiState.update { state ->
            val updated = listOf(newTask) + state.tasks
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }

        if (reminderEnabled) {
            val monthLabel = monthNames.getOrElse(month - 1) { "$month. Ay" }
            TaskReminderScheduler.scheduleDayMonthReminder(
                context = context.applicationContext,
                taskId = newTask.id,
                title = newTask.title,
                day = day,
                month = month,
                dateLabel = "$day $monthLabel"
            )
        }
    }

    fun editTask(context: Context, taskId: Long, newTitle: String, newDay: Int, newMonth: Int) {
        val trimmedTitle = newTitle.trim()
        if (trimmedTitle.isEmpty()) return

        var updatedTask: StudentTask? = null
        _uiState.update { state ->
            val updated = state.tasks.map { task ->
                if (task.id == taskId) {
                    val edited = task.copy(
                        title = trimmedTitle,
                        day = newDay,
                        month = newMonth
                    )
                    updatedTask = edited
                    edited
                } else {
                    task
                }
            }
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }

        updatedTask?.let { task ->
            if (task.reminderEnabled) {
                val monthLabel = monthNames.getOrElse(task.month - 1) { "$task. Ay" }
                TaskReminderScheduler.scheduleDayMonthReminder(
                    context = context.applicationContext,
                    taskId = task.id,
                    title = task.title,
                    day = task.day,
                    month = task.month,
                    dateLabel = "${task.day} $monthLabel"
                )
            }
        }
    }

    fun toggleTaskComplete(context: Context, taskId: Long) {
        _uiState.update { state ->
            val updated = state.tasks.map { task ->
                if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
            }
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }
    }

    fun syncCompletedTasksFromPrefs(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences("completed_tasks_prefs", Context.MODE_PRIVATE)
        val completedIds = prefs.getStringSet("completed_ids", emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            .orEmpty()

        if (completedIds.isEmpty()) return

        _uiState.update { state ->
            val updated = state.tasks.map { task ->
                if (task.id in completedIds) task.copy(isCompleted = true) else task
            }
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }
    }

    fun toggleTaskReminder(context: Context, taskId: Long) {
        var updatedTask: StudentTask? = null
        _uiState.update { state ->
            val updated = state.tasks.map { task ->
                if (task.id == taskId) {
                    val toggled = task.copy(reminderEnabled = !task.reminderEnabled)
                    updatedTask = toggled
                    toggled
                } else {
                    task
                }
            }
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }

        updatedTask?.let { task ->
            if (task.reminderEnabled) {
                val monthLabel = monthNames.getOrElse(task.month - 1) { "$task. Ay" }
                TaskReminderScheduler.scheduleDayMonthReminder(
                    context = context.applicationContext,
                    taskId = task.id,
                    title = task.title,
                    day = task.day,
                    month = task.month,
                    dateLabel = "${task.day} $monthLabel"
                )
            } else {
                TaskReminderScheduler.cancelReminder(context.applicationContext, task.id)
            }
        }
    }

    fun deleteTask(context: Context, taskId: Long) {
        TaskReminderScheduler.cancelReminder(context.applicationContext, taskId)
        _uiState.update { state ->
            val updated = state.tasks.filterNot { it.id == taskId }
            NotesAndTasksStorage.saveTasks(context, updated)
            state.copy(tasks = updated)
        }
    }

    fun addHistory(
        category: String,
        title: String,
        inputSummary: String,
        outputSummary: String
    ) {
        val item = CalculationHistoryItem(
            id = UUID.randomUUID().toString(),
            category = category,
            title = title,
            inputSummary = inputSummary,
            outputSummary = outputSummary,
            timestamp = StudyAndExportEngine.currentTimestamp()
        )
        _uiState.update { it.copy(history = listOf(item) + it.history) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }
}