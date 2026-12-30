package com.pksoftware.emotions.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class TestRecord(
    val id: String,
    val patientName: String,
    val therapistName: String,
    val event: String,
    val dateMillis: Long,
    val questionCount: Int,
    // mots Oui et nombre de mots de chaque émotion au moment du test : un ancien
    // rapport ne doit pas changer si la liste de mots est modifiée plus tard
    val yesByEmotion: Map<Emotion, List<String>>,
    val sizes: Map<Emotion, Int>,
) {
    val analysis: Analysis by lazy { Analysis.of(this) }

    val formattedDate: String
        get() = SimpleDateFormat("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRANCE)
            .format(Date(dateMillis))
            .replaceFirstChar { it.titlecase(Locale.FRANCE) }

    val shortDate: String
        get() = SimpleDateFormat("dd/MM/yyyy 'à' HH'h'mm", Locale.FRANCE).format(Date(dateMillis))

    fun toJson(): JSONObject {
        val emotions = JSONObject()
        for (e in Emotion.entries) {
            val yes = JSONArray(yesByEmotion.getValue(e))
            emotions.put(e.name, JSONObject().put("total", sizes.getValue(e)).put("yes", yes))
        }
        return JSONObject()
            .put("id", id)
            .put("patient", patientName)
            .put("therapist", therapistName)
            .put("event", event)
            .put("date", dateMillis)
            .put("count", questionCount)
            .put("emotions", emotions)
    }

    companion object {
        fun create(patientName: String, therapistName: String, event: String, yes: Set<String>) = TestRecord(
            id = UUID.randomUUID().toString(),
            patientName = patientName,
            therapistName = therapistName,
            event = event,
            dateMillis = System.currentTimeMillis(),
            questionCount = Emotion.allWords.size,
            yesByEmotion = byEmotion(yes),
            sizes = currentSizes(),
        )

        fun fromJson(o: JSONObject): TestRecord {
            val emotions = o.optJSONObject("emotions")
            val yesByEmotion: Map<Emotion, List<String>>
            val sizes: Map<Emotion, Int>
            if (emotions != null) {
                yesByEmotion = Emotion.entries.associateWith {
                    emotions.getJSONObject(it.name).getJSONArray("yes").strings()
                }
                sizes = Emotion.entries.associateWith { emotions.getJSONObject(it.name).getInt("total") }
            } else {
                // la 1.0 n'enregistrait que la liste des oui
                yesByEmotion = byEmotion(o.getJSONArray("yes").strings().toSet())
                sizes = currentSizes()
            }
            return TestRecord(
                id = o.getString("id"),
                patientName = o.getString("patient"),
                therapistName = o.getString("therapist"),
                event = o.getString("event"),
                dateMillis = o.getLong("date"),
                questionCount = o.getInt("count"),
                yesByEmotion = yesByEmotion,
                sizes = sizes,
            )
        }

        private fun byEmotion(yes: Set<String>) = Emotion.entries.associateWith { e -> e.words.filter { it in yes } }

        private fun currentSizes() = Emotion.entries.associateWith { it.words.size }

        private fun JSONArray.strings() = (0 until length()).map { getString(it) }
    }
}

data class EmotionScore(
    val emotion: Emotion,
    val selected: List<String>,
    val total: Int,
    val shareOfYes: Float, // part de tous les oui du test, un mot commun à 2 émotions compte dans les deux
) {
    val count get() = selected.size
    val ratio: Float get() = if (total == 0) 0f else count.toFloat() / total
    val percent: Int get() = (ratio * 100).roundToInt()
    val sharePercent: Int get() = (shareOfYes * 100).roundToInt()
}

data class Analysis(val scores: List<EmotionScore>, val yesCount: Int, val questionCount: Int) {
    // égalités jugées sur le pourcentage affiché : deux émotions à 11 % sont à égalité
    val dominant = if (yesCount == 0) emptyList() else scores.filter { it.percent == scores.first().percent }
    val weakest = if (yesCount == 0) emptyList() else scores.filter { it.percent == scores.last().percent }
    val allEqual get() = dominant.size == scores.size
    val yesPercent get() = if (questionCount == 0) 0 else (yesCount * 100f / questionCount).roundToInt()

    companion object {
        fun of(record: TestRecord): Analysis {
            val yesCount = record.yesByEmotion.values.flatten().toSet().size
            val scores = Emotion.entries.map { e ->
                val selected = record.yesByEmotion.getValue(e)
                EmotionScore(
                    emotion = e,
                    selected = selected,
                    total = record.sizes.getValue(e),
                    shareOfYes = if (yesCount == 0) 0f else selected.size.toFloat() / yesCount,
                )
            }.sortedWith(compareByDescending<EmotionScore> { it.ratio }.thenByDescending { it.count })
            return Analysis(scores, yesCount, record.questionCount)
        }
    }
}
