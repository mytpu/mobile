package com.example.mytpu

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.example.mytpu.ui.theme.DemoTheme
import com.example.mytpu.ui.theme.MyTpuTheme
import com.example.mytpu.ui.theme.isDark

class MainActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        acceptReturn(intent)
        val preferences = getSharedPreferences("appearance", MODE_PRIVATE)
        setContent {
            var theme by remember { mutableStateOf(DemoTheme.fromPreference(preferences.getString("theme", null))) }
            val dark = theme.isDark(isSystemInDarkTheme())
            SideEffect {
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars = !dark
                bars.isAppearanceLightNavigationBars = !dark
            }
            MyTpuTheme(theme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        when (val state = viewModel.uiState) {
                            UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                            is UiState.SignIn -> LoginScreen(state.error) { viewModel.startLogin(::openLoginBrowser) }
                            is UiState.SignedIn -> DemoShell(state.profile, viewModel, theme, {
                                theme = it
                                preferences.edit().putString("theme", it.name).apply()
                            }, ::openBrowser)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        acceptReturn(intent)
    }

    private fun acceptReturn(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) intent.data?.let(viewModel::finishLogin)
        intent.data = null
    }

    private fun openLoginBrowser(uri: Uri): Boolean {
        val browser = CustomTabsClient.getPackageName(this, null) ?: return false
        return try {
            CustomTabsIntent.Builder().build().apply { intent.setPackage(browser) }.launchUrl(this, uri)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun openBrowser(uri: Uri): Boolean {
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
