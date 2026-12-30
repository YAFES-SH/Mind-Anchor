package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.LockScreen
import com.example.ui.MindAnchorAppNav
import com.example.ui.WelcomeScreen
import com.example.ui.theme.MindAnchorTheme
import com.example.ui.theme.ThemeMode

class MainActivity : FragmentActivity() {
    private var isLocked by mutableStateOf(false)
    private var skipNextLock = false
    private var pendingPhotoCallback: ((Uri?) -> Unit)? = null
    private var pendingNotifPermCallback: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.argb(0x14, 0x00, 0x00, 0x00),
                Color.TRANSPARENT
            )
        )

        // Never block screenshots or streaming previews
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val app = application as RecallApplication
        val launchCycle = if (savedInstanceState == null) {
            app.prefs.incrementLaunchCount()
        } else {
            app.prefs.state.value.launchCount
        }
        isLocked = app.pinStore.isEnabled()

        setContent {
            val prefState by app.prefs.state.collectAsStateWithLifecycle()
            val themeMode = androidx.compose.runtime.remember(prefState.themeMode) {
                ThemeMode.fromKey(prefState.themeMode)
            }
            val onDarkResolved = androidx.compose.runtime.remember {
                { dark: Boolean ->
                    enableEdgeToEdge(
                        statusBarStyle = if (dark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            // Subtle tint behind light status bar icons for sharp contrast
                            SystemBarStyle.light(Color.argb(0x14, 0x0B, 0x12, 0x20), Color.argb(0x28, 0x0B, 0x12, 0x20))
                        },
                        navigationBarStyle = if (dark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.argb(0x10, 0x0B, 0x12, 0x20), Color.argb(0x28, 0x0B, 0x12, 0x20))
                        }
                    )
                }
            }
            val onUnlocked = androidx.compose.runtime.remember { { isLocked = false } }
            val onBeforeExternal = androidx.compose.runtime.remember { { skipNextLock = true } }
            val onFinishOnboarding = androidx.compose.runtime.remember(app.prefs) {
                { name: String, role: String, avatarPath: String? ->
                    app.prefs.completeOnboarding(name, role, avatarPath)
                }
            }

            MindAnchorTheme(
                themeMode = themeMode,
                onDarkThemeResolved = onDarkResolved
            ) {
                when {
                    isLocked -> {
                        LockScreen(
                            pinStore = app.pinStore,
                            biometricEnabled = prefState.biometricEnabled,
                            biometricType = prefState.biometricType,
                            onUnlocked = onUnlocked
                        )
                    }

                    !prefState.onboardingCompleted -> {
                        WelcomeScreen(
                            onBeforeExternalActivity = onBeforeExternal,
                            onFinishOnboarding = onFinishOnboarding
                        )
                    }

                    else -> {
                        MindAnchorAppNav(
                            repository = app.repository,
                            prefs = app.prefs,
                            pinStore = app.pinStore,
                            launchCycle = launchCycle,
                            onBeforeExternalActivity = onBeforeExternal
                        )
                    }
                }
            }
        }
    }

    /**
     * Native Activity fallback for photo picking (Photo Picker / Gallery only, no file manager).
     */
    @Suppress("DEPRECATION")
    fun launchPhotoPickerLegacy(onResult: (Uri?) -> Unit): Boolean {
        pendingPhotoCallback = onResult
        skipNextLock = true

        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                        type = "image/*"
                    }
                )
            }
            add(
                Intent(Intent.ACTION_PICK).apply {
                    setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                }
            )
            add(Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))
        }

        for (intent in candidates) {
            val started = runCatching {
                startActivityForResult(intent, REQ_PICK_PHOTO)
            }.isSuccess
            if (started) return true
        }
        pendingPhotoCallback = null
        return false
    }

    /**
     * Native Activity fallback for requesting POST_NOTIFICATIONS on Android 13+.
     */
    fun requestNotificationPermissionDirect(onResult: (Boolean) -> Unit): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResult(true)
            return true
        }
        pendingNotifPermCallback = onResult
        skipNextLock = true
        return runCatching {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQ_NOTIF_PERMISSION
            )
        }.isSuccess.also { ok ->
            if (!ok) pendingNotifPermCallback = null
        }
    }

    fun openAppNotificationSettings() {
        skipNextLock = true
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_PHOTO) {
            val cb = pendingPhotoCallback
            pendingPhotoCallback = null
            if (resultCode == Activity.RESULT_OK && data != null) {
                val uri = data.data ?: data.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                cb?.invoke(uri)
            } else {
                cb?.invoke(null)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_NOTIF_PERMISSION) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val cb = pendingNotifPermCallback
            pendingNotifPermCallback = null
            cb?.invoke(granted)
        }
    }

    override fun onStop() {
        super.onStop()
        val app = application as RecallApplication
        if (skipNextLock) {
            skipNextLock = false
            return
        }
        if (app.pinStore.isEnabled() && !isChangingConfigurations) {
            isLocked = true
        }
    }

    companion object {
        private const val REQ_PICK_PHOTO = 7301
        private const val REQ_NOTIF_PERMISSION = 7302
    }
}
