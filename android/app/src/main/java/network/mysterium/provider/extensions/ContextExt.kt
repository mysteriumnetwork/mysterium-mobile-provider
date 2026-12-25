package network.mysterium.provider.extensions

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity


fun Context.getActivity(): Activity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.getActivity()
    else -> null
}

fun Context.appVersion(): String? {
    val info = packageManager.getPackageInfoCompat(packageName, 0)
    return info.versionName
}

/**
 * Asks for the screen lock of the phone. Null if the phone has no screen lock
 */
@Suppress("DEPRECATION")
fun Context.confirmScreenLockIntent(title: String): Intent? =
    (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
        .createConfirmDeviceCredentialIntent(title, null)

fun PackageManager.getPackageInfoCompat(packageName: String, flags: Int = 0): PackageInfo =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
    } else {
        @Suppress("DEPRECATION") getPackageInfo(packageName, flags)
    }
