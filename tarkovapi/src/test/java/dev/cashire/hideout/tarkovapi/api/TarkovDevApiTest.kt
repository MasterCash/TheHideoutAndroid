package dev.cashire.hideout.tarkovapi.api

import dev.cashire.hideout.tarkovapi.room.models.Quest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Runs the data code on small pieces cut out of real tarkov.dev responses. */
class TarkovDevApiTest {

    private val requested = mutableListOf<String>()
    private val api = TarkovDevApi { path ->
        synchronized(requested) { requested += path }
        val name = path.removePrefix("regular/")
        javaClass.getResourceAsStream("/tarkovdev/$name.json")!!.reader()
    }

    private fun quest(id: String): Quest = runBlocking { api.quests(api.pricing()).first { it.id == id } }

    @Test
    fun `item has a name, flea price and trader prices`() = runBlocking {
        val shotgun = api.pricing().getValue("54491c4f4bdc2db1078b4568")

        assertEquals("MP-133 12ga pump-action shotgun", shotgun.name)
        assertEquals("MP-133", shotgun.shortName)
        assertEquals(31701, shotgun.avg24hPrice)

        val flea = shotgun.buyFor!!.single()
        assertEquals("fleaMarket", flea.source)
        assertEquals(31701, flea.price)
        assertEquals("playerLevel" to 15, flea.requirements.single().let { it.type to it.value })

        val peacekeeper = shotgun.sellFor!!.first { it.source == "peacekeeper" }
        assertEquals("EUR", peacekeeper.currency)
        assertEquals(47, peacekeeper.price)
        assertEquals(5921, peacekeeper.getPriceAsRoubles())

        assertEquals(4, shotgun.containsItem!!.size)
        assertTrue(shotgun.containsItem!!.all { it.item?.name != null && it.count == 1 })
    }

    @Test
    fun `item locked behind a quest keeps the quest id`() = runBlocking {
        val offer = api.pricing().getValue("5b4391a586f7745321235ab2").buyFor!!.first { it.source == "mechanic" }

        assertTrue(offer.isQuestLocked())
        assertEquals("5b47926a86f7747ccc057c15", offer.requiredQuestId())
        assertEquals("loyaltyLevel", offer.requirements.first().type)
    }

    @Test
    fun `item banned from the flea market has no flea price`() = runBlocking {
        val coin = api.pricing().getValue("5d235b4d86f7742e017bc88a")

        assertEquals(true, coin.noFlea)
        assertFalse((coin.buyFor!! + coin.sellFor!!).any { it.isFleaMarket() })
    }

    @Test
    fun `craft names its station and marks tools`() = runBlocking {
        val craft = api.crafts(api.pricing()).first { it.id == "655b457c9db22d43ab42b706" }

        assertEquals("Workbench level 2", craft.source)
        assertEquals("Workbench", craft.getSourceName())
        assertEquals(2, craft.getSourceLevel())
        assertEquals(100, craft.rewardQuantity())
        assertEquals(listOf(120, 1, 1), craft.requiredItems!!.map { it!!.count })
        assertEquals(listOf(false, false, true), craft.requiredItems!!.map { it!!.isTool() })
    }

    @Test
    fun `craft that uses part of an item counts it as one`() = runBlocking {
        val craft = api.crafts(api.pricing()).first { it.id == "5d5589c1f934db045e6c5492" }

        assertEquals(1, craft.requiredItems!!.single()!!.count)
    }

    @Test
    fun `craft without ingredients is kept`() = runBlocking {
        val bitcoin = api.crafts(api.pricing()).first { it.id == "5d5c205bd582a50d042a3c0e" }

        assertEquals("Bitcoin Farm level 1", bitcoin.source)
        assertEquals("Physical Bitcoin", bitcoin.rewardItem()?.item?.name)
        assertEquals(0, bitcoin.totalCost())
    }

    @Test
    fun `barter names its trader and level`() = runBlocking {
        val barters = api.barters(api.pricing())

        assertEquals(listOf("Prapor LL2", "Ref LL4"), barters.map { it.source })
        assertEquals("Prapor", barters.first().getTraderName())
        assertEquals(2, barters.first().getTraderLevel())
        assertNotNull(barters.first().getRewardItem())
    }

