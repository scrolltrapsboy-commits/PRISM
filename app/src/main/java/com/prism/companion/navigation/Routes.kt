package com.prism.companion.navigation

import androidx.navigation.NavHostController

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val PERMISSIONS = "permissions"
    const val FIND_WATCH = "find_watch"
    const val CONNECTED = "connected"
    const val HOME = "home"
    const val FACE_STUDIO = "face_studio"
    const val BOOT_STUDIO = "boot_studio"
    const val ANIM_PREVIEW = "anim_preview"
    const val APPEARANCE = "appearance"
    const val WATCH_SETTINGS = "watch_settings"
    const val NOTIFICATIONS = "notifications"
    const val HEALTH = "health"
    const val CALLING = "calling"
    const val SPORTS = "sports"
    const val SYNC = "sync"
    const val DEVICE_INFO = "device_info"
    const val FIRMWARE = "firmware"
    const val DIAGNOSTICS = "diagnostics"
    const val SAVED = "saved"
    const val PROFILE = "profile"
    /** Interactive preview of the six watch-side PRISM OS reference designs (not firmware on the watch). */
    const val WATCH_UI = "watch_ui"

    val tabs = listOf(HOME, FACE_STUDIO, BOOT_STUDIO, DEVICE_INFO, PROFILE)
}

/** Thin navigation helper used by every screen. */
class Nav(private val c: NavHostController) {
    fun go(route: String) { c.navigate(route) { launchSingleTop = true } }
    fun back() { if (!c.popBackStack()) c.navigate(Routes.HOME) { launchSingleTop = true } }
    fun tab(route: String) {
        c.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    /** Replace the current screen (no back entry), used for the first-launch flow. */
    fun replace(route: String, popTo: String) {
        c.navigate(route) { popUpTo(popTo) { inclusive = true }; launchSingleTop = true }
    }
    fun resetToHome() { c.navigate(Routes.HOME) { popUpTo(0) { inclusive = true }; launchSingleTop = true } }
}
