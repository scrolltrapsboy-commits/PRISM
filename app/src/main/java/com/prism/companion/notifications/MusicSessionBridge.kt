package com.prism.companion.notifications

import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class MusicPlayback(
    val title: String = "",
    val artist: String = "",
    val playing: Boolean = false,
    val available: Boolean = false,
)

object MusicSessionBridge {
    private val _state = MutableStateFlow(MusicPlayback())
    val state: StateFlow<MusicPlayback> = _state
    @Volatile private var active: MediaController? = null
    private var callback: MediaController.Callback? = null

    @Synchronized
    fun update(controllers: List<MediaController>?) {
        val selected = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull()
        if (active?.sessionToken != selected?.sessionToken) {
            callback?.let { old -> runCatching { active?.unregisterCallback(old) } }
            active = selected
            callback = selected?.let { controller ->
                object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) = publish(controller)
                    override fun onMetadataChanged(metadata: MediaMetadata?) = publish(controller)
                    override fun onSessionDestroyed() {
                        if (active?.sessionToken == controller.sessionToken) {
                            active = null
                            _state.value = MusicPlayback()
                        }
                    }
                }.also(controller::registerCallback)
            }
        }
        publish(selected)
    }

    private fun publish(controller: MediaController?) {
        val metadata = controller?.metadata
        val playback = controller?.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        _state.value = MusicPlayback(
            title = title,
            artist = artist,
            playing = playback?.state == PlaybackState.STATE_PLAYING,
            available = controller != null,
        )
    }

    fun playPause() {
        val c = active ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }
    fun next() { active?.transportControls?.skipToNext() }
    fun previous() { active?.transportControls?.skipToPrevious() }
    fun volumeUp(context: Context) {
        (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
            ?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
    }
    fun volumeDown(context: Context) {
        (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
            ?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    }
}
