package pl.trailtracker.ui.components

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/** Stan odtwarzacza ExoPlayer (Media3) widoczny dla Compose. */
@Stable
class PlayerController(val player: ExoPlayer) {
    var isPlaying by mutableStateOf(false)
        internal set
    var positionMs by mutableLongStateOf(0L)
        internal set
    var durationMs by mutableLongStateOf(0L)
        internal set
    var currentUri by mutableStateOf<Uri?>(null)
        internal set
    /** Komunikat błędu odtwarzania (np. nieobsługiwany kodek). */
    var error by mutableStateOf<String?>(null)
        internal set

    fun load(uri: Uri, autoPlay: Boolean = false) {
        if (currentUri == uri) {
            if (autoPlay) player.play()
            return
        }
        currentUri = uri
        error = null
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = autoPlay
    }

    /** Odtwórz/pauza; dla innego pliku – wczytaj i odtwarzaj od początku. */
    fun toggle(uri: Uri) {
        if (currentUri != uri) {
            load(uri, autoPlay = true)
            return
        }
        if (player.isPlaying) player.pause() else {
            if (player.playbackState == Player.STATE_IDLE) { error = null; player.prepare() }
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            player.play()
        }
    }

    fun seekBy(deltaMs: Long) {
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0, player.duration.coerceAtLeast(0)))
    }

    fun seekTo(ms: Long) = player.seekTo(ms)

    fun stop() {
        player.stop()
        player.clearMediaItems()
        currentUri = null
        error = null
        isPlaying = false
        positionMs = 0
    }
}

/**
 * Dekodery emulatora („goldfish”) potrafią zgłaszać błąd w trakcie odtwarzania H.264,
 * więc przesuwamy je na koniec listy – wtedy używany jest dekoder programowy.
 * Na prawdziwym telefonie kolejność się nie zmienia.
 */
@OptIn(UnstableApi::class)
private val EmulatorSafeCodecSelector = MediaCodecSelector { mimeType, secure, tunneling ->
    MediaCodecUtil.getDecoderInfos(mimeType, secure, tunneling).sortedBy { it.name.contains("goldfish") }
}

@OptIn(UnstableApi::class)
@Composable
fun rememberPlayerController(): PlayerController {
    val context = LocalContext.current
    val controller = remember {
        val renderers = DefaultRenderersFactory(context)
            .setMediaCodecSelector(EmulatorSafeCodecSelector)
            .setEnableDecoderFallback(true)
        PlayerController(ExoPlayer.Builder(context, renderers).build())
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                controller.isPlaying = isPlaying
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                controller.durationMs = controller.player.duration.coerceAtLeast(0)
            }
            override fun onPlayerError(error: PlaybackException) {
                controller.error = "Nie można odtworzyć pliku (${error.errorCodeName})"
            }
        }
        controller.player.addListener(listener)
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) controller.player.pause() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            controller.player.removeListener(listener)
            controller.player.release()
        }
    }
    // odświeżanie pozycji paska postępu
    LaunchedEffect(controller) {
        while (true) {
            controller.positionMs = controller.player.currentPosition
            if (controller.durationMs == 0L) controller.durationMs = controller.player.duration.coerceAtLeast(0)
            delay(200)
        }
    }
    return controller
}

/** Powierzchnia wideo bez domyślnych kontrolek – sterujemy własnymi przyciskami z mockupu. */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(controller: PlayerController, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                player = controller.player
            }
        },
        update = { it.player = controller.player },
    )
}
