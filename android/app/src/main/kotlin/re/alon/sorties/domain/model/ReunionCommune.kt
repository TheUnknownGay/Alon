package re.alon.sorties.domain.model

enum class RegionZone(val code: String, val label: String) {
    LA_REUNION("RE", "La Réunion")
}

enum class ReunionCommune(
    val displayName: String,
    val sector: String,
    val centerLat: Double,
    val centerLng: Double,
    val zone: RegionZone = RegionZone.LA_REUNION
) {
    SAINT_DENIS("Saint-Denis", "Nord", -20.8823, 55.4504),
    SAINTE_MARIE("Sainte-Marie", "Nord", -20.8969, 55.5492),
    SAINTE_SUZANNE("Sainte-Suzanne", "Nord", -20.9056, 55.6075),
    SAINT_ANDRE("Saint-André", "Est", -20.9633, 55.6506),
    BRAS_PANON("Bras-Panon", "Est", -20.9953, 55.6761),
    SAINT_BENOIT("Saint-Benoît", "Est", -21.0339, 55.7128),
    LA_PLAINE_DES_PALMISTES("La Plaine-des-Palmistes", "Est", -21.1356, 55.6247),
    SAINTE_ROSE("Sainte-Rose", "Est", -21.1275, 55.7917),
    SALAZIE("Salazie", "Cirques", -21.0278, 55.5392),
    CILAOS("Cilaos", "Cirques", -21.1342, 55.4714),
    LE_PORT("Le Port", "Ouest", -20.9394, 55.2914),
    LA_POSSESSION("La Possession", "Ouest", -20.9267, 55.3358),
    SAINT_PAUL("Saint-Paul", "Ouest", -21.0097, 55.2708),
    TROIS_BASSINS("Trois-Bassins", "Ouest", -21.1058, 55.2950),
    SAINT_LEU("Saint-Leu", "Ouest", -21.1667, 55.2869),
    LES_AVIRONS("Les Avirons", "Sud", -21.2417, 55.3333),
    ETANG_SALE("L'Étang-Salé", "Sud", -21.2661, 55.3672),
    SAINT_LOUIS("Saint-Louis", "Sud", -21.2867, 55.4092),
    ENTRE_DEUX("Entre-Deux", "Sud", -21.2489, 55.4706),
    SAINT_PIERRE("Saint-Pierre", "Sud", -21.3393, 55.4781),
    LE_TAMPON("Le Tampon", "Sud", -21.2781, 55.5153),
    PETITE_ILE("Petite-Île", "Sud", -21.3536, 55.5639),
    SAINT_JOSEPH("Saint-Joseph", "Sud", -21.3786, 55.6192),
    SAINT_PHILIPPE("Saint-Philippe", "Sud", -21.3592, 55.7675);

    companion object {
        fun fromName(name: String): ReunionCommune? =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
    }
}
