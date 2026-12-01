package io.github.thiagocardoso13.elchetrains

/** A direction of travel between two different stations. */
data class Route(val from: Station, val to: Station) {
    init {
        require(from != to) { "A route needs two different stations" }
    }

    fun swapped() = Route(to, from)

    /** Choosing the station already at the other end turns the route around. */
    fun withFrom(station: Station) = if (station == to) swapped() else copy(from = station)

    fun withTo(station: Station) = if (station == from) swapped() else copy(to = station)

    val label get() = "${from.displayName} → ${to.displayName}"

    /** Stored by stop id, which is stable even if the app renames a station. */
    fun encode() = "${from.stopId}>${to.stopId}"

    companion object {
        val DEFAULT = Route(Station.ELCHE_PARC, Station.ALICANTE)

        /** Null for text that no longer describes a route, so old settings never crash the app. */
        fun decode(text: String): Route? {
            val stations = text.split('>').map { id -> Station.entries.find { it.stopId == id } }
            val from = stations.getOrNull(0) ?: return null
            val to = stations.getOrNull(1) ?: return null
            return if (stations.size == 2 && from != to) Route(from, to) else null
        }
    }
}
