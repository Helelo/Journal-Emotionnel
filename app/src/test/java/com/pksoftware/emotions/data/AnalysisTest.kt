package com.pksoftware.emotions.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisTest {
    private fun analysis(vararg yes: String) = TestRecord.create("P", "", "", yes.toSet()).analysis

    @Test
    fun catalogMatchesSheet() {
        assertEquals(listOf(28, 27, 20, 26, 17, 9, 14, 13), Emotion.entries.map { it.words.size })
        Emotion.entries.forEach { assertEquals(it.words.size, it.words.distinct().size) }
        // 5 mots en double : humilié, découragé, embarrassé, intimidé, pessimiste
        assertEquals(149, Emotion.allWords.size)
    }

    @Test
    fun sharedWordCountsForEachEmotion() {
        val a = analysis("humilié")
        val counts = a.scores.associate { it.emotion to it.count }
        assertEquals(1, counts[Emotion.TRISTESSE])
        assertEquals(1, counts[Emotion.HONTE])
        assertEquals(1, a.yesCount)
        // un seul oui, qui appartient aux deux émotions : 100 % des oui pour chacune
        assertTrue(a.scores.filter { it.count == 1 }.all { it.sharePercent == 100 })
    }

    @Test
    fun dominantUsesProportionNotCount() {
        // Dégoût 2/9 = 22 %, Joie 3/28 = 11 %
        val a = analysis("trahi", "nauséeux", "amusé", "ravi", "gai")
        assertEquals(listOf(Emotion.DEGOUT), a.dominant.map { it.emotion })
        assertEquals(22, a.dominant.first().percent)
        assertTrue(a.weakest.all { it.count == 0 })
    }

    @Test
    fun tiesUseDisplayedPercent() {
        // Colère 3/27 et Joie 3/28 s'affichent toutes les deux à 11 %
        val a = analysis("agacé", "tendu", "vexé", "amusé", "ravi", "gai")
        assertEquals(setOf(Emotion.COLERE, Emotion.JOIE), a.dominant.map { it.emotion }.toSet())
        assertTrue(a.dominant.figures().endsWith("chacune"))
    }

    @Test
    fun noYesMeansNoDominant() {
        val a = analysis()
        assertTrue(a.dominant.isEmpty())
        assertEquals(0, a.yesPercent)
    }

    @Test
    fun allYesMeansAllEqual() {
        val a = analysis(*Emotion.allWords.toTypedArray())
        assertTrue(a.allEqual)
        assertEquals(100, a.yesPercent)
    }
}
