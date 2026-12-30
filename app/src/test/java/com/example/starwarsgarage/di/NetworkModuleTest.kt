package com.example.starwarsgarage.di

import com.example.starwarsgarage.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkModuleTest {

    // Runs for debug and release: only debug builds may log requests and responses.
    @Test
    fun `only debug builds log network content`() {
        val client = NetworkModule.provideOkHttpClient()

        assertEquals(BuildConfig.DEBUG, (client.interceptors + client.networkInterceptors).isNotEmpty())
    }
}
