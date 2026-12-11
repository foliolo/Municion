package al.ahgitdevelopment.municion.data.sync

import platform.Foundation.NSNumber
import platform.Foundation.numberWithBool

// numberWithBool returns the kCFBooleanTrue/False singleton, which Firebase iOS serializes as a
// JSON boolean. Typed as NSNumber, Kotlin/Native passes the Objective-C object through unchanged.
actual fun rtdbBoolean(value: Boolean): Any = NSNumber.numberWithBool(value)

actual val platformWroteNumericDeleted: Boolean = true
