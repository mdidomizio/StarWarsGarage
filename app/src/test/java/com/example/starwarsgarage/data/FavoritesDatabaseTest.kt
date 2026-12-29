package com.example.starwarsgarage.data

import android.app.Application
import com.example.starwarsgarage.data.local.StarWarsDatabase
import com.example.starwarsgarage.data.repository.FavoritesRepositoryImpl
import com.example.starwarsgarage.di.DatabaseModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Opens the database exactly as the app does, including its migrations. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FavoritesDatabaseTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val database: StarWarsDatabase by lazy { DatabaseModule.provideDatabase(context) }

    // Versions 1 to 3 were released without exported schemas, so their tables are written out here.
    private val favorites = "CREATE TABLE favorite_starships (id TEXT NOT NULL, PRIMARY KEY(id))"
    private val items = "CREATE TABLE starship_items (id TEXT NOT NULL, name TEXT NOT NULL, " +
        "page INTEGER NOT NULL, description TEXT NOT NULL, image TEXT NOT NULL, PRIMARY KEY(id))"
    private val remoteKeys = "CREATE TABLE remote_keys (starshipItemId TEXT NOT NULL, " +
        "prevKey INTEGER, nextKey INTEGER, PRIMARY KEY(starshipItemId))"

    @After
    fun tearDown() = database.close()

    @Test
    fun `favorites survive the update from version 1`() = assertFavoritesSurvive(1, favorites)

    @Test
    fun `favorites survive the update from version 2`() = assertFavoritesSurvive(2, favorites, items)

    @Test
    fun `favorites survive the update from version 3`() =
        assertFavoritesSurvive(3, favorites, items, remoteKeys)

    @Test
    fun `parallel toggles do not get lost`() = runBlocking {
        val repository = FavoritesRepositoryImpl(database.favoriteStarshipDao())

        List(20) { launch(Dispatchers.IO) { repository.toggleFavorite("1") } }.joinAll()
        assertEquals(emptySet<String>(), repository.getFavoritesStarshipIds().first())

        repository.toggleFavorite("1")
        assertEquals(setOf("1"), repository.getFavoritesStarshipIds().first())
    }

    private fun assertFavoritesSurvive(version: Int, vararg tables: String) = runBlocking {
        context.openOrCreateDatabase("starwars_database", 0, null).use { old ->
            tables.forEach(old::execSQL)
            old.execSQL("INSERT INTO favorite_starships VALUES ('1'), ('2')")
            old.version = version
        }

        assertEquals(setOf("1", "2"), database.favoriteStarshipDao().getFavoriteIds().first().toSet())
        assertEquals(4, database.openHelper.readableDatabase.version)
    }
}
