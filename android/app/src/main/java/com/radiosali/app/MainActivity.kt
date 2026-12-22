package com.radiosali.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.radiosali.app.domain.util.DeepLinkTarget
import com.radiosali.app.domain.util.ShareAndDeepLinks
import com.radiosali.app.ui.RadiosaliApp
import com.radiosali.app.ui.theme.RadiosaliTheme
import com.radiosali.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val pendingDeepLink = mutableStateOf<DeepLinkTarget?>(null)
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink.value = ShareAndDeepLinks.parseDeepLink(intent?.data)

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as RadiosaliApplication
        runCatching { app.billingManager.start() }
        runCatching { app.authManager.start() }
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app)
            )
            val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            val language by viewModel.language.collectAsStateWithLifecycle()
            val layoutDirection = if (language == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr
            val deepLink by pendingDeepLink

            LaunchedEffect(deepLink) {
                val target = deepLink ?: return@LaunchedEffect
                viewModel.handleDeepLink(target)
                pendingDeepLink.value = null
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                RadiosaliTheme(darkTheme = isDark) {
                    RadiosaliApp(
                        viewModel = viewModel,
                        playerController = app.playerController,
                        downloadManager = app.downloadManager,
                        billingManager = app.billingManager,
                        authManager = app.authManager,
                        activityResultRegistry = activityResultRegistry
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ShareAndDeepLinks.parseDeepLink(intent.data)?.let {
            pendingDeepLink.value = it
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { (application as RadiosaliApplication).billingManager.refreshSubscriptionOnResume() }
    }

    override fun onDestroy() {
        if (isFinishing) {
            runCatching { (application as RadiosaliApplication).billingManager.release() }
            runCatching { (application as RadiosaliApplication).authManager.release() }
        }
        super.onDestroy()
    }
}
