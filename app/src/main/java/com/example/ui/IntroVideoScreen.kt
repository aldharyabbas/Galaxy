package com.example.ui

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.SpaceVoid
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun IntroVideoScreen(
    onIntroFinished: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFinish by rememberUpdatedState(onIntroFinished)

    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var isPrepared by remember { mutableStateOf(false) }
    var hasFinished by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    val finishIntro: () -> Unit = remember {
        {
            if (!hasFinished) {
                hasFinished = true
                try {
                    if (mediaPlayerRef?.isPlaying == true) {
                        mediaPlayerRef?.stop()
                    }
                } catch (_: Throwable) {
                }
                currentOnFinish()
            }
        }
    }

    BackHandler {
        finishIntro()
    }

    LaunchedEffect(isMuted, isPrepared) {
        try {
            val vol = if (isMuted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    LaunchedEffect(isPrepared) {
        while (isPrepared && !hasFinished) {
            try {
                val player = mediaPlayerRef
                if (player != null && player.duration > 0) {
                    playbackProgress = (player.currentPosition.toFloat() / player.duration.toFloat())
                        .coerceIn(0f, 1f)
                }
            } catch (_: Throwable) {
            }
            delay(50L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val player = mediaPlayerRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    try {
                        if (player.isPlaying) {
                            player.pause()
                        }
                    } catch (_: Throwable) {
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    try {
                        if (isPrepared && !hasFinished && !player.isPlaying) {
                            player.start()
                        }
                    } catch (_: Throwable) {
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    val textureView = this
                    var activePlayer: MediaPlayer? = null
                    var activeSurface: Surface? = null
                    var videoWidth = 0
                    var videoHeight = 0

                    fun applyVideoScaleMatrix(viewW: Int, viewH: Int) {
                        if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
                        val vw = viewW.toFloat()
                        val vh = viewH.toFloat()
                        val vidW = videoWidth.toFloat()
                        val vidH = videoHeight.toFloat()

                        val viewAspect = vw / vh
                        val videoAspect = vidW / vidH
                        // Use edge-to-edge crop on phone aspect ratios, proportional fit on wider screens
                        val scale = if (abs(viewAspect - videoAspect) < 0.25f) {
                            maxOf(vw / vidW, vh / vidH)
                        } else {
                            minOf(vw / vidW, vh / vidH)
                        }
                        val scaledW = vidW * scale
                        val scaledH = vidH * scale
                        val matrix = Matrix().apply {
                            setScale(scaledW / vw, scaledH / vh)
                            postTranslate((vw - scaledW) * 0.5f, (vh - scaledH) * 0.5f)
                        }
                        textureView.setTransform(matrix)
                    }

                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            if (hasFinished) return
                            val surface = Surface(surfaceTexture)
                            activeSurface = surface
                            var player: MediaPlayer? = null
                            try {
                                val afd = context.resources.openRawResourceFd(R.raw.intro_video)
                                if (afd == null) {
                                    finishIntro()
                                    return
                                }
                                player = MediaPlayer().apply {
                                    setAudioAttributes(
                                        AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_GAME)
                                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                            .build()
                                    )
                                    setSurface(surface)
                                    afd.use { descriptor ->
                                        setDataSource(
                                            descriptor.fileDescriptor,
                                            descriptor.startOffset,
                                            descriptor.length
                                        )
                                    }
                                    isLooping = false
                                    setOnVideoSizeChangedListener { _, w, h ->
                                        videoWidth = w
                                        videoHeight = h
                                        applyVideoScaleMatrix(textureView.width, textureView.height)
                                    }
                                    setOnPreparedListener { mp ->
                                        if (hasFinished) return@setOnPreparedListener
                                        videoWidth = mp.videoWidth
                                        videoHeight = mp.videoHeight
                                        applyVideoScaleMatrix(textureView.width, textureView.height)
                                        val vol = if (isMuted) 0f else 1f
                                        mp.setVolume(vol, vol)
                                        isPrepared = true
                                        mp.start()
                                    }
                                    setOnCompletionListener {
                                        finishIntro()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        finishIntro()
                                        true
                                    }
                                    prepareAsync()
                                }
                                activePlayer = player
                                mediaPlayerRef = player
                            } catch (_: Throwable) {
                                try {
                                    player?.release()
                                } catch (_: Throwable) {
                                }
                                finishIntro()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            applyVideoScaleMatrix(width, height)
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            isPrepared = false
                            try {
                                activePlayer?.stop()
                            } catch (_: Throwable) {
                            }
                            try {
                                activePlayer?.release()
                            } catch (_: Throwable) {
                            }
                            activePlayer = null
                            mediaPlayerRef = null
                            try {
                                activeSurface?.release()
                            } catch (_: Throwable) {
                            }
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                }
            }
        )

        // Subtle top & bottom gradient scrims so HUD controls stay readable over bright explosions
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(SpaceVoid.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, SpaceVoid.copy(alpha = 0.75f))
                    )
                )
        )

        // Top controls: Sound mute toggle + Skip button
        AnimatedVisibility(
            visible = !hasFinished,
            enter = fadeIn(),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SpaceSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("intro_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(R.string.enable_sfx),
                            tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else ElectricCyan
                        )
                    }
                }

                val skipCd = stringResource(R.string.skip_intro_cd)
                Surface(
                    onClick = finishIntro,
                    shape = RoundedCornerShape(50),
                    color = SpaceSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = skipCd }
                        .testTag("skip_intro_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.skip_intro),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SolarGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = null,
                            tint = SolarGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Bottom subtle playback progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .align(Alignment.BottomCenter)
        ) {
            LinearProgressIndicator(
                progress = { playbackProgress },
                color = ElectricCyan,
                trackColor = SpaceSurfaceElevated.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}
