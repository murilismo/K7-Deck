package com.example.data.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Enables MediaSessionManager.getActiveSessions() so K7 Deck can read real-time
 * Amazon Music metadata, album artwork, playback position, and dispatch controls.
 */
class K7MediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        AmazonMusicBridgeHolder.onServiceConnected(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn?.packageName == AMAZON_MUSIC_PACKAGE) {
            AmazonMusicBridgeHolder.refreshNow()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn?.packageName == AMAZON_MUSIC_PACKAGE) {
            AmazonMusicBridgeHolder.refreshNow()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        AmazonMusicBridgeHolder.onServiceDisconnected()
    }

    companion object {
        const val AMAZON_MUSIC_PACKAGE = "com.amazon.mp3"
    }
}
