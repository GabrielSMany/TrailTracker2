package pl.trailtracker.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.PulsingDot
import pl.trailtracker.ui.components.RoundIconButton
import pl.trailtracker.ui.theme.Ember
import pl.trailtracker.util.coordLabel
import pl.trailtracker.util.mmss
import kotlin.math.roundToInt

private enum class CaptureMode(val label: String) { PHOTO("Zdjęcie"), VIDEO("Wideo"), PANORAMA("Panorama"), AUDIO("Audio") }

@Composable
fun CameraScreen(
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemories: () -> Unit,
    viewModel: CameraViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasCamera = result[Manifest.permission.CAMERA] == true
    }
    LaunchedEffect(Unit) {
        if (!hasCamera) launcher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    if (!hasCamera) {
        Box(Modifier.fillMaxSize().background(Color(0xFF1B3A2F)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Text("Aby robić zdjęcia i filmy, zezwól na dostęp do aparatu.", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { launcher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) }) {
                    Text("Zezwól")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onBack) { Text("Wróć") }
            }
        }
        return
    }
    CameraContent(viewModel, onBack, onOpenAudio, onOpenMemories)
}

@Composable
private fun CameraContent(
    viewModel: CameraViewModel,
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemories: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(if (viewModel.initialMode == "video") CaptureMode.VIDEO else CaptureMode.PHOTO) }
    var flashOn by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var shutterFlash by remember { mutableStateOf(false) }

    val controller = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        }
    }
    DisposableEffect(lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            recording?.stop()
            controller.unbind()
        }
    }
    // tryb aparatu → przypadki użycia CameraX
    LaunchedEffect(mode, state.settings.hdVideo) {
        controller.setEnabledUseCases(
            if (mode == CaptureMode.VIDEO) CameraController.VIDEO_CAPTURE else CameraController.IMAGE_CAPTURE
        )
        controller.videoCaptureQualitySelector =
            QualitySelector.from(if (state.settings.hdVideo) Quality.FHD else Quality.SD, androidx.camera.video.FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))
    }
    LaunchedEffect(flashOn) {
        controller.imageCaptureFlashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        controller.enableTorch(flashOn && mode == CaptureMode.VIDEO)
    }
    LaunchedEffect(shutterFlash) {
        if (shutterFlash) { delay(120); shutterFlash = false }
    }

    fun takePhoto(panorama: Boolean) {
        val file = viewModel.newFile(MemoryType.PHOTO)
        shutterFlash = true
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    viewModel.save(MemoryType.PHOTO, file, panorama = panorama)
                    Toast.makeText(context, if (panorama) "Zapisano panoramę" else "Zapisano zdjęcie", Toast.LENGTH_SHORT).show()
                }
                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(context, "Błąd aparatu: ${exception.message}", Toast.LENGTH_LONG).show()
                }
            },
        )
    }

    fun toggleRecording() {
        val active = recording
        if (active != null) {
            active.stop()
            recording = null
            return
        }
        val file = viewModel.newFile(MemoryType.VIDEO)
        val audioOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        elapsed = 0
        recording = controller.startRecording(
            FileOutputOptions.Builder(file).build(),
            AudioConfig.create(audioOk),
            ContextCompat.getMainExecutor(context),
        ) { event ->
            // czas nagrania raportowany przez CameraX
            elapsed = event.recordingStats.recordedDurationNanos / 1_000_000
            if (event is VideoRecordEvent.Finalize) {
                if (!event.hasError() || event.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE) {
                    viewModel.save(MemoryType.VIDEO, file, durationMs = event.recordingStats.recordedDurationNanos / 1_000_000)
                    Toast.makeText(context, "Zapisano film", Toast.LENGTH_SHORT).show()
                } else {
                    file.delete()
                    Toast.makeText(context, "Nie udało się nagrać filmu (${event.error})", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx -> PreviewView(ctx).apply { this.controller = controller; scaleType = PreviewView.ScaleType.FILL_CENTER } },
            modifier = Modifier.fillMaxSize(),
        )
        // ramka panoramy
        if (mode == CaptureMode.PANORAMA) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(200.dp)
                    .border(2.dp, Color.White.copy(alpha = 0.8f))
            )
        }
        val flashAlpha by animateFloatAsState(if (shutterFlash) 0.8f else 0f, label = "shutter")
        Box(Modifier.fillMaxSize().alpha(flashAlpha).background(Color.White))

        // górny pasek
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Wstecz", onBack, container = Color(0x66000000), tint = Color.White)
            Spacer(Modifier.width(12.dp))
            if (recording != null) {
                PulsingDot(Ember)
                Spacer(Modifier.width(6.dp))
            }
            Text(mmss(elapsed), color = Color.White, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            RoundIconButton(
                if (flashOn) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                "Lampa błyskowa", { flashOn = !flashOn },
                container = Color(0x66000000), tint = Color.White,
            )
        }

        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)) {
            // nakładka lokalizacji (geotag)
            val c = state.capture
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC0E1A14))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Place, null, tint = Color.White)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(c.placeName, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        c.location?.let { loc ->
                            coordLabel(loc.lat, loc.lon) + (loc.altitude ?: c.milestone?.elevationM?.toDouble())?.let { " · ${it.roundToInt()} m" }.orEmpty()
                        } ?: "Brak sygnału GPS",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                CaptureMode.entries.forEach { m ->
                    val selected = m == mode
                    Text(
                        m.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Ember else Color(0x55000000))
                            .clickable(enabled = recording == null) {
                                if (m == CaptureMode.AUDIO) onOpenAudio() else mode = m
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // ostatnia miniatura → Wspomnienia
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF3F6E3F))
                        .clickable(onClick = onOpenMemories),
                    contentAlignment = Alignment.Center,
                ) {
                    val model = state.lastThumbnail?.let { viewModel.thumbnailModel(it) }
                    if (model != null) AsyncImage(model, "Ostatnie wspomnienie", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.Outlined.Image, null, tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                // migawka
                val isRec = recording != null
                val inner by animateDpAsState(if (isRec) 28.dp else 58.dp, label = "shutterInner")
                Box(
                    Modifier
                        .size(76.dp)
                        .border(4.dp, Color.White, CircleShape)
                        .clip(CircleShape)
                        .clickable {
                            when (mode) {
                                CaptureMode.PHOTO -> takePhoto(false)
                                CaptureMode.PANORAMA -> takePhoto(true)
                                CaptureMode.VIDEO -> toggleRecording()
                                CaptureMode.AUDIO -> onOpenAudio()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(inner)
                            .clip(if (isRec) RoundedCornerShape(6.dp) else CircleShape)
                            .background(if (mode == CaptureMode.VIDEO) Color(0xFFE5483B) else Color.White)
                    )
                }
                Spacer(Modifier.weight(1f))
                RoundIconButton(
                    Icons.Outlined.Cameraswitch, "Przełącz aparat",
                    {
                        if (recording == null) {
                            controller.cameraSelector =
                                if (controller.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) CameraSelector.DEFAULT_FRONT_CAMERA
                                else CameraSelector.DEFAULT_BACK_CAMERA
                        }
                    },
                    container = Color(0x66000000), tint = Color.White, size = 48.dp,
                )
            }
        }
    }
}
