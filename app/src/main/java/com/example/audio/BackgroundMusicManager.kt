package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.R

class BackgroundMusicManager(context: Context) {

    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var isForeground: Boolean = true
    private var musicEnabled: Boolean = true
    private var musicVolume: Float = 0.70f

    fun updateSettings(enabled: Boolean, volume: Float) {
        musicEnabled = enabled
        musicVolume = volume.coerceIn(0f, 1f)
        applyPlaybackState()
    }

    fun onAppForeground() {
        isForeground = true
        applyPlaybackState()
    }

    fun onAppBackground() {
        isForeground = false
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Throwable) {
        }
    }

    private fun applyPlaybackState() {
        if (!musicEnabled || !isForeground || musicVolume <= 0.01f) {
            try {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                }
            } catch (_: Throwable) {
            }
            return
        }

        try {
            val player = mediaPlayer ?: createPlayer().also { mediaPlayer = it } ?: return
            val vol = (musicVolume * 0.85f).coerceIn(0f, 1f)
            player.setVolume(vol, vol)
            if (!player.isPlaying) {
                player.start()
            }
        } catch (_: Throwable) {
        }
    }

    private fun createPlayer(): MediaPlayer? {
        var player: MediaPlayer? = null
        return try {
            val afd = appContext.resources.openRawResourceFd(R.raw.vector_of_the_vanguard)
                ?: return null
            afd.use { descriptor ->
                player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(
                        descriptor.fileDescriptor,
                        descriptor.startOffset,
                        descriptor.length
                    )
                    isLooping = true
                    prepare()
                }
                player
            }
        } catch (_: Throwable) {
            try {
                player?.release()
            } catch (_: Throwable) {
            }
            null
        }
    }

    fun release() {
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
    }
}
