package com.example.starwarsgarage.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.starwarsgarage.BuildConfig
import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipOfTheDayRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.StarshipRepository
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.about.AboutScreen
import com.example.starwarsgarage.ui.catalog.StarshipCard
import com.example.starwarsgarage.ui.catalog.StarshipsCatalogScreen
import com.example.starwarsgarage.ui.favourites.StarshipsFavoritesScreen
import com.example.starwarsgarage.ui.home.HomeScreen
import com.example.starwarsgarage.ui.pdp.StarshipPdpScreen
import com.example.starwarsgarage.ui.theme.StarWarsGarageTheme
import com.example.starwarsgarage.ui.viewmodel.FavoritesViewModel
import com.example.starwarsgarage.ui.viewmodel.HomeViewModel
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpViewModel
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import java.io.File
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ScreensTest {

    private val falcon = starship("1", "Millennium Falcon", model = "YT-1300 light freighter")
    private val walker = starship("2", "AT-DT walker")
    private val starships = FakeStarshipRepository(falcon, walker)
    private val favorites = FakeFavoritesRepository("1")
    private var backs = 0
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

    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun `home shows the starship of the day`() {
        val viewModel = HomeViewModel(daily)
        show { HomeScreen(viewModel, onStarshipClick = {}) }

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
                HomeScreen(viewModel, onStarshipClick = {})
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
        show { HomeScreen(viewModel, onStarshipClick = {}) }
        waitForText("Could not connect", substring = true)
        waitForText("Dismiss")

        daily.result = Result.success(falcon)
        compose.onNodeWithText("Retry").performClick()

        waitForText("Millennium Falcon")
    }

    @Test
    fun `catalog can be searched`() {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        show { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) }
        waitForText("AT-DT walker")

        compose.onNode(hasSetTextAction()).performTextInput("falcon")

        waitForText("AT-DT walker", count = 0)
        waitForText("Millennium Falcon")
    }

    @Test
    fun `details show technical data`() {
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "1")), starships, favorites)
        show { StarshipPdpScreen(viewModel, onBack = { backs++ }) }

        waitForText("YT-1300 light freighter")
        waitForText("Millennium Falcon")
    }

    @Test
    fun `description stays open when technical data arrives`() {
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "2")), starships, favorites)
        show { StarshipPdpScreen(viewModel, onBack = { backs++ }) }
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
        show { StarshipPdpScreen(viewModel, onBack = { backs++ }) }

        waitForText("This starship could not be found.")
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `details can be left while they load`() {
        val loading = object : StarshipRepository by starships {
            override fun getStarshipDetailsById(id: String) = flow<Starship> { awaitCancellation() }
        }
        val viewModel =
            StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "1")), loading, favorites)
        show { StarshipPdpScreen(viewModel, onBack = { backs++ }) }

        compose.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `search text and result stay after a rotation`() {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        val rotation = StateRestorationTester(compose)
        rotation.setContent { StarWarsGarageTheme { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) } }
        compose.onNode(hasSetTextAction()).performTextInput("falcon")
        waitForText("AT-DT walker", count = 0)

        rotation.emulateSavedInstanceStateRestore()

        waitForText("Millennium Falcon")
        compose.onNode(hasSetTextAction()).assertTextContains("falcon")
        waitForText("AT-DT walker", count = 0)
    }

    @Test
    fun `refresh that fails at once hides the indicator again`() {
        starships.sync = CompletableDeferred(Result.failure(GarageError.NoConnection()))
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        show { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) }
        waitForText("AT-DT walker")

        compose.onNodeWithText("AT-DT walker").performTouchInput { swipeDown(startY = 0f, endY = 1500f) }
        compose.waitForIdle()

        waitForText("Could not refresh the catalog", substring = true)
        assertEquals(0f, pullProgress())
    }

    @Test
    fun `refresh shows the indicator until it is done`() {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        show { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) }
        waitForText("AT-DT walker")

        starships.sync = CompletableDeferred()
        compose.mainClock.autoAdvance = false // The indicator turns forever, so the test never becomes idle.
        compose.onNodeWithText("AT-DT walker").performTouchInput { swipeDown(startY = 0f, endY = 1500f) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()

        starships.sync.complete(Result.success(Unit))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(0f, pullProgress())
    }

    @Test
    fun `failed image shows a placeholder instead of the spinner`() {
        show { GarageImage("Executor", imageUrl = "file:///missing.png", Modifier.size(100.dp)) }

        compose.waitUntil(5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodesWithContentDescription("No image of Executor available").fetchSemanticsNodes().size == 1
        }
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `failed image is loaded again when the app comes back to the front`() {
        val owner = TestLifecycleOwner()
        val file = File(folder.root, "executor.png")
        show {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                GarageImage("Executor", file.toURI().toString(), Modifier.size(100.dp))
            }
        }
        waitForImage("No image of Executor available")

        writeImage(file)
        compose.runOnUiThread {
            owner.registry.currentState = Lifecycle.State.CREATED
            owner.registry.currentState = Lifecycle.State.RESUMED
        }

        waitForImage("Image of Executor")
    }

    @Test
    fun `failed image is loaded again after a refresh`() {
        val file = File(folder.root, "executor.png")
        val executor = starship("3", "Executor").copy(image = file.toURI().toString())
        val repository = FakeStarshipRepository(executor)
        val viewModel = StarshipsCatalogViewModel(repository, favorites)
        show { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) }
        waitForImage("No image of Executor available")

        writeImage(file)
        repository.sync = CompletableDeferred()
        compose.mainClock.autoAdvance = false // The indicator turns forever, so the test never becomes idle.
        compose.runOnUiThread { viewModel.refresh() }
        shadowOf(Looper.getMainLooper()).idle()
        compose.mainClock.advanceTimeBy(1_000)
        repository.sync.complete(Result.success(Unit))
        compose.mainClock.autoAdvance = true

        waitForImage("Image of Executor")
    }

    @Test
    fun `favorite button announces its state`() {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        show { StarshipsCatalogScreen(viewModel, onStarshipClick = {}) }
        waitForText("AT-DT walker")

        compose.onAllNodesWithContentDescription("Favourite")[0].assertIsOn()
        compose.onAllNodesWithContentDescription("Favourite")[1].assertIsOff().performClick().assertIsOn()
    }

    @Test
    fun `long name leaves room for the favorite button`() {
        // Repeated, because text is only a few pixels wide in these tests.
        val name = "Resistance Y-wing starfighter ".repeat(20)
        var ship by mutableStateOf(starship("3", name))
        show { LargeText { StarshipCard(ship, isFavorite = true, onToggleFavourite = {}, onClick = {}) } }

        for (extended in listOf(false, true)) {
            ship = ship.copy(hasExtendedDetails = extended)
            val button = compose.onNodeWithContentDescription("Favourite").assertIsDisplayed().assertWidthIsAtLeast(40.dp)
            val text = compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(text.right <= button.fetchSemanticsNode().boundsInRoot.left)
        }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `home can be scrolled in landscape with large text`() {
        show { LargeText { HomeScreen(HomeViewModel(daily), onStarshipClick = {}) } }
        waitForText("Millennium Falcon")

        compose.onNodeWithText("Han Solo").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `retry can be reached in landscape with large text`() {
        show { LargeText { ErrorScreen("Something went wrong. Please try again.", onRetry = { backs++ }) } }

        compose.onNodeWithText("Retry").performScrollTo().performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `only the starship card on home can be tapped`() {
        show { HomeScreen(HomeViewModel(daily), onStarshipClick = {}) }
        waitForText("Millennium Falcon")

        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Decorative").assertCountEquals(0)
    }

    @Test
    fun `removing the last favorite empties the garage`() {
        val viewModel = FavoritesViewModel(favorites, starships)
        show { StarshipsFavoritesScreen(viewModel, onStarshipClick = {}) }
        waitForText("Millennium Falcon")

        compose.onAllNodesWithContentDescription("Favourite").onFirst().performClick()

        waitForText("Your garage is empty now.", substring = true)
    }

    @Test
    fun `garage that cannot load shows a readable error`() {
        starships.failure = IOException("Unable to resolve host")
        val viewModel = FavoritesViewModel(favorites, starships)
        show { StarshipsFavoritesScreen(viewModel, onStarshipClick = {}) }

        waitForText("Something went wrong. Please try again.")
    }

    @Test
    fun `about shows the links`() {
        show { AboutScreen() }

        waitForText("LinkedIn")
        waitForText("Api 2: Swapi")
        compose.onNodeWithText("Star Wars Garage - Version ${BuildConfig.VERSION_NAME}").assertExists()
    }

    @Test
    fun `link that no app can open shows a message`() {
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        show { AboutScreen() }

        compose.onNodeWithText("LinkedIn").performClick()

        assertEquals("No app found to open this link.", ShadowToast.getTextOfLatestToast())
    }

    private fun writeImage(file: File) = file.outputStream().use {
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }

    /** Waits until the image with [description] is there and no longer loading. */
    private fun waitForImage(description: String) = compose.waitUntil(5_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
        compose.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size == 1 &&
            compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).fetchSemanticsNodes().isEmpty()
    }

    /** How far the refresh indicator is pulled down: 0 is hidden. */
    private fun pullProgress() =
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current

    @Composable
    private fun LargeText(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f), content = content)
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
