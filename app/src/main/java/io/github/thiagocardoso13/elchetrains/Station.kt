package io.github.thiagocardoso13.elchetrains

/** Stations of line C1 shown by the app, with their stop ids in Renfe's GTFS feed. */
enum class Station(val stopId: String, val displayName: String) {
    ELCHE_CARRUS("62102", "Elche-Carrús"),
    ELCHE_PARC("62103", "Elche-Parc"),
    TORRELLANO("62104", "Torrellano"),
    ALICANTE("60911", "Alicante-Terminal"),
}
