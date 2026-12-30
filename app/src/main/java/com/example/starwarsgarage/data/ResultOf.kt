package com.example.starwarsgarage.data

import com.example.starwarsgarage.domain.model.GarageError
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Like [runCatching], but failures are always a [GarageError] and cancellation is not swallowed. */
inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: GarageError) {
    Result.failure(e)
} catch (e: IOException) {
    Result.failure(GarageError.NoConnection(e))
} catch (e: Exception) {
    Result.failure(GarageError.Unknown(e))
}
