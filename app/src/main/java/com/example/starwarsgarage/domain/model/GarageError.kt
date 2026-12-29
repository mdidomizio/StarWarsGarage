package com.example.starwarsgarage.domain.model

/** The failures that repositories report, so that screens can explain them to the user. */
sealed class GarageError(cause: Throwable?) : Exception(cause) {
    class NoConnection(cause: Throwable? = null) : GarageError(cause)
    class NotFound(cause: Throwable? = null) : GarageError(cause)
    class Unknown(cause: Throwable? = null) : GarageError(cause)
}
