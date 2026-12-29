package dev.cashire.hideout.tarkovapi.api

/** Matches tarkov.dev map ids to the map numbers in [dev.cashire.hideout.tarkovapi.room.enums.Maps]. */
internal object MapNumbers {
    const val ANY = -1

    private val numbers = mapOf(
        "55f2d3fd4bdc2d5f408b4567" to 0, // Factory
        "59fc81d786f774390775787e" to 0, // Night Factory
        "56f40101d2720b2a4d8b45d6" to 1, // Customs
        "5704e3c2d2720bac5b8b4567" to 2, // Woods
        "5704e554d2720bac5b8b456e" to 3, // Shoreline
        "5714dbc024597771384a510d" to 4, // Interchange
        "5b0fc42d86f7744a585f9105" to 5, // The Lab
        "6a294a5b5eb5f9a1700417b7" to 5, // The Lab (Dark)
        "5704e5fad2720bc05b8b4567" to 6, // Reserve
        "5704e4dad2720bb55b8b4567" to 7, // Lighthouse
        "5714dc692459777137212e12" to 8, // Streets of Tarkov
        "653e6760052c01c1c805532f" to 9, // Ground Zero
        "65b8d6f5cdde2479cb2a3125" to 9, // Ground Zero 21+
        "68236e8153654e8c1200798a" to 9, // Ground Zero Tutorial
        "6733700029c367a3d40b02af" to 10, // The Labyrinth
        "65cc8f81a9aac3e77d0cfd3e" to 11, // Terminal
        "69af492a4819ea4ba10a69c5" to 12, // Icebreaker
        "6abfb97d7cf98258c40ebf11" to 13, // End of the Line
    )

    fun of(mapId: String?): Int? = numbers[mapId]

    /** The one map an objective is on, or [ANY] when it can be done on several. */
    fun ofObjective(mapIds: List<String>?): Int = mapIds.orEmpty().map { of(it) ?: ANY }.distinct().singleOrNull() ?: ANY
}
