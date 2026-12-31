package com.example.starwarsgarage

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MainActivityTest {

    // An empty activity, because opening the real one here makes tests that run later fail.
    @Test
    @Config(qualifiers = "notnight")
    fun `system bar icons are white in light mode too`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).get()

        activity.enableDarkEdgeToEdge()

        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        assertFalse(bars.isAppearanceLightStatusBars)
        assertFalse(bars.isAppearanceLightNavigationBars)
    }
}
