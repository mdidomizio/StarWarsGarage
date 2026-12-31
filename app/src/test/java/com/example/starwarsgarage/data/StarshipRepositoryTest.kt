package com.example.starwarsgarage.data

import android.app.Application
import androidx.paging.PagingSource
import androidx.room.Room
import com.example.starwarsgarage.data.local.StarWarsDatabase
import com.example.starwarsgarage.data.local.entity.StarshipItemEntity
import com.example.starwarsgarage.data.remote.api.StarshipApi
import com.example.starwarsgarage.data.remote.api.StarshipVehicleDetailsApi
import com.example.starwarsgarage.data.repository.StarshipRepositoryImpl
import com.example.starwarsgarage.di.AppModule
import com.example.starwarsgarage.domain.model.GarageError
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class StarshipRepositoryTest {

    private val server = MockWebServer()
    private lateinit var database: StarWarsDatabase
    private lateinit var repository: StarshipRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), StarWarsDatabase::class.java
        ).build()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(MoshiConverterFactory.create(AppModule.provideMoshi()))
            .build()
        repository = StarshipRepositoryImpl(
            retrofit.create(StarshipApi::class.java),
            retrofit.create(StarshipVehicleDetailsApi::class.java),
            database
        )
    }

    @After
    fun tearDown() {
        database.close()
        server.shutdown()
    }

    @Test
    fun `sync follows next until the last page`() = runBlocking {
        enqueuePage("Executor", next = true)
        enqueuePage("Slave I", next = false)

        assertTrue(repository.syncCatalog().isSuccess)

        assertEquals(listOf("Executor", "Slave I"), names())
        assertEquals("/api/v1/vehicles?page=1&limit=500", server.takeRequest().path)
        assertEquals("/api/v1/vehicles?page=2&limit=500", server.takeRequest().path)
    }

    @Test
    fun `sync replaces starships that left the source`() = runBlocking {
        save("Old ship")
        enqueuePage("Executor", next = false)

        repository.syncCatalog()

        assertEquals(listOf("Executor"), names())
    }

    @Test
    fun `sync that never ends stops and keeps saved starships`() = runBlocking {
        save("Saved ship")
        repeat(20) { enqueuePage("Executor", next = true) }

        assertTrue(repository.syncCatalog().isFailure)

        assertEquals(20, server.requestCount)
        assertEquals(listOf("Saved ship"), names())
    }

    @Test
    fun `empty result keeps saved starships`() = runBlocking {
        save("Saved ship")
        enqueue("""{"info":{"total":0,"page":1,"limit":500,"next":null,"prev":null},"data":[]}""")

        assertTrue(repository.syncCatalog().isFailure)
        assertEquals(listOf("Saved ship"), names())
    }

    @Test
    fun `failure halfway keeps saved starships`() = runBlocking {
        save("Saved ship")
        enqueuePage("Executor", next = true)
        server.enqueue(MockResponse().setResponseCode(500))

        assertTrue(repository.syncCatalog().isFailure)
        assertEquals(listOf("Saved ship"), names())
    }

    @Test
    fun `parallel syncs do not mix`() = runBlocking {
        enqueuePage("Executor", next = true)
        enqueuePage("Slave I", next = false)
        enqueuePage("Executor", next = true)
        enqueuePage("Slave I", next = false)

        val results = List(2) { async { repository.syncCatalog() } }.awaitAll()

        assertTrue(results.all { it.isSuccess })
        val pages = List(4) { server.takeRequest().requestUrl?.queryParameter("page") }
        assertEquals(listOf("1", "2", "1", "2"), pages)
    }

    @Test
    fun `search ignores case and treats wildcards as text`() = runBlocking {
        save("X-wing", "tie fighter", "100% Ship", "a_b")

        assertEquals(listOf("100% Ship", "a_b", "tie fighter", "X-wing"), names(""))
        assertEquals(listOf("X-wing"), names("x-WING"))
        assertEquals(listOf("100% Ship"), names("%"))
        assertEquals(listOf("a_b"), names("_"))
        assertEquals(emptyList<String>(), names("Death Star"))
    }

    @Test
    fun `search ignores spaces around the text and the kind of apostrophe`() = runBlocking {
        save("Cobb Vanth’s speeder", "Darth Vader's TIE Fighter")

        assertEquals(listOf("Cobb Vanth’s speeder"), names(" vanth "))
        assertEquals(listOf("Cobb Vanth’s speeder"), names("Vanth's"))
        assertEquals(listOf("Darth Vader's TIE Fighter"), names("Vader’s"))
        assertEquals(2, names(" ").size)
    }

    @Test
    fun `null body for an unknown id is a failure`() = runBlocking {
        enqueue("null")

        assertTrue(runCatching { repository.getStarshipDetailsById("x").first() }.exceptionOrNull() is GarageError.NotFound)
    }

    @Test
    fun `technical data comes from the starships collection`() = runBlocking {
        save("Executor")
        enqueue("""{"model":"Executor-class star dreadnought","starship_class":"Star dreadnought"}""")

        val starship = repository.getStarshipDetailsById("Executor").last()

        assertEquals("/starships/15", server.takeRequest().path)
        assertEquals("Executor-class star dreadnought", starship.model)
        assertEquals("Star dreadnought", starship.starshipClass)
    }

    @Test
    fun `technical data comes from the vehicles collection for TIE ships`() = runBlocking {
        save("TIE Fighter", "TIE Interceptor")
        enqueue("""{"model":"Twin Ion Engine/Ln Starfighter","vehicle_class":"starfighter"}""")
        enqueue("""{"model":"Twin Ion Engine Interceptor","vehicle_class":"starfighter"}""")

        val fighter = repository.getStarshipDetailsById("TIE Fighter").last()
        val interceptor = repository.getStarshipDetailsById("TIE Interceptor").last()

        assertEquals("/vehicles/8", server.takeRequest().path)
        assertEquals("/vehicles/26", server.takeRequest().path)
        assertEquals("Twin Ion Engine/Ln Starfighter", fighter.model)
        assertEquals("starfighter", fighter.starshipClass)
        assertEquals("Twin Ion Engine Interceptor", interceptor.model)
    }

    @Test
    fun `saved starship is shown when the technical source is down`() = runBlocking {
        save("Executor")
        server.enqueue(MockResponse().setResponseCode(500))

        val starship = repository.getStarshipDetailsById("Executor").last()

        assertEquals("Executor", starship.name)
        assertFalse(starship.isPdpLoaded)
    }

    @Test
    fun `saved starship is shown before the technical source is asked`() = runBlocking {
        save("Executor")

        val starship = repository.getStarshipDetailsById("Executor").first()

        assertEquals("Executor", starship.name)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `starship that is not saved is loaded from the catalog source`() = runBlocking {
        enqueue("""{"_id":"1","name":"AT-DT walker","description":"d","image":"i"}""")

        assertEquals("AT-DT walker", repository.getStarshipDetailsById("1").last().name)
        assertEquals("/api/v1/vehicles/1", server.takeRequest().path)
    }

    @Test
    fun `connection problems are reported as such`() = runBlocking {
        server.shutdown()

        assertTrue(runCatching { repository.getStarshipDetailsById("x").first() }.exceptionOrNull() is GarageError.NoConnection)
        assertTrue(repository.getRandomStarship().exceptionOrNull() is GarageError.NoConnection)
    }

    @Test
    fun `random starship comes from the saved catalog`() = runBlocking {
        save("Executor")

        assertEquals("Executor", repository.getRandomStarship().getOrThrow().name)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `random starship loads the catalog first when nothing is saved`() = runBlocking {
        enqueuePage("Executor", next = false)

        assertEquals("Executor", repository.getRandomStarship().getOrThrow().name)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `saved starships are found by id without a request`() = runBlocking {
        save("Executor", "Slave I", "Tantive IV")

        val found = repository.getStarshipsByIds(setOf("Executor", "Slave I")).first()

        assertEquals(setOf("Executor", "Slave I"), found.map { it.name }.toSet())
        assertTrue(found.all { it.hasExtendedDetails })
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `starship without a technical record has no extended details`() = runBlocking {
        save("AT-DT walker")

        assertFalse(repository.getStarshipsByIds(setOf("AT-DT walker")).first().single().hasExtendedDetails)
    }

    @Test
    fun `missing starships are loaded with one sync`() = runBlocking {
        enqueuePage("Executor", next = false)

        val found = repository.getStarshipsByIds(setOf("Executor")).first()

        assertEquals(listOf("Executor"), found.map { it.name })
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `nothing saved and a failed sync is an error, not an empty list`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))

        val result = runCatching { repository.getStarshipsByIds(setOf("Executor")).first() }

        assertTrue(result.isFailure)
    }

    @Test
    fun `failed sync still shows the starships that are saved`() = runBlocking {
        save("Executor")
        server.enqueue(MockResponse().setResponseCode(500))

        val found = repository.getStarshipsByIds(setOf("Executor", "Left the source")).first()

        assertEquals(listOf("Executor"), found.map { it.name })
    }

    private fun enqueue(body: String) = server.enqueue(MockResponse().setBody(body))

    // Same shape as the live response recorded on 2026-12-29.
    private fun enqueuePage(name: String, next: Boolean) {
        val nextUrl = if (next) "\"/api/v1/vehicles?page=2&limit=500\"" else "null"
        enqueue(
            """{"info":{"total":2,"page":1,"limit":500,"next":$nextUrl,"prev":null},
               "data":[{"_id":"$name","name":"$name","description":"d","image":"i","__v":0}]}"""
        )
    }

    private suspend fun save(vararg names: String) =
        database.starshipDao().insertAll(names.map { StarshipItemEntity(it, it, "d", "i") })

    private suspend fun names(query: String = ""): List<String> {
        val page = database.starshipDao().pagingSource(query)
            .load(PagingSource.LoadParams.Refresh(null, 50, false)) as PagingSource.LoadResult.Page
        return page.data.map { it.name }
    }
}
