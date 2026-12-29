package dev.cashire.hideout.tarkovapi.room

import android.util.Log
import androidx.work.ListenableWorker
import dev.cashire.hideout.tarkovapi.api.TarkovDevApi
import dev.cashire.hideout.tarkovapi.repository.TarkovRepo
import dev.cashire.hideout.tarkovapi.room.models.Price
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Downloads prices, quests, crafts and barters and saves them in the local database. */
class Updaters(
    private val tarkovRepo: TarkovRepo,
    private val api: TarkovDevApi
) {
    /** One result per kind of data. Data that could not be loaded keeps what was saved before. */
    suspend fun updateAll(): List<ListenableWorker.Result> = coroutineScope {
        // Quests, crafts and barters all show item prices, so nothing can be updated without them.
        val items = load("prices") { api.pricing().also { check(it.isNotEmpty()) } }
            ?: return@coroutineScope listOf(ListenableWorker.Result.failure())

        awaitAll(
            async {
                update("prices") {
                    tarkovRepo.getPriceDao().insertAll(items.values.map { Price(it.id, it, it.updated ?: "") })
                }
            },
            async { update("quests") { tarkovRepo.getQuestDao().replaceAll(api.quests(items).notEmpty()) } },
            async { update("crafts") { tarkovRepo.getCraftDao().replaceAll(api.crafts(items).notEmpty()) } },
            async { update("barters") { tarkovRepo.getBarterDao().replaceAll(api.barters(items).notEmpty()) } }
        )
    }

    /** An empty answer is a fault in the service, and must not wipe the saved data. */
    private fun <T> List<T>.notEmpty(): List<T> = also { check(it.isNotEmpty()) { "tarkov.dev sent an empty list" } }

    private suspend fun update(name: String, block: suspend () -> Unit): ListenableWorker.Result =
        if (load(name) { block() } != null) ListenableWorker.Result.success() else ListenableWorker.Result.failure()

    private suspend fun <T : Any> load(name: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Updater", "Could not update $name", e)
        null
    }
}
