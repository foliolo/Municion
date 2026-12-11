@file:OptIn(ExperimentalForeignApi::class)

package al.ahgitdevelopment.municion.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.Foundation.preferredLanguages
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

class IosPlatformInfo : PlatformInfo {
    override fun deviceInfo(): DeviceInfo {
        val bundle = NSBundle.mainBundle
        return DeviceInfo(
            platform = AppPlatform.IOS,
            appVersion = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
            appBuild = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "",
            osVersion = UIDevice.currentDevice.systemVersion,
            deviceModel = machineIdentifier(),
        )
    }

    // Compose Resources picks its texts from the first preferred language too.
    override fun localeTag(): String =
        NSLocale.preferredLanguages.firstOrNull() as? String
            ?: NSLocale.currentLocale.localeIdentifier.replace('_', '-')

    // `UIDevice.model` only says "iPhone"; `uname` gives the hardware identifier, e.g. "iPhone16,1".
    private fun machineIdentifier(): String =
        memScoped {
            val systemInfo = alloc<utsname>()
            uname(systemInfo.ptr)
            systemInfo.machine.toKString()
        }
}
