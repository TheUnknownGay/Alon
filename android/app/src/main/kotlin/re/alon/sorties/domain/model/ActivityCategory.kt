package re.alon.sorties.domain.model

enum class ActivityCategory(val firestoreValue: String, val labelFr: String) {
    SPORT("sport", "Sport"),
    RANDONNEE_NATURE("randonnee_nature", "Randonnée et nature"),
    PLAGE_DETENTE("plage_detente", "Plage et détente"),
    CULTURE_PATRIMOINE("culture_patrimoine", "Culture et patrimoine"),
    PHOTOGRAPHIE("photographie", "Photographie"),
    MUSIQUE("musique", "Musique"),
    GASTRONOMIE("gastronomie", "Gastronomie"),
    JEUX_LOISIRS("jeux_loisirs", "Jeux et loisirs"),
    SORTIES_AMIS("sorties_amis", "Sorties entre amis"),
    DECOUVERTES_TOURISTIQUES("decouvertes_touristiques", "Découvertes touristiques"),
    EVENEMENTS("evenements", "Événements"),
    AUTRES("autres", "Autres");

    companion object {
        fun fromFirestore(value: String): ActivityCategory =
            entries.firstOrNull { it.firestoreValue == value } ?: AUTRES
    }
}
