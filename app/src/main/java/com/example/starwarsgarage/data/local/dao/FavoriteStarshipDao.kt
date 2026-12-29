package com.example.starwarsgarage.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.starwarsgarage.data.local.entity.FavoriteStarshipEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteStarshipDao {
    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun insert(favorite: FavoriteStarshipEntity)

    /** Returns the number of deleted rows. */
    @Query("DELETE FROM favorite_starships WHERE id = :starshipId")
    suspend fun deleteById(starshipId: String): Int

    @Transaction
    suspend fun toggle(starshipId: String) {
        if (deleteById(starshipId) == 0) insert(FavoriteStarshipEntity(starshipId))
    }

    @Query("SELECT id FROM favorite_starships")
    fun getFavoriteIds(): Flow<List<String>>
}