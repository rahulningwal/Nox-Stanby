package com.example.system

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

class NoxNotificationListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var trackedController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            MediaSessionBridge.updateFromController(trackedController, hasPermission = true)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            MediaSessionBridge.updateFromController(trackedController, hasPermission = true)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachPrimaryController(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val msm = getSystemService(MEDIA_SESSION_SERVICE) as? MediaSessionManager
            sessionManager = msm
            val component = ComponentName(this, NoxNotificationListenerService::class.java)
            msm?.addOnActiveSessionsChangedListener(sessionsListener, component)
            attachPrimaryController(msm?.getActiveSessions(component).orEmpty())
        } catch (_: SecurityException) {
            MediaSessionBridge.updateFromController(null, hasPermission = false)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanup()
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun attachPrimaryController(controllers: List<MediaController>) {
        trackedController?.unregisterCallback(controllerCallback)
        val primary = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()
        trackedController = primary
        primary?.registerCallback(controllerCallback)
        MediaSessionBridge.updateFromController(primary, hasPermission = true)
    }

    private fun cleanup() {
        trackedController?.unregisterCallback(controllerCallback)
        trackedController = null
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
        }
        sessionManager = null
    }
}
