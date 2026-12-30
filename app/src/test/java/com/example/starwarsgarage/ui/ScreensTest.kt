package com.example.starwarsgarage.ui

import android.app.Application
import android.content.ComponentName
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.rememberNavController
import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipOfTheDayRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.about.AboutScreen
import com.example.starwarsgarage.ui.catalog.StarshipsCatalogScreen
import com.example.starwarsgarage.ui.favourites.StarshipsFavoritesScreen
import com.example.starwarsgarage.ui.home.HomeScreen
import com.example.starwarsgarage.ui.pdp.StarshipPdpScreen
import com.example.starwarsgarage.ui.theme.StarWarsGarageTheme
import com.example.starwarsgarage.ui.viewmodel.FavoritesViewModel
import com.example.starwarsgarage.ui.viewmodel.HomeViewModel
import com.example.starwarsgarage.ui.viewmodel.SharedViewModel
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpViewModel
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import java.io.IOException
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ScreensTest {

    private val falcon = starship("1", "Millennium Falcon", model = "YT-1300 light freighter")
    private val walker = starship("2", "AT-DT walker")
    private val starships = FakeStarshipRepository(falcon, walker)
    private val favorites = FakeFavoritesRepository("1")
    private val shared = SharedViewModel()
    private val daily = FakeStarshipOfTheDayRepository(Result.success(falcon))

    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle = registry
    }

    // The Compose test manifest is debug only; this lets the tests run for release too.
    @get:Rule(order = 0)
    val registerActivity = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager)
                .addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun `home shows the starship of the day`() {
        val viewModel = HomeViewModel(daily)
        show { HomeScreen(rememberNavController(), sharedViewModel = shared, homeViewModel = viewModel) }

        waitForText("Millennium Falcon")
        waitForText("Han Solo")
        assertEquals(1, daily.calls)
    }

    @Test
    fun `home checks the day again when it comes back to the front`() {
        val owner = TestLifecycleOwner()
        val viewModel = HomeViewModel(daily)
        show {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                HomeScreen(rememberNavController(), sharedViewModel = shared, homeViewModel = viewModel)
            }
        }
        waitForText("Millennium Falcon")

        daily.result = Result.success(walker)
        compose.runOnUiThread {
            owner.registry.currentState = Lifecycle.State.CREATED
            owner.registry.currentState = Lifecycle.State.RESUMED
        }

        waitForText("AT-DT walker")
        assertEquals(2, daily.calls)
    }

    @Test
    fun `home explains an error and can retry`() {
        daily.result = Result.failure(GarageError.NoConnection())
        val viewModel = HomeViewModel(daily)
        show { HomeScreen(rememberNavController(), sharedViewModel = shared, homeViewModel = viewModel) }
        waitForText("Could not connect", substring = true)
        waitForText("Dismiss")

        daily.result = Result.success(falcon)
        compose.onNodeWithText("Retry").performClick()

        waitForText("Millennium Falcon")
    }

    @Test
    fun `catalog can be searched`() {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        show { StarshipsCatalogScreen(rememberNavController(), viewModel = viewModel, sharedViewModel = shared) }
        waitForText("AT-DT walker")

        compose.onNode(hasSetTextAction()).performTextInput("falcon")

        waitForText("AT-DT walker", count = 0)
        waitForText("Millennium Falcon")
    }

    @Test
    fun `details show technical data`() {
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "1")), starships, favorites)
        show { StarshipPdpScreen(viewModel, rememberNavController(), sharedViewModel = shared) }

        waitForText("YT-1300 light freighter")
        assertEquals("Millennium Falcon", shared.topAppBarState.value.title)
    }

    @Test
    fun `description stays open when technical data arrives`() {
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "2")), starships, favorites)
        show { StarshipPdpScreen(viewModel, rememberNavController(), sharedViewModel = shared) }
        waitForText("About AT-DT walker")

        starships.withTechnicalData.complete(starship("2", "AT-DT walker", model = "All Terrain Defense Turret"))

        waitForText("All Terrain Defense Turret")
        compose.onNodeWithText("About AT-DT walker").assertIsDisplayed()
    }

    @Test
    fun `unknown starship shows a readable error and a way back`() {
        starships.failure = GarageError.NotFound()
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "9")), starships, favorites)
        show { StarshipPdpScreen(viewModel, rememberNavController(), sharedViewModel = shared) }

        waitForText("This starship could not be found.")
        assertNotNull(shared.topAppBarState.value.navigationIcon)
    }

    @Test
    fun `removing the last favorite empties the garage`() {
        val viewModel = FavoritesViewModel(favorites, starships)
        show { StarshipsFavoritesScreen(rememberNavController(), viewModel, shared) }
        waitForText("Millennium Falcon")

        compose.onAllNodesWithContentDescription("Favourite").onFirst().performClick()

        waitForText("Your garage is empty now.", substring = true)
    }

    @Test
    fun `garage that cannot load shows a readable error`() {
        starships.failure = IOException("Unable to resolve host")
        val viewModel = FavoritesViewModel(favorites, starships)
        show { StarshipsFavoritesScreen(rememberNavController(), viewModel, shared) }

        waitForText("Error fetching starships")
    }

    @Test
    fun `about shows the links`() {
        show { AboutScreen(shared) }

        waitForText("LinkedIn")
        waitForText("Api 2: Swapi")
    }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent { StarWarsGarageTheme(content = content) }

    // Moves the main looper's clock too, because the search delay runs on it.
    private fun waitForText(text: String, count: Int = 1, substring: Boolean = false) =
        compose.waitUntil(5_000) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size == count
        }
}
