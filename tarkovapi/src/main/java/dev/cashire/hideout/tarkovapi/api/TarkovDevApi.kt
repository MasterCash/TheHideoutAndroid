package dev.cashire.hideout.tarkovapi.api

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dev.cashire.hideout.tarkovapi.models.ServerStatus
import dev.cashire.hideout.tarkovapi.models.TarkovMap
import dev.cashire.hideout.tarkovapi.models.TraderReset
import dev.cashire.hideout.tarkovapi.room.models.Barter
import dev.cashire.hideout.tarkovapi.room.models.Craft
import dev.cashire.hideout.tarkovapi.room.models.Pricing
import dev.cashire.hideout.tarkovapi.room.models.Quest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.Reader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads game data from the tarkov.dev JSON API, which replaced the GraphQL API that has been shut down.
 *
 * Every call throws when the data cannot be loaded, usually an [IOException].
 */
@Singleton
class TarkovDevApi internal constructor(private val open: (path: String) -> Reader) {

    @Inject
    constructor(client: OkHttpClient) : this({ path ->
        val response = client.newCall(Request.Builder().url("$BASE_URL/$path").build()).execute()
        if (!response.isSuccessful) {
            response.close()
            throw IOException("tarkov.dev answered ${response.code} for $path")
        }
        response.body!!.charStream()
    })

    private val gson = Gson()
    private val mapsLock = Mutex()
    private var maps: List<TarkovMap>? = null
    private var mapsLoadedAt = 0L

    /** Prices for every item, by item id. */
    suspend fun pricing(): Map<String, Pricing> = coroutineScope {
        val items = async { get<ItemsDto>("items") }
        val text = async { translations("items") }
        val traders = async { traders() }
        TarkovDevMapper.pricing(items.await(), text.await(), traders.await())
    }

    suspend fun crafts(items: Map<String, Pricing>): List<Craft> = coroutineScope {
        val crafts = async { get<List<CraftDto>>("crafts") }
        val stations = async { get<Map<String, StationDto>>("hideout") }
        val text = async { translations("hideout") }
        TarkovDevMapper.crafts(crafts.await(), stations.await(), text.await(), items)
    }

    suspend fun barters(items: Map<String, Pricing>): List<Barter> = coroutineScope {
        val barters = async { get<List<BarterDto>>("barters") }
        val traders = async { traders() }
        val text = async { translations("traders") }
        TarkovDevMapper.barters(barters.await(), traders.await(), text.await(), items)
    }

    suspend fun quests(items: Map<String, Pricing>): List<Quest> = coroutineScope {
        val tasks = async { get<TasksDto>("tasks") }
        val text = async { translations("tasks") }
        val traders = async { traders() }
        val traderText = async { translations("traders") }
        TarkovDevMapper.quests(tasks.await(), text.await(), traders.await(), traderText.await(), items)
    }

    suspend fun traderResets(): TraderReset = coroutineScope {
        val traders = async { traders() }
        val text = async { translations("traders") }
        TarkovDevMapper.traderResets(traders.await(), text.await())
    }

    /** Maps and their bosses. This is a large download that rarely changes, so it is kept for a while. */
    suspend fun maps(): List<TarkovMap> = mapsLock.withLock {
        val age = System.nanoTime() - mapsLoadedAt
        maps?.takeIf { age < MAPS_MAX_AGE } ?: coroutineScope {
            val loaded = async { get<MapsDto>("maps") }
            val text = async { translations("maps") }
            TarkovDevMapper.maps(loaded.await(), text.await())
        }.also {
            maps = it
            mapsLoadedAt = System.nanoTime()
        }
    }

    /** The status of the game's own servers. */
    suspend fun serverStatus(): ServerStatus = read("status")

    private suspend fun traders(): Map<String, TraderDto> = get("traders")

    private suspend fun translations(name: String): Map<String, String> = get("${name}_en")

    private suspend inline fun <reified T> get(name: String): T = read("regular/$name")

    private suspend inline fun <reified T> read(path: String): T {
        val type = TypeToken.getParameterized(ApiResponse::class.java, object : TypeToken<T>() {}.type).type
        return withContext(Dispatchers.IO) {
            val response: ApiResponse<T>? = open(path).use { gson.fromJson(it, type) }
            response?.data ?: throw IOException("tarkov.dev sent no data for $path")
        }
    }

    private companion object {
        const val BASE_URL = "https://json.tarkov.dev"
        val MAPS_MAX_AGE = TimeUnit.HOURS.toNanos(1)
    }
}
