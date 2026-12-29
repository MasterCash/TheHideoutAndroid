package dev.cashire.hideout.tarkovapi.api

import com.google.gson.Gson
import dev.cashire.hideout.tarkovapi.room.models.Pricing
import dev.cashire.hideout.tarkovapi.room.models.Quest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Runs the data code on complete downloads, to find data it cannot handle.
 *
 * Skipped unless TARKOV_DEV_DATA is a folder with the responses of https://json.tarkov.dev/regular/<name> saved as
 * <name>.json (barters, crafts, hideout, hideout_en, items, items_en, maps, maps_en, tasks, tasks_en, traders and
 * traders_en), and https://json.tarkov.dev/status saved as status.json.
 */
class TarkovDevFullDataTest {

    @Test
    fun `complete downloads can be used by the app`() = runBlocking {
        val folder = File(System.getProperty("tarkovDevData").orEmpty())
        assumeTrue("TARKOV_DEV_DATA is not set", folder.path.isNotEmpty() && folder.isDirectory)
        val api = TarkovDevApi { File(folder, "${it.removePrefix("regular/")}.json").reader() }

        val items = api.pricing()
        val crafts = api.crafts(items)
        val barters = api.barters(items)
        val quests = api.quests(items)
        val maps = api.maps()

        println("items=${items.size} crafts=${crafts.size} barters=${barters.size} quests=${quests.size} maps=${maps.size}")
        println("objectives=" + quests.flatMap { it.objective!! }.groupingBy { it.type }.eachCount())
        println("unknown maps=" + maps.filter { it.number == null }.map { it.name })
        println("giver names=" + quests.groupingBy { it.giver?.name }.eachCount())

        assertTrue(items.size > 5000 && crafts.size > 240 && barters.size > 500 && quests.size > 400 && maps.size > 10)
        assertTrue(items.values.none { it.name.isNullOrBlank() || it.name!!.endsWith(" Name") })
        assertTrue(items.values.flatMap { it.buyFor!! + it.sellFor!! }.all { it.price != null && it.source != null })

        crafts.forEach { requireNotNull(it.getSourceLevel()); it.rewardItem()!!.item!!.name!! }
        barters.forEach { requireNotNull(it.getTraderLevel()); it.getRewardItem()!!.name!! }

        val questIds = quests.map { it.id }.toSet()
        assertEquals(quests.size, questIds.size)
        val types = setOf(
            "kill", "collect", "pickup", "place", "mark", "locate", "find", "warning", "survive", "key", "reputation",
            "build", "skill"
        )
        quests.forEach { quest ->
            assertTrue(quest.id, quest.requiredQuestsList()!!.all { it in questIds })
            assertEquals(quest.id, quest.objective!!.size, quest.objective!!.map { it.id }.toSet().size)
            quest.objective!!.forEach { objective ->
                val where = "${quest.title}: $objective"
                assertTrue(where, objective.type in types)
                assertTrue(where, !objective.target.isNullOrEmpty() && objective.target!!.first().isNotBlank())
                assertTrue(where, objective.number!! >= 1)
                objective.location!!.toInt()
                if (objective.type != "key") assertTrue(where, !objective.description.isNullOrBlank())
                if (objective.type == "reputation") objective.target!!.first().toInt()
            }
        }

        // The database stores these as JSON, so they have to survive a round trip.
        val gson = Gson()
        items.values.take(500).forEach { assertEquals(it, gson.fromJson(gson.toJson(it), Pricing::class.java)) }
        quests.forEach { assertEquals(it, gson.fromJson(gson.toJson(it), Quest::class.java)) }

        // Android cannot read back a database row of about 2 MB or more.
        val largestRow = (items.values + quests + crafts + barters).maxOf { gson.toJson(it).length }
        println("largest row=$largestRow")
        assertTrue(largestRow < 1_000_000)

        assertTrue(api.traderResets().traderResetTimes.size >= 8)
        api.serverStatus().currentStatuses!!.forEach { it.getStatusDescription() }
    }
}
