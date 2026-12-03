package com.prism.companion.notifications

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NotificationAppMapperTests {
    @Test fun mapsPopularSocialAppsToDocumentedWatchTypes() {
        assertEquals(8, NotificationAppMapper.route("com.instagram.android", null)?.appType)
        assertEquals(10, NotificationAppMapper.route("com.facebook.orca", null)?.appType)
        assertEquals(15, NotificationAppMapper.route("org.telegram.messenger", null)?.appType)
        assertEquals(13, NotificationAppMapper.route("com.snapchat.android", null)?.appType)
    }

    @Test fun routesCallCategoryBeforeAppSpecificMapping() {
        val route = NotificationAppMapper.route("com.whatsapp", Notification.CATEGORY_CALL)
        assertNotNull(route)
        assertEquals(1, route?.appType)
        assertEquals("n_calls", route?.settingKey)
    }

    @Test fun unknownAppsUseOtherAppsChannel() {
        val route = NotificationAppMapper.route("example.unknown.app", null)
        assertEquals(18, route?.appType)
        assertEquals("n_other", route?.settingKey)
    }
}
