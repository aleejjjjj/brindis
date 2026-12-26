package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.prefs.AppPreferences
import com.example.prefs.AppPreferencesRepository
import com.example.ui.BrindisApp
import com.example.ui.theme.BrindisTheme
import com.example.widget.BrindisWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val prefsRepo = remember { AppPreferencesRepository(applicationContext) }
            val preferences by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            val scope = rememberCoroutineScope()

            LaunchedEffect(preferences.themeId.isDark) {
                val style = if (preferences.themeId.isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            BrindisTheme(preferences = preferences) {
                BrindisApp(
                    preferences = preferences,
                    onUpdatePreferences = { transform ->
                        scope.launch {
                            prefsRepo.update(transform)
                            BrindisWidgetProvider.updateAllWidgets(applicationContext)
                        }
                    },
                    onResetPreferences = {
                        scope.launch {
                            prefsRepo.resetAll()
                            BrindisWidgetProvider.updateAllWidgets(applicationContext)
                        }
                    }
                )
            }
        }
    }
}
