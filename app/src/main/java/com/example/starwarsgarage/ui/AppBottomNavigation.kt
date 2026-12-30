package com.example.starwarsgarage.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.starwarsgarage.R
import com.example.starwarsgarage.navigation.Screen
import com.example.starwarsgarage.navigation.openTab
import com.example.starwarsgarage.ui.theme.starJediFontFamily

data class BottomNavItem(
    @StringRes val labelRes: Int,
    val icon: Any,
    val route: String
)

@Composable
fun AppBottomNavigation(
    navController: NavController
) {
    val items = listOf(
        BottomNavItem(
            labelRes = R.string.nav_home,
            icon = Icons.Default.Home,
            route = Screen.Home.route
        ),
        BottomNavItem(
            labelRes = R.string.nav_catalog,
            icon = Icons.AutoMirrored.Filled.List,
            route = Screen.Catalog.route
        ),
        BottomNavItem(
            labelRes = R.string.favorites_title,
            icon = painterResource(R.drawable.rocket_launch_64dp),
            route = Screen.Favorites.route
        ),
        BottomNavItem(
            labelRes = R.string.about_screen_title,
            icon = Icons.Default.Settings,
            route = Screen.About.route
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        items.forEach { item ->
            val isSelected = currentDestination?.route == item.route
            NavigationBarItem(
                icon = {
                    when (val icon = item.icon) {
                        is ImageVector -> Icon(imageVector = icon, contentDescription = null)
                        is Painter -> Icon(painter = icon, contentDescription = null)
                    }
                },
                label = { Text(text = stringResource(id = item.labelRes), fontFamily = starJediFontFamily) },
                selected = isSelected,
                onClick = { navController.openTab(item.route) }
            )
        }
    }
}
