package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.platform.DeviceInfo
import al.ahgitdevelopment.municion.platform.PlatformInfo

class FakePlatformInfo(
    var device: DeviceInfo = DeviceInfo(AppPlatform.ANDROID, "4.2.0", "48", "15", "Google Pixel 8"),
    var locale: String = "es-ES",
) : PlatformInfo {
    override fun deviceInfo(): DeviceInfo = device

    override fun localeTag(): String = locale
}
