package al.ahgitdevelopment.municion.domain.usecase

/** A purchase takes more of this year's quota than the guía has left. */
class InsufficientQuotaException(
    val requested: Int,
    val available: Int,
) : IllegalStateException("Insufficient quota: requested $requested, available $available")

/** The purchase points to a guía that is not on this device. */
class GuiaNotFoundException(
    idPosGuia: Int,
) : IllegalArgumentException("Guia not found: $idPosGuia")
