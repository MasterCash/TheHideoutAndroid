package dev.cashire.hideout.tarkovapi.room

import android.content.Context
import android.content.Context.MODE_PRIVATE
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.apollographql.apollo3.ApolloClient
import dev.cashire.hideout.tarkovapi.R
import dev.cashire.hideout.tarkovapi.di.ApplicationScope
import dev.cashire.hideout.tarkovapi.room.dao.AmmoDao
import dev.cashire.hideout.tarkovapi.room.dao.BarterDao
import dev.cashire.hideout.tarkovapi.room.dao.CraftDao
import dev.cashire.hideout.tarkovapi.room.dao.ItemDao
import dev.cashire.hideout.tarkovapi.room.dao.ModDao
import dev.cashire.hideout.tarkovapi.room.dao.PriceDao
import dev.cashire.hideout.tarkovapi.room.dao.QuestDao
import dev.cashire.hideout.tarkovapi.room.dao.TraderDao
import dev.cashire.hideout.tarkovapi.room.dao.WeaponDao
import dev.cashire.hideout.tarkovapi.room.enums.ItemTypes
import dev.cashire.hideout.tarkovapi.room.models.Ammo
import dev.cashire.hideout.tarkovapi.room.models.Barter
import dev.cashire.hideout.tarkovapi.room.models.Craft
import dev.cashire.hideout.tarkovapi.room.models.Item
import dev.cashire.hideout.tarkovapi.room.models.Mod
import dev.cashire.hideout.tarkovapi.room.models.Price
import dev.cashire.hideout.tarkovapi.room.models.Quest
import dev.cashire.hideout.tarkovapi.room.models.Trader
import dev.cashire.hideout.tarkovapi.room.models.Weapon
import dev.cashire.hideout.tarkovapi.room.models.toAmmoItem
import dev.cashire.hideout.tarkovapi.room.models.toItem
import dev.cashire.hideout.tarkovapi.room.models.toMod
import dev.cashire.hideout.tarkovapi.room.models.toWeapon
import dev.cashire.hideout.tarkovapi.utils.getItemType
import dev.cashire.hideout.tarkovapi.utils.itemType
import dev.cashire.hideout.tarkovapi.utils.iterator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Provider
import kotlin.system.measureTimeMillis

@Database(entities = [Ammo::class, Item::class, Weapon::class, Quest::class, Trader::class, Craft::class, Barter::class, Mod::class, Price::class], version = 66)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun AmmoDao(): AmmoDao
    abstract fun ItemDao(): ItemDao
    abstract fun WeaponDao(): WeaponDao
    abstract fun QuestDao(): QuestDao
    abstract fun TraderDao(): TraderDao
    abstract fun BarterDao(): BarterDao
    abstract fun CraftDao(): CraftDao
    abstract fun ModDao(): ModDao
    abstract fun PriceDao(): PriceDao

    class Callback @Inject constructor(
        @ApplicationContext private val context: Context,
        @ApplicationScope private val scope: CoroutineScope,
        private val database: Provider<AppDatabase>,
        private val apolloClient: ApolloClient
    ) : RoomDatabase.Callback() {
        private val preferences = context.getSharedPreferences("tarkov", MODE_PRIVATE)

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            loadItemsFile()
        }

        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            super.onDestructiveMigration(db)
            preferences.edit().putLong("lastPriceUpdate", 0).apply()
            loadItemsFile()
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            scope.launch(Dispatchers.IO) {
                //loadItemsFile()
            }
        }

        private fun loadItemsFile() {
            scope.launch(Dispatchers.IO) {
                populateDatabase(JSONArray(context.resources.openRawResource(R.raw.items_081023).bufferedReader().use { it.readText() }))
            }
        }

        private suspend fun populateDatabase(jsonArray: JSONArray) {
            val ammoDao = database.get().AmmoDao()
            val itemDao = database.get().ItemDao()
            val weaponDao = database.get().WeaponDao()
            val modDao = database.get().ModDao()

            val ms = measureTimeMillis {
                val items: MutableList<Item> = mutableListOf()
                val ammo: MutableList<Ammo> = mutableListOf()
                val mods: MutableList<Mod> = mutableListOf()
                val weapons: MutableList<Weapon> = mutableListOf()
                for (item in jsonArray.iterator<JSONObject>()) {
                    when (item.getItemType()) {
                        ItemTypes.AMMO -> {
                            if (item.itemType() == ItemTypes.NULL) continue
                            ammo.add(item.toAmmoItem())
                        }
                        ItemTypes.GRENADE,
                        ItemTypes.MELEE,
                        ItemTypes.WEAPON -> {
                            val weapon = item.getJSONObject("_props").toWeapon(item.getString("_id"))
                            weapons.add(weapon)
                        }
                        ItemTypes.MOD -> {
                            mods.add(item.toMod())
                        }
                        else -> {

                        }
                    }

                    items.add(item.toItem())
                }

                itemDao.insertAll(items)
                ammoDao.insertAll(ammo)
                weaponDao.insertAll(weapons)
                modDao.insertAll(mods)
            }
        }
    }
}