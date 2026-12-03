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

/** User-authorized phone notification bridge for documented WA37V1 app-type IDs. */
class PrismNotificationListener : NotificationListenerService() {
    private val worker = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastPayload = ConcurrentHashMap<String, String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification
        val route = NotificationAppMapper.route(sbn.packageName, notification.category) ?: return
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val fingerprint = "${route.appType}\u0000$title\u0000$body"
        if (lastPayload.put(sbn.key, fingerprint) == fingerprint) return

        worker.launch {
            val store = PrismStore(applicationContext)
            val preferences = runCatching { store.data.first() }.getOrNull() ?: return@launch
            if (!preferences.flag(route.settingKey, true)) return@launch
            // WA37V1 notifications are sent only over the acknowledged command channel.
            BleCommandBridge.manager?.sendNotification(
                route.appType,
                title.ifBlank { route.label },
                body.ifBlank { route.label }
            )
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
