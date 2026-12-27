package com.example.smartcontrols

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

/**
 * Looping HTTPS video player backed by ExoPlayer + TextureView with FIT_CENTER Matrix scaling.
 * Keeps portrait videos fully visible without stretching, clipping, or cutting off edges.
 */
@Composable
fun PortraitFitLoopingVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    playPauseTestTag: String = "video_preview_play_pause",
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var videoWidth by remember { mutableFloatStateOf(0f) }
    var videoHeight by remember { mutableFloatStateOf(0f) }

    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    fun applyFitCenterTransform(view: TextureView, vw: Float, vh: Float) {
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || vw <= 0f || vh <= 0f) return

        val videoAspect = vw / vh
        val viewAspect = viewW / viewH
        val scaleX: Float
        val scaleY: Float
        if (videoAspect > viewAspect) {
            // Video is relatively wider than container: fit width, letterbox top/bottom
            scaleX = 1f
            scaleY = viewAspect / videoAspect
        } else {
            // Video is relatively taller than container: fit height, pillarbox left/right
            scaleX = videoAspect / viewAspect
            scaleY = 1f
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        }
        view.setTransform(matrix)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) hasError = false
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
                    videoWidth = videoSize.width * ratio
                    videoHeight = videoSize.height.toFloat()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                hasError = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val resolvedAspect = remember(videoWidth, videoHeight) {
        if (videoWidth > 0f && videoHeight > 0f) {
            (videoWidth / videoHeight).coerceIn(0.52f, 1.85f)
        } else {
            9f / 16f
        }
    }

    Box(
        modifier = modifier
            .then(
                if (videoWidth > 0f && videoHeight > 0f) {
                    Modifier.aspectRatio(resolvedAspect)
                } else {
                    Modifier.aspectRatio(4f / 5f)
                },
            )
            .background(Color(0xFF14171D))
            .clickable {
                if (hasError) {
                    hasError = false
                    isBuffering = true
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                } else if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                } else {
                    exoPlayer.play()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var surface: Surface? = null

                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            surface?.release()
                            val s = Surface(st)
                            surface = s
                            exoPlayer.setVideoSurface(s)
                            applyFitCenterTransform(this@apply, videoWidth, videoHeight)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            applyFitCenterTransform(this@apply, videoWidth, videoHeight)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            exoPlayer.clearVideoSurface(surface)
                            surface?.release()
                            surface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                    addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                        applyFitCenterTransform(this, videoWidth, videoHeight)
                    }
                }
            },
            update = { tv ->
                applyFitCenterTransform(tv, videoWidth, videoHeight)
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && !hasError) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp),
            )
        } else if (hasError) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Retry video preview",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = "Tap to retry",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(38.dp)
                .clickable {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                .testTag(playPauseTestTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview video" else "Play preview video",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
