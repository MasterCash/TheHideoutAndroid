package dev.cashire.hideout.tarkovapi.models

/** A raid location as listed by tarkov.dev, with the bosses that can spawn there. */
data class TarkovMap(
    val id: String,
    val name: String,
    /** The number the app's own map lists use for this map, or null for one the app does not know. */
    val number: Int?,
    val players: String,
    val raidDuration: Int?,
    val bosses: List<Boss>
) {
    data class Boss(
        val name: String,
        val spawnChance: Double,
        val spawnLocations: List<SpawnLocation>,
        val escorts: List<Escort>
    )

    data class SpawnLocation(val name: String, val chance: Double)

    data class Escort(val name: String, val amount: List<Amount>)

    data class Amount(val count: Int, val chance: Double)
}
