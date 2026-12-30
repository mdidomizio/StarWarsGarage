package com.example.starwarsgarage.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/** Names the route, so that a second tap cannot also close the screen below. */
fun NavController.closeDetails() = popBackStack(Screen.Pdp.route, inclusive = true)

/** Opens a tab as the user left it. Details is closed first, or it would be restored in place of the tab. */
fun NavController.openTab(route: String) {
    closeDetails()
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
