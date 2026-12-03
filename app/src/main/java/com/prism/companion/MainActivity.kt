package com.prism.companion

import android.graphics.Color
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.designsystem.GlassTuning
import com.prism.companion.designsystem.PrismTheme
import com.prism.companion.navigation.PrismNavGraph

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            window.attributes = window.attributes.apply { preferredRefreshRate = 60f }
        }
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            LaunchedEffect(data.darkTheme) {
                val style = if (data.darkTheme) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            // Scans must not keep running while the app is in the background.
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stopScan() }
            PrismTheme(
                dark = data.darkTheme,
                glass = GlassTuning(data.glassTransparency / 100f, data.glassBlur.toFloat(), data.glassBrightness / 100f),
            ) { PrismNavGraph(vm) }
        }
    }
}
