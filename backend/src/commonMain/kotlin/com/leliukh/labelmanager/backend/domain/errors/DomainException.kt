package com.leliukh.labelmanager.backend.domain.errors

import kotlin.time.Instant

/**
 * A request the rules of the game reject. Thrown inside a store transaction it also rolls the
 * transaction back. The API layer maps every subtype to an error response.
 *
 * @param message explanation for logs and the error body
 */
internal sealed class DomainException(message: String) : RuntimeException(message) {

    /** @param fieldErrors field name to problem description */
    class ValidationFailed(public val fieldErrors: Map<String, String>) :
        DomainException("Validation failed: ${fieldErrors.keys.joinToString()}")

    class EmailTaken : DomainException("An account with this email already exists")

    class InvalidCredentials : DomainException("Wrong email or password")

    /** @param message what is wrong with the credentials */
    class Unauthorized(message: String) : DomainException(message)

    /** @param message which resource the caller may not touch */
    class Forbidden(message: String) : DomainException(message)

    /** @param message which resource is missing */
    class NotFound(message: String) : DomainException(message)

    class ArtistAlreadyListed : DomainException("The artist is already on the market")

    class ListingNotAvailable : DomainException("The listing was sold or withdrawn")

    class CannotBuyOwnArtist : DomainException("A label cannot buy its own artist")

    class CannotFavoriteOwnArtist : DomainException("A label cannot favorite its own artist")

    /** @param askingPrice the listing's current asking price */
    class PriceChanged(public val askingPrice: Long) :
        DomainException("The asking price changed to $askingPrice")

    /** @param changeableAt earliest moment the price may change again */
    class PriceChangeTooSoon(public val changeableAt: Instant) :
        DomainException("The price can change again at $changeableAt")

    /**
     * @param required the asking price
     * @param available the buyer's budget
     */
    class InsufficientBudget(public val required: Long, public val available: Long) :
        DomainException("The budget of $available is below the asking price of $required")
}
