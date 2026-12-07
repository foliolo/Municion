package al.ahgitdevelopment.municion.platform

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
actual fun rememberPermissionRequester(permission: AppPermission): PermissionRequester {
    val manifestPermission = permission.manifestPermission()
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, manifestPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            granted = result
        }
    return remember(granted) {
        object : PermissionRequester {
            override val isGranted: Boolean = granted

            override fun request() {
                if (!granted) launcher.launch(manifestPermission)
            }
        }
    }
}

private fun AppPermission.manifestPermission(): String =
    when (this) {
        AppPermission.CALENDAR -> Manifest.permission.WRITE_CALENDAR
    }
