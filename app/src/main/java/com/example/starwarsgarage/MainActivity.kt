package com.example.starwarsgarage

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.starwarsgarage.navigation.AppNavigation
import com.example.starwarsgarage.ui.AppBottomNavigation
import com.example.starwarsgarage.ui.theme.StarWarsGarageTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableDarkEdgeToEdge()
        setContent {
            StarWarsGarageTheme {
                val navController = rememberNavController()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = { AppBottomNavigation(navController = navController) }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        // Consumed, so that the top bars do not add the status bar again.
                        modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
                    )
                }
            }
        }
    }
}

/** The app is always dark, so the system bar icons must be white in light mode too. */
fun ComponentActivity.enableDarkEdgeToEdge() {
    val darkBar = SystemBarStyle.dark(Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = darkBar, navigationBarStyle = darkBar)
}
