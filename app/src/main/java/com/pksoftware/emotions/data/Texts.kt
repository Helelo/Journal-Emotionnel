package com.pksoftware.emotions.data

import java.text.Normalizer

// textes communs à l'écran de résultats et au PDF

const val NO_YES = "Aucune réponse Oui"
const val ALL_EQUAL = "Toutes à égalité"
const val NOTE = "Chaque pourcentage est calculé sur le nombre de mots de l'émotion. " +
    "Un mot commun à plusieurs émotions n'est proposé qu'une fois mais compte pour chacune."

// insécable pour que le % ne parte pas seul à la ligne
fun Int.pct() = "$this\u00A0%"

fun EmotionScore.fraction() = "$count sur $total"

// "12 sur 20 (60 %), 21 % de tous les Oui"
fun EmotionScore.summary() = "${fraction()} (${percent.pct()}), ${sharePercent.pct()} de tous les Oui"

fun Analysis.mostLabel() = if (dominant.size > 1) "Émotions les plus présentes" else "Émotion la plus présente"

fun Analysis.leastLabel() = if (weakest.size > 1) "Émotions les moins présentes" else "Émotion la moins présente"

fun List<EmotionScore>.names() = joinToString(", ") { it.emotion.label }

// "60 % (12 sur 20)" pour une seule émotion, "25 % chacune" en cas d'égalité
fun List<EmotionScore>.figures() =
    if (size == 1) "${first().percent.pct()} (${first().fraction()})" else "${first().percent.pct()} chacune"

private val accents = Regex("\\p{M}+")

fun String.withoutAccents() = accents.replace(Normalizer.normalize(this, Normalizer.Form.NFD), "")
