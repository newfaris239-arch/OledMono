package com.oledmono.app.ui

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.components.MonoTabBar
import com.oledmono.app.ui.screens.GalleryScreen
import com.oledmono.app.ui.screens.GuideScreen
import com.oledmono.app.ui.screens.IconsScreen
import com.oledmono.app.ui.screens.LauncherTabScreen
import com.oledmono.app.ui.screens.OnboardingScreen
import com.oledmono.app.ui.screens.PreviewScreen

private val TABS = listOf("Walls", "Preview", "Icons", "Launcher", "Guide")

/** Root composable: onboarding gate, tab host, and the one-shot event collector. */
@Composable
fun OledMonoApp(vm: MainViewModel = viewModel()) {
    val onboarded by vm.onboardingDone.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbar.showSnackbar(event.text)
                is UiEvent.Launch -> try {
                    context.startActivity(event.intent)
                } catch (e: ActivityNotFoundException) {
                    snackbar.showSnackbar("No app on this device can handle that action.")
                }
            }
        }
    }

    Scaffold(
        containerColor = Mono.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (onboarded) MonoTabBar(TABS, tab) { tab = it } },
    ) { padding ->
        if (!onboarded) {
            OnboardingScreen(vm)
        } else {
            val mod = Modifier.padding(padding)
            androidx.compose.foundation.layout.Box(mod) {
                when (tab) {
                    0 -> GalleryScreen(vm, onOpenPreview = { tab = 1 })
                    1 -> PreviewScreen(vm)
                    2 -> IconsScreen(vm)
                    3 -> LauncherTabScreen(vm)
                    else -> GuideScreen()
                }
            }
        }
    }
}
