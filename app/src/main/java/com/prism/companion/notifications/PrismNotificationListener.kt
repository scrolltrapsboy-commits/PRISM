package com.prism.companion.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.prism.companion.bluetooth.BleCommandBridge
import com.prism.companion.storage.PrismStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** User-authorized phone notification bridge. Only mapped, enabled apps are forwarded. */
class PrismNotificationListener : NotificationListenerService() {
    private val worker = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastPayload = ConcurrentHashMap<String, String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val mapping = when (sbn.packageName) {
            "com.whatsapp", "com.whatsapp.w4b" -> 5 to "n_wa"
            "com.google.android.gm" -> 19 to "n_gmail"
            "com.google.android.calendar", "com.android.calendar" -> 2 to "n_cal"
            "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.messaging" -> 3 to "n_sms"
            "com.android.phone", "com.samsung.android.incallui", "com.google.android.dialer" -> 1 to "n_calls"
            else -> null
        } ?: return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        val fingerprint = "$title\u0000$body"
        if (lastPayload.put(sbn.key, fingerprint) == fingerprint) return

        worker.launch {
            val store = PrismStore(applicationContext)
            val preferences = runCatching { store.data.first() }.getOrNull() ?: return@launch
            if (!preferences.flag(mapping.second, true)) return@launch
            BleCommandBridge.manager?.sendNotification(mapping.first, title.ifBlank { sbn.packageName }, body)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        lastPayload.remove(sbn.key)
    }

    override fun onDestroy() {
        worker.cancel()
        super.onDestroy()
    }
}
