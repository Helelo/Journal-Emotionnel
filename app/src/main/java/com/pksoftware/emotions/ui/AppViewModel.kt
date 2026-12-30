package com.pksoftware.emotions.ui

import android.app.Application
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.pksoftware.emotions.data.Emotion
import com.pksoftware.emotions.data.HistoryRepository
import com.pksoftware.emotions.data.TestRecord
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.IOException

private const val TAG = "AppViewModel"

sealed interface Screen {
    data object Home : Screen
    data object Setup : Screen
    data object Test : Screen
    data class Report(val record: TestRecord) : Screen
}

class AppViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = HistoryRepository(app)
    private val prefs = app.getSharedPreferences("preferences", Context.MODE_PRIVATE)

    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    var history by mutableStateOf<List<TestRecord>>(emptyList())
        private set

    // formulaire
    var patientName by mutableStateOf(saved.get<String>("patient").orEmpty())
    var therapistName by mutableStateOf(saved.get<String>("therapist") ?: prefs.getString("therapist", "").orEmpty())
    var event by mutableStateOf(saved.get<String>("event").orEmpty())

    // test en cours
    var words by mutableStateOf<List<String>>(emptyList())
        private set
    private val answers = mutableStateListOf<Boolean>()
    val currentIndex get() = answers.size

    // réponse annulée par "Précédent", rappelée sous le mot
    var undoneAnswer by mutableStateOf<Boolean?>(null)
        private set

    init {
        // Android a pu tuer l'appli en arrière-plan : on reprend le test ou le rapport en cours
        val report = saved.get<String>(REPORT)
        val savedWords = saved.get<ArrayList<String>>(WORDS)
        if (report != null) {
            screen = Screen.Report(TestRecord.fromJson(JSONObject(report)))
        } else if (savedWords != null) {
            words = savedWords
            answers.addAll(saved.get<BooleanArray>(ANSWERS)?.toList().orEmpty())
            screen = Screen.Test
        }
        viewModelScope.launch { history = repository.load() }
    }

    fun openSetup() {
        patientName = ""
        event = ""
        screen = Screen.Setup
    }

    fun startTest() {
        prefs.edit().putString("therapist", therapistName.trim()).apply()
        words = Emotion.allWords.shuffled()
        answers.clear()
        undoneAnswer = null
        saved["patient"] = patientName
        saved["therapist"] = therapistName
        saved["event"] = event
        saved[WORDS] = ArrayList(words)
        saved[ANSWERS] = BooleanArray(0)
        screen = Screen.Test
    }

    fun answer(yes: Boolean) {
        if (currentIndex >= words.size) return
        answers.add(yes)
        undoneAnswer = null
        if (answers.size == words.size) finishTest() else saved[ANSWERS] = answers.toBooleanArray()
    }

    fun undo() {
        if (answers.isEmpty()) return
        undoneAnswer = answers.removeAt(answers.lastIndex)
        saved[ANSWERS] = answers.toBooleanArray()
    }

    private fun finishTest() {
        val yes = words.filterIndexed { i, _ -> answers[i] }.toSet()
        val record = TestRecord.create(patientName.trim(), therapistName.trim(), event.trim(), yes)
        history = listOf(record) + history
        persist()
        openReport(record)
    }

    fun openReport(record: TestRecord) {
        saved.remove<Any>(WORDS)
        saved.remove<Any>(ANSWERS)
        saved[REPORT] = record.toJson().toString()
        screen = Screen.Report(record)
    }

    fun delete(record: TestRecord) {
        history = history - record
        persist()
    }

    fun goHome() {
        words = emptyList()
        answers.clear()
        saved.remove<Any>(WORDS)
        saved.remove<Any>(ANSWERS)
        saved.remove<Any>(REPORT)
        screen = Screen.Home
    }

    private fun persist() {
        val snapshot = history
        viewModelScope.launch {
            try {
                repository.save(snapshot)
            } catch (e: IOException) {
                Log.e(TAG, "sauvegarde de l'historique impossible", e)
                val app = getApplication<Application>()
                Toast.makeText(app, "Impossible d'enregistrer l'historique", Toast.LENGTH_LONG).show()
            }
        }
    }

    private companion object {
        const val WORDS = "words"
        const val ANSWERS = "answers"
        const val REPORT = "report"
    }
}
