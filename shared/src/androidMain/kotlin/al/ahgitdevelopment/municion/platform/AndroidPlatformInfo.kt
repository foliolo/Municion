package al.ahgitdevelopment.municion.platform

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.util.Locale

class AndroidPlatformInfo(
    private val context: Context,
) : PlatformInfo {
    override fun deviceInfo(): DeviceInfo {
        val packageInfo = packageInfo()
        return DeviceInfo(
            platform = AppPlatform.ANDROID,
            appVersion = packageInfo.versionName.orEmpty(),
            appBuild = PackageInfoCompat.getLongVersionCode(packageInfo).toString(),
            osVersion = Build.VERSION.RELEASE,
            deviceModel = deviceModel(),
        )
    }

    override fun localeTag(): String = Locale.getDefault().toLanguageTag()

    private fun packageInfo(): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }

    // Build.MODEL sometimes already carries the brand ("Pixel 8" does not, "Nokia 8.3" does).
    private fun deviceModel(): String =
        if (Build.MODEL.startsWith(Build.MANUFACTURER, ignoreCase = true)) {
            Build.MODEL
        } else {
            "${Build.MANUFACTURER} ${Build.MODEL}"
        }
}
