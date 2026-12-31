package com.example.starwarsgarage.ui

import android.app.Application
import android.content.ComponentName
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.navigation.Screen
import com.example.starwarsgarage.navigation.closeDetails
import com.example.starwarsgarage.navigation.openDetails
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.catalog.StarshipsCatalogScreen
import com.example.starwarsgarage.ui.theme.StarWarsGarageTheme
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Before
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
class TabNavigationTest {

    private val starships = FakeStarshipRepository(*Array(60) { starship("$it", "Ship $it") })
    private lateinit var navController: NavHostController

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

    @Before
    fun showApp() = compose.setContent {
        StarWarsGarageTheme {
            navController = rememberNavController()
            Scaffold(bottomBar = { AppBottomNavigation(navController) }) { padding ->
                NavHost(navController, Screen.Home.route, Modifier.padding(padding)) {
                    composable(Screen.Home.route) { Text("Home content") }
                    composable(Screen.Catalog.route) {
                        StarshipsCatalogScreen(
                            viewModel { StarshipsCatalogViewModel(starships, FakeFavoritesRepository()) },
                            onStarshipClick = { navController.openDetails(it) }
                        )
                    }
                    // As tall as the real page, or a second tap would miss the catalog below it.
                    composable(Screen.Pdp.route) { Text("Details content", Modifier.fillMaxSize()) }
                    composable(Screen.About.route) { Text("About content") }
                }
            }
        }
    }

    @Test
    fun `catalog returns to its scroll position`() {
        scrollCatalog()

        tab("About")
        waitForText("About content")
        tab("Catalog")

        waitForText("Ship 40")
    }

    @Test
    fun `catalog returns to its scroll position after details`() {
        scrollCatalog()

        compose.onNodeWithText("Ship 40").performClick()
        waitForText("Details content")
        compose.runOnUiThread { navController.closeDetails() }

        waitForText("Ship 40")
    }

    @Test
    fun `new search starts at the top and then keeps its scroll position`() {
        scrollCatalog()

        compose.onNode(hasSetTextAction()).performTextInput("ship")
        waitForText("Ship 0")

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        compose.onNodeWithText("Ship 40").performClick()
        waitForText("Details content")
        compose.runOnUiThread { navController.closeDetails() }
        waitForText("Ship 40")
    }

    @Test
    fun `tab closes the details that were opened from it`() {
        scrollCatalog()
        compose.onNodeWithText("Ship 40").performClick()
        waitForText("Details content")

        tab("Catalog")

        waitForText("Ship 40")
        compose.onNodeWithText("Details content").assertDoesNotExist()
    }

    @Test
    fun `double tap on a card opens details once`() {
        tab("Catalog")
        waitForText("Ship 0")
        compose.onNodeWithText("Ship 5").performTouchInput {
            click()
            advanceEventTime(150)
            click()
        }
        waitForText("Details content")

        tab("Catalog")

        waitForText("Ship 0")
        assertEquals(Screen.Catalog.route, navController.currentDestination?.route)
    }

    @Test
    fun `home tab closes the details that were opened from home`() {
        compose.runOnUiThread { navController.openDetails("1") }
        waitForText("Details content")

        tab("Home")

        waitForText("Home content")
        compose.onNodeWithText("Details content").assertDoesNotExist()
    }

    @Test
    fun `leaving details twice keeps the screen below`() {
        compose.runOnUiThread { navController.openDetails("1") }
        waitForText("Details content")

        compose.runOnUiThread { repeat(2) { navController.closeDetails() } }

        waitForText("Home content")
        assertEquals(Screen.Home.route, navController.currentDestination?.route)
    }

    private fun scrollCatalog() {
        tab("Catalog")
        waitForText("Ship 0")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        waitForText("Ship 40")
    }

    private fun tab(name: String) = compose.onNodeWithText(name).performClick()

    private fun waitForText(text: String) = compose.waitUntil(5_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
        compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
    }
}
