package com.example.starwarsgarage.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.starwarsgarage.ui.about.AboutScreen
import com.example.starwarsgarage.ui.catalog.StarshipsCatalogScreen
import com.example.starwarsgarage.ui.favourites.StarshipsFavoritesScreen
import com.example.starwarsgarage.ui.home.HomeScreen
import com.example.starwarsgarage.ui.pdp.StarshipPdpScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val openDetails = { starshipId: String -> navController.navigate(Screen.Pdp.createRoute(starshipId)) }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(homeViewModel = hiltViewModel(), onStarshipClick = openDetails)
        }
        composable(Screen.Catalog.route) {
            StarshipsCatalogScreen(viewModel = hiltViewModel(), onStarshipClick = openDetails)
        }
        composable(Screen.Pdp.route) {
            StarshipPdpScreen(viewModel = hiltViewModel(), onBack = { navController.closeDetails() })
        }
        composable(Screen.Favorites.route) {
            StarshipsFavoritesScreen(viewModel = hiltViewModel(), onStarshipClick = openDetails)
        }
        composable(Screen.About.route) { AboutScreen() }
    }
}
