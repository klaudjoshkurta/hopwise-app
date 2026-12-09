package com.klaudjoshkurta.hopwise

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.klaudjoshkurta.hopwise.designsystem.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveThemeModeUseCase
import com.klaudjoshkurta.hopwise.ui.navigation.HopwiseApp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    private var navController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            observeLanguage().distinctUntilChanged().collect(::applyLanguage)
        }

        setContent {
            // Null until the saved choice is read (a few ms); draw nothing rather than the wrong colours.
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
                val controller = rememberNavController()
                navController = controller
                HopwiseApp(controller)
            }
        }
    }

    /** singleTop: a widget tap while the app is open arrives here instead of a new Activity. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        navController?.handleDeepLink(intent)
    }

    private fun applyLanguage(language: AppLanguage) {
        val desired = language.languageTag?.let { LocaleListCompat.forLanguageTags(it) } ?: LocaleListCompat.getEmptyLocaleList()
        // Only apply real changes: setting the locale recreates the Activity.
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
    }
}

/** The scrims `enableEdgeToEdge` uses by default behind 3-button navigation. */
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
