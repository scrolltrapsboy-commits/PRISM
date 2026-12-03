package com.prism.companion.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.prism.companion.AppViewModel
import com.prism.companion.designsystem.Motion
import com.prism.companion.ui.*

@Composable
fun PrismNavGraph(vm: AppViewModel, modifier: Modifier = Modifier) {
    val controller = rememberNavController()
    val nav = Nav(controller)
    val enter = fadeIn(tween(Motion.EnterMs, easing = Motion.EnterEasing)) + slideInHorizontally(tween(Motion.EnterMs, easing = Motion.EnterEasing)) { it / 12 }
    val exit = fadeOut(tween(Motion.ExitMs, easing = Motion.ExitEasing))
    NavHost(
        controller, Routes.SPLASH, modifier,
        enterTransition = { enter }, exitTransition = { exit },
        popEnterTransition = { fadeIn(tween(Motion.EnterMs, easing = Motion.EnterEasing)) }, popExitTransition = { exit },
    ) {
        composable(Routes.SPLASH) { SplashScreen(vm, nav) }
        composable(Routes.WELCOME) { WelcomeScreen(vm, nav) }
        composable(Routes.PERMISSIONS) { PermissionsScreen(vm, nav) }
        composable(Routes.FIND_WATCH) { FindWatchScreen(vm, nav) }
        composable(Routes.CONNECTED) { ConnectedScreen(vm, nav) }
        composable(Routes.HOME) { HomeScreen(vm, nav) }
        composable(Routes.FACE_STUDIO) { FaceStudioScreen(vm, nav) }
        composable(Routes.BOOT_STUDIO) { BootStudioScreen(vm, nav) }
        composable(Routes.ANIM_PREVIEW) { AnimPreviewScreen(vm, nav) }
        composable(Routes.APPEARANCE) { AppearanceScreen(vm, nav) }
        composable(Routes.WATCH_SETTINGS) { WatchSettingsScreen(vm, nav) }
        composable(Routes.NOTIFICATIONS) { NotificationsScreen(vm, nav) }
        composable(Routes.HEALTH) { HealthScreen(vm, nav) }
        composable(Routes.CALLING) { PhoneCallingScreen(nav) }
        composable(Routes.SPORTS) { SportsScreen(vm, nav) }
        composable(Routes.SYNC) { SyncScreen(vm, nav) }
        composable(Routes.DEVICE_INFO) { DeviceInfoScreen(vm, nav) }
        composable(Routes.FIRMWARE) { FirmwareScreen(vm, nav) }
        composable(Routes.DIAGNOSTICS) { DiagnosticsScreen(vm, nav) }
        composable(Routes.SAVED) { SavedScreen(vm, nav) }
        composable(Routes.PROFILE) { ProfileScreen(vm, nav) }
        composable(Routes.WATCH_UI) { WatchUiPrototypeScreen(vm, nav) }
    }
}
