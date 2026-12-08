package com.klaudjoshkurta.hopwise

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.klaudjoshkurta.hopwise.designsystem.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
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

    private var navController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fully transparent navigation bar, also in 3-button mode, so the map reaches the bottom edge.
        // Screens with lists pad themselves with the system-bar insets.
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false

        lifecycleScope.launch {
            observeLanguage().distinctUntilChanged().collect(::applyLanguage)
        }

        setContent {
            HopwiseTheme {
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
