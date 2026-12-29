package dev.cashire.hideout.tarkovapi.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import dev.cashire.hideout.tarkovapi.room.models.Barter
import kotlinx.coroutines.flow.Flow

@Dao
interface BarterDao {

    @Query("SELECT * FROM barters")
    fun getAllBarters(): Flow<List<Barter>>

    @Query("SELECT * FROM barters WHERE requiredItems LIKE :id OR rewardItems LIKE :id")
    fun getBartersWithItemID(id: String): Flow<List<Barter>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(crafts: List<Barter>?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(barter: Barter)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(barters: List<Barter>)

    @Query("DELETE FROM barters")
    suspend fun nukeTable()

    /** Swaps the whole table at once, so barters that left the game do not stay behind. */
    @Transaction
    suspend fun replaceAll(barters: List<Barter>) {
        nukeTable()
        insertAll(barters)
    }
}
