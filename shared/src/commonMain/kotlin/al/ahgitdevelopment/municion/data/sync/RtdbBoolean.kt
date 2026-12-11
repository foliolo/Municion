package al.ahgitdevelopment.municion.data.sync

/**
 * The value Firebase's native SDK stores as a JSON boolean. Android's SDK takes a Kotlin Boolean
 * as is; Firebase iOS only writes true/false for the CFBoolean singleton and sends any other
 * NSNumber (such as a bridged Kotlin Boolean) as 0/1.
 */
expect fun rtdbBoolean(value: Boolean): Any

/** True where 4.1.0 wrote `deleted` as 0/1 (iOS): those records are re-uploaded once as booleans. */
expect val platformWroteNumericDeleted: Boolean
