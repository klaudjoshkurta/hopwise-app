package com.klaudjoshkurta.hopwise

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.klaudjoshkurta.hopwise.data.geofence.ArrivalNotificationHelper
import com.klaudjoshkurta.hopwise.data.geofence.GeofenceManager
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveThemeModeUseCase
import com.klaudjoshkurta.hopwise.ui.app.HopwiseApp
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The single Activity. Every screen is a Compose destination inside [HopwiseApp], much like a
 * single-page app with a client-side router.
 *
 * It extends AppCompatActivity (not ComponentActivity) only so AppCompatDelegate can switch the
 * per-app language on Android 12 and lower too.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var observeLanguage: ObserveLanguageUseCase
    @Inject lateinit var observeThemeMode: ObserveThemeModeUseCase
    @Inject lateinit var markerRepository: MarkerRepository
    @Inject lateinit var geofenceManager: GeofenceManager

    private var pendingMarkerId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingMarkerId = savedInstanceState?.getString(STATE_PENDING_MARKER_ID)
            ?: intent?.getStringExtra(ArrivalNotificationHelper.EXTRA_MARKER_ID)

        lifecycleScope.launch {
            observeLanguage().distinctUntilChanged().collect(::applyLanguage)
        }

        setContent {
            // Null until the saved choice is read (a few ms); draw nothing rather than the wrong colors.
            val themeMode by remember { observeThemeMode() }.collectAsStateWithLifecycle(initialValue = null)
            val mode = themeMode ?: return@setContent
            val darkTheme = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the app's colours, not just the system's.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
                )
                onDispose {}
            }
            HopwiseTheme(darkTheme = darkTheme) {
                HopwiseApp(
                    pendingMarkerId = pendingMarkerId,
                    onPendingMarkerHandled = { pendingMarkerId = null },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-sync geofences whenever returning from system settings so newly granted or revoked
        // precise/background/notification permissions take effect immediately.
        lifecycleScope.launch {
            geofenceManager.sync(markerRepository.markers.first())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_MARKER_ID, pendingMarkerId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ArrivalNotificationHelper.EXTRA_MARKER_ID)?.let { markerId ->
            pendingMarkerId = markerId
        }
    }

    private fun applyLanguage(language: AppLanguage) {
        val desired = language.languageTag?.let { LocaleListCompat.forLanguageTags(it) } ?: LocaleListCompat.getEmptyLocaleList()
        // Only apply real changes: setting the locale recreates the Activity.
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
    }

    private companion object {
        const val STATE_PENDING_MARKER_ID = "pending_marker_id"
    }
}

/** The scrims `enableEdgeToEdge` uses by default behind 3-button navigation. */
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
