package com.example.duo.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.duo.model.CalcHistoryEntity
import com.example.duo.model.DuoView
import com.example.duo.model.NoteEntity
import com.example.duo.model.NotesPanel
import com.example.duo.util.MathEvaluator
import com.example.duo.util.SoundManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DuoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val dao = db.duoDao()
    private val prefs = application.getSharedPreferences("duo_prefs", Context.MODE_PRIVATE)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // --- Navigation & View State (Restored from previous session!) ---
    private val savedViewStr = prefs.getString("last_view", "calc") ?: "calc"
    val currentView = MutableStateFlow(if (savedViewStr == "notes") DuoView.NOTES else DuoView.CALCULATOR)

    private val savedPanelStr = prefs.getString("last_panel", "list") ?: "list"
    val notesPanel = MutableStateFlow(if (savedPanelStr == "editor") NotesPanel.EDITOR else NotesPanel.LIST)

    val editingNoteId = MutableStateFlow<String?>(prefs.getString("last_note_id", null))

    // --- Settings State ---
    val isLightMode = MutableStateFlow(prefs.getBoolean("is_light_mode", false))
    val accentChoice = MutableStateFlow(prefs.getString("accent_choice", "auto") ?: "auto")
    val thousandsSeparator = MutableStateFlow(prefs.getBoolean("thousands_separator", true))
    val decimalPlaces = MutableStateFlow(prefs.getString("decimal_places", "auto") ?: "auto")
    val hapticFeedback = MutableStateFlow(prefs.getBoolean("haptic_feedback", true))
    val soundEffectsEnabled = MutableStateFlow(prefs.getBoolean("sound_effects", true))
    val sortMode = MutableStateFlow(prefs.getString("sort_mode", "pinned") ?: "pinned")

    // --- Sheets & Popups ---
    val isHistorySheetOpen = MutableStateFlow(false)
    val isSettingsSheetOpen = MutableStateFlow(false)
    val isSortMenuOpen = MutableStateFlow(false)
    val toastMessage = MutableStateFlow<String?>(null)

    // --- Calculator State (Restored from previous session!) ---
    val calculatorExpression = MutableStateFlow(prefs.getString("last_expression", "") ?: "")
    val liveResult = MutableStateFlow(prefs.getString("last_result", "") ?: "")
    val isResultEquals = MutableStateFlow(prefs.getBoolean("last_is_equals", false))
    val isCalcError = MutableStateFlow(false)
    private var openParensCount = 0

    fun saveSessionState() {
        prefs.edit()
            .putString("last_view", if (currentView.value == DuoView.NOTES) "notes" else "calc")
            .putString("last_panel", if (notesPanel.value == NotesPanel.EDITOR) "editor" else "list")
            .putString("last_note_id", editingNoteId.value)
            .putString("last_expression", calculatorExpression.value)
            .putString("last_result", liveResult.value)
            .putBoolean("last_is_equals", isResultEquals.value)
            .apply()
    }

    // --- Notes State ---
    val searchQuery = MutableStateFlow("")
    val allNotes = dao.getAllNotesFlow().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val calcHistory = dao.getHistoryFlow().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Active Note for Editor
    val activeNote = editingNoteId.flatMapLatest { id ->
        if (id != null) dao.getNoteById(id) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        SoundManager.setSoundEnabled(soundEffectsEnabled.value)
        seedInitialNotesIfNeeded()
    }

    private fun seedInitialNotesIfNeeded() {
        viewModelScope.launch {
            val count = dao.getNotesCount()
            val hasSeeded = prefs.getBoolean("has_seeded_v1", false)
            if (count == 0 && !hasSeeded) {
                val sampleNotes = listOf(
                    NoteEntity(
                        id = "welcome_1",
                        title = "Welcome to Duo",
                        body = "[x] 1 leter oil\n[x] 2 kg potato\n[ ] 5 kg tomato\n[ ] pubg\n[ ] free fire\n[ ] bgmi",
                        isStarred = true,
                        colorIndex = 0,
                        updatedAt = System.currentTimeMillis() - 3600000
                    ),
                    NoteEntity(
                        id = "ideas_2",
                        title = "Ideas",
                        body = "1. Premium dark & light UI — done\n2. Bottom dock with animated glider — done\n3. Live calculator preview — done\n4. Fast Room persistence — done",
                        isStarred = false,
                        colorIndex = 1,
                        updatedAt = System.currentTimeMillis() - 7200000
                    )
                )
                dao.insertNotes(sampleNotes)
                prefs.edit().putBoolean("has_seeded_v1", true).apply()
            }
        }
    }

    // --- Haptic Feedback ---
    fun triggerHaptic() {
        if (!hapticFeedback.value) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(12)
            }
        } catch (_: Exception) {}
    }

    // --- Toast Helper ---
    private var toastJob: Job? = null
    fun showToast(msg: String) {
        toastJob?.cancel()
        toastMessage.value = msg
        toastJob = viewModelScope.launch {
            delay(1800)
            toastMessage.value = null
        }
    }

    // ==========================================
    // CALCULATOR ACTIONS
    // ==========================================
    fun onNumber(n: String) {
        triggerHaptic()
        SoundManager.playTap()
        if (isResultEquals.value) {
            calculatorExpression.value = ""
            isResultEquals.value = false
            openParensCount = 0
        }
        calculatorExpression.value += n
        updateLivePreview()
    }

    fun onDot() {
        triggerHaptic()
        SoundManager.playTap()
        if (isResultEquals.value) {
            calculatorExpression.value = ""
            isResultEquals.value = false
            openParensCount = 0
        }
        val current = calculatorExpression.value
        val lastNumberSegment = current.takeLastWhile { it.isDigit() || it == '.' }
        if (!lastNumberSegment.contains('.')) {
            calculatorExpression.value = if (lastNumberSegment.isEmpty()) current + "0." else current + "."
            updateLivePreview()
        }
    }

    fun onOperator(op: String) {
        triggerHaptic()
        SoundManager.playTap()
        isResultEquals.value = false
        val current = calculatorExpression.value
        if (current.isEmpty()) {
            if (op == "−") {
                calculatorExpression.value = "−"
                updateLivePreview()
            }
            return
        }
        val lastChar = current.last()
        if (lastChar == '+' || lastChar == '−' || lastChar == '×' || lastChar == '÷') {
            calculatorExpression.value = current.dropLast(1) + op
        } else if (lastChar == '(') {
            if (op == "−") {
                calculatorExpression.value = current + "−"
            }
        } else {
            calculatorExpression.value = current + op
        }
        updateLivePreview()
    }

    fun onParenthesis() {
        triggerHaptic()
        SoundManager.playTap()
        isResultEquals.value = false
        val current = calculatorExpression.value
        val lastChar = current.lastOrNull()
        val canOpen = lastChar == null || lastChar == '+' || lastChar == '−' || lastChar == '×' || lastChar == '÷' || lastChar == '('

        if (canOpen) {
            if (openParensCount < 8) {
                calculatorExpression.value = current + "("
                openParensCount++
            }
        } else if (openParensCount > 0 && (lastChar?.isDigit() == true || lastChar == ')')) {
            calculatorExpression.value = current + ")"
            openParensCount--
        }
        updateLivePreview()
    }

    fun onNegate() {
        triggerHaptic()
        SoundManager.playTap()
        isResultEquals.value = false
        val current = calculatorExpression.value
        if (current.isEmpty()) {
            calculatorExpression.value = "−"
            updateLivePreview()
            return
        }

        val match = "([0-9.]+)$".toRegex().find(current)
        if (match != null) {
            val segment = match.value
            val before = current.substring(0, current.length - segment.length)
            calculatorExpression.value = if (before.endsWith("−") && (before.length == 1 || "+−×÷(".contains(before.takeLast(2).first()))) {
                before.dropLast(1) + segment
            } else {
                before + "−" + segment
            }
            updateLivePreview()
        }
    }

    fun onBackspace() {
        triggerHaptic()
        SoundManager.playDelete()
        isResultEquals.value = false
        val current = calculatorExpression.value
        if (current.isNotEmpty()) {
            val removed = current.last()
            if (removed == '(') openParensCount = maxOf(0, openParensCount - 1)
            if (removed == ')') openParensCount++
            calculatorExpression.value = current.dropLast(1)
            updateLivePreview()
        }
    }

    fun onClear() {
        triggerHaptic()
        SoundManager.playDelete()
        calculatorExpression.value = ""
        liveResult.value = ""
        isResultEquals.value = false
        isCalcError.value = false
        openParensCount = 0
    }

    fun onEquals() {
        triggerHaptic()
        SoundManager.playEquals()
        val expr = calculatorExpression.value.trim()
        if (expr.isEmpty()) return

        try {
            val evaluated = MathEvaluator.evaluate(expr)
            val formatted = MathEvaluator.formatResult(
                n = evaluated,
                thousandsSeparator = thousandsSeparator.value,
                decimalPlaces = decimalPlaces.value
            )

            // Save calculation to History entity
            viewModelScope.launch {
                dao.insertHistory(
                    CalcHistoryEntity(
                        expression = expr,
                        result = formatted,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }

            calculatorExpression.value = formatted.replace(",", "")
            liveResult.value = formatted
            isResultEquals.value = true
            isCalcError.value = false
            openParensCount = 0
        } catch (_: Exception) {
            isCalcError.value = true
            liveResult.value = "Invalid expression"
        }
    }

    private fun updateLivePreview() {
        val expr = calculatorExpression.value.trim()
        if (expr.isEmpty()) {
            liveResult.value = ""
            isCalcError.value = false
            return
        }

        try {
            val evaluated = MathEvaluator.evaluate(expr)
            val formatted = MathEvaluator.formatResult(
                n = evaluated,
                thousandsSeparator = thousandsSeparator.value,
                decimalPlaces = decimalPlaces.value
            )
            liveResult.value = formatted
            isCalcError.value = false
        } catch (_: Exception) {
            liveResult.value = ""
        }
    }

    fun loadHistoryEntry(entry: CalcHistoryEntity) {
        SoundManager.playTap()
        calculatorExpression.value = entry.result.replace(",", "")
        liveResult.value = entry.result
        isResultEquals.value = true
        isCalcError.value = false
        openParensCount = 0
        isHistorySheetOpen.value = false
        currentView.value = DuoView.CALCULATOR
        showToast("Loaded from history")
    }

    fun clearAllHistory() {
        SoundManager.playDelete()
        viewModelScope.launch {
            dao.deleteAllHistory()
            showToast("History cleared")
        }
    }

    // ==========================================
    // NOTES ACTIONS
    // ==========================================
    fun createNewNote() {
        SoundManager.playAdd()
        val newId = "note_${UUID.randomUUID()}"
        val newNote = NoteEntity(
            id = newId,
            title = "",
            body = "",
            isStarred = false,
            colorIndex = (0..5).random(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.insertOrUpdateNote(newNote)
            editingNoteId.value = newId
            notesPanel.value = NotesPanel.EDITOR
            saveSessionState()
        }
    }

    fun openNote(note: NoteEntity) {
        SoundManager.playTap()
        editingNoteId.value = note.id
        notesPanel.value = NotesPanel.EDITOR
        saveSessionState()
    }

    fun closeEditor() {
        SoundManager.playTap()
        notesPanel.value = NotesPanel.LIST
        editingNoteId.value = null
        saveSessionState()
    }

    fun updateNoteDraft(title: String, body: String) {
        val currentId = editingNoteId.value ?: return
        val currentNote = activeNote.value ?: return
        if (currentNote.title == title && currentNote.body == body) return

        viewModelScope.launch {
            dao.insertOrUpdateNote(
                currentNote.copy(
                    title = title,
                    body = body,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleStarCurrentNote() {
        val note = activeNote.value ?: return
        val newStar = !note.isStarred
        SoundManager.playCheck()
        viewModelScope.launch {
            dao.insertOrUpdateNote(
                note.copy(
                    isStarred = newStar,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showToast(if (newStar) "Pinned to top" else "Unpinned")
        }
    }

    fun deleteCurrentNote() {
        val currentId = editingNoteId.value ?: return
        SoundManager.playDelete()
        viewModelScope.launch {
            dao.deleteNoteById(currentId)
            closeEditor()
            showToast("Note deleted")
        }
    }

    fun deleteAllNotes() {
        SoundManager.playDelete()
        viewModelScope.launch {
            dao.deleteAllNotes()
            closeEditor()
            showToast("All notes deleted")
        }
    }

    fun setSortMode(mode: String) {
        SoundManager.playTap()
        sortMode.value = mode
        prefs.edit().putString("sort_mode", mode).apply()
        isSortMenuOpen.value = false
        showToast("Sorted")
    }

    // ==========================================
    // SETTINGS ACTIONS
    // ==========================================
    fun toggleLightMode(enabled: Boolean) {
        SoundManager.playTap()
        isLightMode.value = enabled
        prefs.edit().putBoolean("is_light_mode", enabled).apply()
        showToast(if (enabled) "Light mode enabled" else "Dark mode enabled")
    }

    fun setAccent(accent: String) {
        SoundManager.playTap()
        accentChoice.value = accent
        prefs.edit().putString("accent_choice", accent).apply()
        showToast("Accent updated")
    }

    fun toggleThousands(enabled: Boolean) {
        SoundManager.playTap()
        thousandsSeparator.value = enabled
        prefs.edit().putBoolean("thousands_separator", enabled).apply()
        updateLivePreview()
    }

    fun setDecimalPlaces(places: String) {
        SoundManager.playTap()
        decimalPlaces.value = places
        prefs.edit().putString("decimal_places", places).apply()
        updateLivePreview()
        showToast(if (places == "auto") "Auto precision" else "$places decimal places")
    }

    fun toggleHaptic(enabled: Boolean) {
        hapticFeedback.value = enabled
        prefs.edit().putBoolean("haptic_feedback", enabled).apply()
        if (enabled) triggerHaptic()
        showToast(if (enabled) "Haptics on" else "Haptics off")
    }

    fun toggleSound(enabled: Boolean) {
        soundEffectsEnabled.value = enabled
        prefs.edit().putBoolean("sound_effects", enabled).apply()
        SoundManager.setSoundEnabled(enabled)
        if (enabled) SoundManager.playCheck()
        showToast(if (enabled) "Sound effects on" else "Sound effects off")
    }

    // ==========================================
    // BACKUP & RESTORE
    // ==========================================
    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "duo")
        root.put("version", 1)
        root.put("timestamp", System.currentTimeMillis())

        val notesArray = JSONArray()
        allNotes.value.forEach { note ->
            val nObj = JSONObject()
            nObj.put("id", note.id)
            nObj.put("title", note.title)
            nObj.put("body", note.body)
            nObj.put("isStarred", note.isStarred)
            nObj.put("colorIndex", note.colorIndex)
            nObj.put("updatedAt", note.updatedAt)
            notesArray.put(nObj)
        }
        root.put("notes", notesArray)

        val histArray = JSONArray()
        calcHistory.value.forEach { h ->
            val hObj = JSONObject()
            hObj.put("expression", h.expression)
            hObj.put("result", h.result)
            hObj.put("timestamp", h.timestamp)
            histArray.put(hObj)
        }
        root.put("history", histArray)

        return root.toString(2)
    }

    fun importBackupJson(jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            val notesArr = root.optJSONArray("notes") ?: return false
            val parsedNotes = mutableListOf<NoteEntity>()
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.getJSONObject(i)
                parsedNotes.add(
                    NoteEntity(
                        id = obj.getString("id"),
                        title = obj.optString("title", ""),
                        body = obj.optString("body", ""),
                        isStarred = obj.optBoolean("isStarred", false),
                        colorIndex = obj.optInt("colorIndex", 0),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val histArr = root.optJSONArray("history")
            val parsedHistory = mutableListOf<CalcHistoryEntity>()
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val obj = histArr.getJSONObject(i)
                    parsedHistory.add(
                        CalcHistoryEntity(
                            expression = obj.getString("expression"),
                            result = obj.getString("result"),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }

            viewModelScope.launch {
                dao.insertNotes(parsedNotes)
                if (parsedHistory.isNotEmpty()) {
                    dao.insertHistories(parsedHistory)
                }
                showToast("Backup restored (${parsedNotes.size} notes)")
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
