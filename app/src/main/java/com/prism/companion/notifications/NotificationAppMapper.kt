package com.prism.companion.notifications

import android.app.Notification

/** Maps Android notification sources to documented WA37V1 notification type IDs. */
data class NotificationRoute(val appType: Int, val settingKey: String, val label: String)

object NotificationAppMapper {
    private val routes = mapOf(
        "com.whatsapp" to NotificationRoute(5, "n_wa", "WhatsApp"),
        "com.whatsapp.w4b" to NotificationRoute(5, "n_wa", "WhatsApp Business"),
        "com.instagram.android" to NotificationRoute(8, "n_instagram", "Instagram"),
        "com.facebook.orca" to NotificationRoute(10, "n_messenger", "Messenger"),
        "com.facebook.katana" to NotificationRoute(7, "n_facebook", "Facebook"),
        "org.telegram.messenger" to NotificationRoute(15, "n_telegram", "Telegram"),
        "com.snapchat.android" to NotificationRoute(13, "n_snapchat", "Snapchat"),
        "com.twitter.android" to NotificationRoute(9, "n_twitter", "X"),
        "com.linkedin.android" to NotificationRoute(16, "n_linkedin", "LinkedIn"),
        "com.google.android.gm" to NotificationRoute(19, "n_gmail", "Gmail"),
        "com.google.android.calendar" to NotificationRoute(2, "n_cal", "Calendar"),
        "com.android.calendar" to NotificationRoute(2, "n_cal", "Calendar"),
        "com.google.android.apps.messaging" to NotificationRoute(3, "n_sms", "Messages"),
        "com.samsung.android.messaging" to NotificationRoute(3, "n_sms", "Messages"),
        "com.android.messaging" to NotificationRoute(3, "n_sms", "Messages"),
        "com.android.phone" to NotificationRoute(1, "n_calls", "Phone calls"),
        "com.samsung.android.incallui" to NotificationRoute(1, "n_calls", "Phone calls"),
        "com.google.android.dialer" to NotificationRoute(1, "n_calls", "Phone calls"),
    )

    /** Call-category notifications take priority, including supported VoIP apps. */
    fun route(packageName: String, category: String?): NotificationRoute? {
        if (category == Notification.CATEGORY_CALL) return NotificationRoute(1, "n_calls", "Incoming calls")
        return routes[packageName] ?: NotificationRoute(18, "n_other", "Other apps")
    }

    fun isKnown(packageName: String): Boolean = packageName in routes
}
