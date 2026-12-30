package com.example.starwarsgarage.data

import com.example.starwarsgarage.domain.model.GarageError
import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultOfTest {

    @Test
    fun `cancellation is rethrown`() {
        assertThrows(CancellationException::class.java) { resultOf { throw CancellationException() } }
    }

    @Test
    fun `failures become typed errors`() {
        val notFound = GarageError.NotFound()

        assertEquals(notFound, resultOf { throw notFound }.exceptionOrNull())
        assertTrue(resultOf { throw IOException() }.exceptionOrNull() is GarageError.NoConnection)
        assertTrue(resultOf { error("x") }.exceptionOrNull() is GarageError.Unknown)
    }
}
