package com.pksoftware.emotions.data

// liste de la fiche "Tableau des nuances des émotions"
// un mot présent dans 2 émotions (humilié, intimidé, etc.) n'est posé qu'une fois
// mais compte pour les deux
enum class Emotion(val label: String, val color: Int, val words: List<String>) {
    JOIE(
        "Joie", 0xFFF5A623.toInt(), listOf(
            "amusé", "heureux", "encouragé", "aimé", "léger", "libre", "motivé", "rassuré",
            "amoureux", "joyeux", "content", "comblé", "ébloui", "enthousiaste", "émerveillé",
            "reconnaissant", "plein d'énergie", "fier", "gai", "radieux", "rayonnant", "lumineux",
            "vivant", "ravi", "passionné", "excité", "exalté", "satisfait",
        )
    ),
    COLERE(
        "Colère", 0xFFEF5B25.toInt(), listOf(
            "mécontent", "agacé", "contrarié", "tendu", "excédé", "exaspéré", "énervé", "fâché",
            "grincheux", "haineux", "nerveux", "révolté", "susceptible", "vexé", "impuissant",
            "impatient", "enragé", "furieux", "furax", "irrité", "en rage", "en furie", "frustré",
            "sur les nerfs", "hors de soi", "ulcéré", "scandalisé",
        )
    ),
    PEUR(
        "Peur", 0xFFE8336D.toInt(), listOf(
            "affolé", "alarmé", "apeuré", "anxieux", "angoissé", "craintif", "effrayé", "inquiet",
            "hésitant", "méfiant", "intimidé", "préoccupé", "soucieux", "paniqué", "terrifié",
            "terrorisé", "épouvanté", "vulnérable", "pessimiste", "diminué",
        )
    ),
    TRISTESSE(
        "Tristesse", 0xFF29ABE2.toInt(), listOf(
            "blessé", "bouleversé", "découragé", "déprimé", "désespéré", "éteint", "abattu",
            "anéanti", "honteux", "malheureux", "peiné", "vide / vidé", "seul", "humilié",
            "intéressant", "perdu", "pessimiste", "résigné", "chagriné", "déçu", "las", "accablé",
            "lourd", "mélancolique", "désenchanté", "en détresse",
        )
    ),
    SURPRISE(
        "Surprise", 0xFF1F78D1.toInt(), listOf(
            "incertain", "alerté", "choqué", "bluffé", "abasourdi", "déconcerté", "désorienté",
            "dérangé", "embarrassé", "étonné", "interloqué", "impressionné", "perplexe", "troublé",
            "indécis", "stupéfait", "intéressé",
        )
    ),
    DEGOUT(
        "Dégoût", 0xFF8A6FD1.toInt(), listOf(
            "mal à l'aise", "écœuré", "dégoûté", "repoussé", "rebuté", "répugné", "trahi",
            "ennuyé", "nauséeux",
        )
    ),
    HONTE(
        "Honte", 0xFF0E9E8A.toInt(), listOf(
            "découragé", "fautif", "plein de remords", "plein de mépris", "humilié", "déshonoré",
            "discrédité", "indigné", "intimidé", "confus", "gêné", "embarrassé", "rabaissé",
            "affaibli",
        )
    ),
    CONFIANCE(
        "Confiance", 0xFF2DBE7E.toInt(), listOf(
            "calme", "serein", "apaisé", "confiant", "cool", "détendu", "en paix", "équilibré",
            "inspiré", "optimiste", "accepté", "admiratif", "tranquille d'esprit",
        )
    );

    companion object {
        val allWords: List<String> = entries.flatMap { it.words }.distinct()
    }
}
