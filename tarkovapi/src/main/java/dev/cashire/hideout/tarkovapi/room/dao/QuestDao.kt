package dev.cashire.hideout.tarkovapi.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import dev.cashire.hideout.tarkovapi.room.models.Quest
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestDao {

    @Query("SELECT * FROM quests")
    fun getAlLQuests(): Flow<List<Quest>>

    @Query("SELECT * FROM quests")
    suspend fun getAlLQuestsOnce():List<Quest>

    @Query("SELECT * FROM quests WHERE objective LIKE :id")
    fun getQuestsWithItemID(id: String): Flow<List<Quest>>

    @Query("SELECT * FROM quests WHERE objective LIKE :id")
    fun getQuestWithObjectiveID(id: String): Flow<Quest>

    @Query("SELECT * FROM quests WHERE id IS :id")
    fun getQuestByID(id: String): Flow<Quest>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(craft: Quest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(crafts: List<Quest>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(crafts: List<Quest>?)

    @Query("SELECT COUNT (id) FROM quests")
    fun numOfQuests(): Flow<Int>

    @Query("DELETE FROM quests")
    suspend fun nukeTable()

    /** Swaps the whole table at once, so quests that left the game do not stay behind. */
    @Transaction
    suspend fun replaceAll(quests: List<Quest>) {
        nukeTable()
        insertAll(quests)
    }
}
