package com.example.starwarsgarage.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.starwarsgarage.data.local.entity.StarshipItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StarshipDao {
    // instr instead of LIKE, so that % and _ are plain characters. An empty query matches everything.
    // The catalog uses both ’ and ' in names, and keyboards add spaces, so neither may matter.
    @Query(
        "SELECT * FROM starship_items " +
            "WHERE instr(lower(replace(name, '’', '''')), lower(replace(trim(:query), '’', ''''))) > 0 " +
            "ORDER BY name COLLATE NOCASE"
    )
    fun pagingSource(query: String): PagingSource<Int, StarshipItemEntity>

    @Query("SELECT * FROM starship_items WHERE id IN (:ids)")
    fun getByIds(ids: Set<String>): Flow<List<StarshipItemEntity>>

    @Query("SELECT * FROM starship_items ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandom(): StarshipItemEntity?

    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun insertAll(items: List<StarshipItemEntity>)

    @Query("DELETE FROM starship_items")
    suspend fun clearAll()
}