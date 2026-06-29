package com.suzuna.class_attendance_system

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.suzuna.class_attendance_system.ui.navigation.AppNavigation
import com.suzuna.class_attendance_system.ui.theme.AppTheme
import com.suzuna.class_attendance_system.viewmodel.SettingsViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by settingsViewModel.themeMode.collectAsState()
            val localeCode by settingsViewModel.language.collectAsState()
            val context = LocalContext.current
            val localeContext = remember(localeCode, context) {
                if (localeCode != "zh") {
                    val config = Configuration(context.resources.configuration)
                    config.setLocale(Locale(localeCode))
                    context.createConfigurationContext(config)
                } else {
                    context
                }
            }
            CompositionLocalProvider(LocalContext provides localeContext) {
                AppTheme(themeMode = themeMode) {
                    AppNavigation()
                }
            }
        }
    }
}
