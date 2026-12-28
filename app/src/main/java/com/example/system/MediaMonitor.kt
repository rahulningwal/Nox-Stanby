package com.example.system

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveMediaState(
    val hasPermission: Boolean = false,
    val hasActiveSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null
)

object MediaSessionBridge {
    private val _state = MutableStateFlow(ActiveMediaState())
    val state: StateFlow<ActiveMediaState> = _state.asStateFlow()

    @Volatile
    private var activeController: MediaController? = null

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val flat = ComponentName(context, NoxNotificationListenerService::class.java).flattenToString()
        return enabled.contains(flat)
    }

    fun refresh(context: Context) {
        val hasAccess = isNotificationListenerEnabled(context)
        if (!hasAccess) {
            activeController = null
            _state.value = ActiveMediaState(hasPermission = false)
            return
        }
        try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val component = ComponentName(context, NoxNotificationListenerService::class.java)
            val controllers = msm?.getActiveSessions(component).orEmpty()
            val selected = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()
            updateFromController(selected, hasPermission = true)
        } catch (_: SecurityException) {
            activeController = null
            _state.value = ActiveMediaState(hasPermission = false)
        } catch (_: Exception) {
            _state.value = ActiveMediaState(hasPermission = true, hasActiveSession = false)
        }
    }

    fun updateFromController(controller: MediaController?, hasPermission: Boolean = true) {
        activeController = controller
        if (controller == null) {
            _state.value = ActiveMediaState(hasPermission = hasPermission, hasActiveSession = false)
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        _state.value = ActiveMediaState(
            hasPermission = hasPermission,
            hasActiveSession = title.isNotBlank() || playing || controller.playbackState != null,
            title = title.ifBlank { "Active Media" },
            artist = artist.ifBlank { controller.packageName.substringAfterLast('.').uppercase() },
            isPlaying = playing,
            albumArt = art
        )
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        runCatching {
            val controls = controller.transportControls
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controls.pause()
            } else {
                controls.play()
            }
        }
    }

    fun skipNext() {
        runCatching { activeController?.transportControls?.skipToNext() }
    }

    fun skipPrevious() {
        runCatching { activeController?.transportControls?.skipToPrevious() }
    }
}