    @Test
    fun `kill objective`() {
        val debut = quest("5936d90786f7742b1420ba5b")

        assertEquals("Debut", debut.title)
        assertEquals("Prapor", debut.giver?.name)
        assertEquals(false, debut.requirement?.kappa)
        val kill = debut.objective!!.single()
        assertEquals("kill", kill.type)
        assertEquals(listOf("Scavs"), kill.target)
        assertEquals(5, kill.number)
        assertEquals("-1", kill.location)
        assertEquals("Eliminate Scavs on Woods, Ground Zero, Interchange, or Customs (5)", kill.description)
    }

    @Test
    fun `handing in an item is listed once`() {
        val objectives = quest("59675d6c86f7740a842fc482").objective!!

        assertEquals(1, objectives.count { it.target == listOf("55d482194bdc2d1d4e8b456b") })
        assertEquals("find", objectives.first { it.target == listOf("55d482194bdc2d1d4e8b456b") }.type)
    }

    @Test
    fun `objective that accepts many items shows its text instead of one of them`() {
        val handOver = quest("657315ddab5a49b71f098853").objective!!.last()

        assertEquals("warning", handOver.type)
        assertEquals("Hand over any found in raid medicine items (3)", handOver.description)
        assertNull(handOver.targetItem)
    }

    @Test
    fun `quest requires the quests before it`() {
        assertEquals(
            listOf("5ac3467986f7741d6224abc2", "5ac2428686f77412450b42bf"),
            quest("5ac3479086f7742880308199").requiredQuestsList()
        )
    }

    @Test
    fun `quest that opens when another starts needs what that other quest needs`() {
        // Out of Curiosity opens once Chemical - Part 4 is started, which itself needs a quest not in this sample.
        assertEquals(emptyList<String>(), quest("597a160786f77477531d39d2").requiredQuestsList())
        assertFalse("597a0f5686f774273b74f676" in quest("597a160786f77477531d39d2").requiredQuestsList()!!)
    }

    @Test
    fun `trader level objective uses the app's trader number`() {
        val objective = quest("5ac3479086f7742880308199").objective!!.single()

        assertEquals("reputation", objective.type)
        assertEquals(listOf("0"), objective.target)
        assertEquals("Reach Loyalty Level 3 with Prapor", objective.description)
    }

    @Test
    fun `quest for one faction says so`() {
        assertEquals("The Huntsman Path - Administrator (BEAR)", quest("639136df4b15ca31f76bc31f").title)
    }

    @Test
    fun `map lists its bosses`() = runBlocking {
        val maps = api.maps()

        assertEquals(listOf("Customs" to 1, "Ground Zero" to 9), maps.map { it.name to it.number })
        val reshala = maps.first().bosses.first()
        assertEquals("Reshala", reshala.name)
        assertEquals(0.6, reshala.spawnChance, 0.0)
        assertEquals(listOf("Dorms", "New Gas Station", "Stronghold"), reshala.spawnLocations.map { it.name })
        assertEquals("Reshala Guard", reshala.escorts.single().name)
    }

    @Test
    fun `maps are downloaded once`() = runBlocking {
        api.maps()
        api.maps()

        assertEquals(1, requested.count { it == "regular/maps" })
    }

    @Test
    fun `restock time is found by trader name`() = runBlocking {
        assertEquals("2026-12-29T02:54:26.000Z", api.traderResets().getTrader("prapor")?.resetTimestamp)
    }

    @Test
    fun `server status`() = runBlocking {
        val status = api.serverStatus()

        assertFalse(status.isDegraded())
        assertEquals("Website", status.currentStatuses!!.first().name)
        assertEquals(emptyList<Any>(), status.messages)
        assertEquals("status", requested.single())
    }

    @Test
    fun `answer without data is an error`() {
        val empty = TarkovDevApi { "{}".reader() }

        assertThrows(IOException::class.java) { runBlocking { empty.serverStatus() } }
    }
}
