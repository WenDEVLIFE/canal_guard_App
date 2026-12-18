package com.wendev.canalguard.features.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Camera as CameraX
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.components.CanalGuardBackButton
import com.wendev.canalguard.ui.components.CanalGuardCameraModeBanner
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardFramingHint
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardShutter
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.CanalGuardTorchToggle
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.linear.Camera
import io.github.wolfeleo2.solaricons.linear.InfoCircle
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Composable
public fun CameraScreen(
    onCancel: () -> Unit,
    onPhotoCaptured: (String) -> Unit,
    modifier: Modifier = Modifier,
    mode: DetectionMode = DetectionMode.Damage,
    captureEnabled: Boolean = true,
    captureDisabledHint: String? = null,
    selectionOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val openSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    var permissionState by rememberSaveable(stateSaver = cameraPermissionStateSaver) {
        mutableStateOf(
            CameraPermissionState(
                hasCameraPermission = isCameraPermissionGranted(context),
            ),
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionState = permissionState.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        if (permissionState.shouldRequestPermission) {
            permissionState = permissionState.onRequestStarted()
            runCatching { permissionLauncher.launch(Manifest.permission.CAMERA) }
                .onFailure { permissionState = permissionState.onRequestLaunchFailed() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = permissionState.onResume(isCameraPermissionGranted(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (permissionState.stage) {
        CameraPermissionStage.Capture -> CameraCaptureContent(
            onCancel = onCancel,
            onPhotoCaptured = onPhotoCaptured,
            modifier = modifier,
            mode = mode,
            captureEnabled = captureEnabled,
            captureDisabledHint = captureDisabledHint,
            selectionOverlay = selectionOverlay,
        )
        CameraPermissionStage.PermissionDenied -> CameraPermissionContent(
            onCancel = onCancel,
            onOpenSettings = openSettings,
            modifier = modifier,
        )
        CameraPermissionStage.Loading -> CameraLoadingContent(
            onCancel = onCancel,
            modifier = modifier,
        )
    }
}

private val cameraPermissionStateSaver: Saver<CameraPermissionState, Any> = listSaver(
    save = {
        listOf(
            it.hasCameraPermission,
            it.hasRequestedPermission,
            it.permissionDenied,
        )
    },
    restore = { saved ->
        CameraPermissionState(
            hasCameraPermission = saved[0],
            hasRequestedPermission = saved[1],
            permissionDenied = saved[2],
        )
    },
)

@Composable
private fun CameraCaptureContent(
    onCancel: () -> Unit,
    onPhotoCaptured: (String) -> Unit,
    modifier: Modifier = Modifier,
    mode: DetectionMode = DetectionMode.Damage,
    captureEnabled: Boolean = true,
    captureDisabledHint: String? = null,
    selectionOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val compositionActive = remember { AtomicBoolean(true) }
    val previewDescription = stringResource(R.string.camera_preview_description)
    val framingHint = stringResource(R.string.camera_framing_hint)
    val captureFailedText = stringResource(R.string.camera_capture_failed)
    val photoCapturedText = stringResource(R.string.camera_photo_captured)
    val colors = MaterialTheme.canalGuardColors

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundCamera by remember { mutableStateOf<CameraX?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var retryKey by remember { mutableIntStateOf(0) }
    var cameraReady by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var capturedPath by remember { mutableStateOf<String?>(null) }
    var inlineHint by remember { mutableStateOf<String?>(null) }
    var inlineHintKey by remember { mutableIntStateOf(0) }

    val showHint: (String?) -> Unit = { text ->
        inlineHint = text
        inlineHintKey += 1
    }

    DisposableEffect(Unit) {
        compositionActive.set(true)
        onDispose { compositionActive.set(false) }
    }

    DisposableEffect(previewView, lifecycleOwner, retryKey) {
        val view = previewView
        if (view == null) {
            onDispose {}
        } else {
            val active = AtomicBoolean(true)
            var provider: ProcessCameraProvider? = null
            cameraError = false
            cameraReady = false
            hasFlashUnit = false
            torchOn = false
            boundCamera = null
            imageCapture = null

            val future = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
            if (future == null) {
                cameraError = true
            } else {
                future.addListener(
                    {
                        if (!active.get()) return@addListener
                        try {
                            val cameraProvider = future.get()
                            provider = cameraProvider
                            val preview = CameraXPreview.Builder().build().apply {
                                setSurfaceProvider(view.surfaceProvider)
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            cameraProvider.unbindAll()
                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture,
                            )
                            boundCamera = camera
                            imageCapture = capture
                            hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                            cameraReady = true
                        } catch (_: Exception) {
                            boundCamera = null
                            imageCapture = null
                            hasFlashUnit = false
                            torchOn = false
                            cameraReady = false
                            cameraError = true
                            runCatching { provider?.unbindAll() }
                        }
                    },
                    mainExecutor,
                )
            }

            onDispose {
                active.set(false)
                boundCamera = null
                imageCapture = null
                hasFlashUnit = false
                torchOn = false
                cameraReady = false
                runCatching { provider?.unbindAll() }
            }
        }
    }

    LaunchedEffect(inlineHint, inlineHintKey) {
        val currentHint = inlineHint
        if (currentHint != null && currentHint != photoCapturedText) {
            delay(2_000)
            if (inlineHint == currentHint) {
                inlineHint = null
            }
        }
    }

    LaunchedEffect(capturedPath) {
        val path = capturedPath ?: return@LaunchedEffect
        delay(700)
        onPhotoCaptured(path)
    }

    val toggleTorch: () -> Unit = {
        val activeCamera = boundCamera
        if (activeCamera != null && hasFlashUnit) {
            val nextTorch = !torchOn
            val future = runCatching {
                activeCamera.cameraControl.enableTorch(nextTorch)
            }.getOrNull()
            if (future == null) {
                torchOn = false
            } else {
                torchOn = nextTorch
                future.addListener(
                    {
                        if (!compositionActive.get()) return@addListener
                        val succeeded = runCatching { future.get() }.isSuccess
                        if (!succeeded) {
                            torchOn = false
                        }
                    },
                    mainExecutor,
                )
            }
        }
    }

    val capture: () -> Unit = {
        val captureUseCase = imageCapture
        if (captureEnabled && captureUseCase != null && !isCapturing && !cameraError && capturedPath == null) {
            isCapturing = true
            showHint(null)
            val started = runCatching {
                val photoFile = File(context.cacheDir, "canalguard_capture_${System.currentTimeMillis()}.jpg")
                photoFile.parentFile?.mkdirs()
                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                captureUseCase.takePicture(
                    outputOptions,
                    mainExecutor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            if (!compositionActive.get()) return
                            isCapturing = false
                            capturedPath = photoFile.absolutePath
                            showHint(photoCapturedText)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            if (!compositionActive.get()) return
                            isCapturing = false
                            runCatching { photoFile.delete() }
                            showHint(captureFailedText)
                        }
                    },
                )
            }
            if (started.isFailure) {
                isCapturing = false
                showHint(captureFailedText)
            }
        }
    }

    val onRetry: () -> Unit = {
        cameraError = false
        cameraReady = false
        hasFlashUnit = false
        torchOn = false
        boundCamera = null
        imageCapture = null
        retryKey += 1
    }

    val effectiveHint = inlineHint ?: if (!captureEnabled && captureDisabledHint != null) {
        captureDisabledHint
    } else {
        framingHint
    }

    if (cameraError) {
        CameraUnavailableContent(
            onCancel = onCancel,
            onRetry = onRetry,
            modifier = modifier,
        )
    } else {
        CameraPreviewContent(
            mode = mode,
            inlineHint = effectiveHint,
            torchOn = torchOn,
            showTorch = hasFlashUnit,
            shutterEnabled = captureEnabled && cameraReady && !isCapturing && capturedPath == null,
            onCancel = onCancel,
            onToggleTorch = toggleTorch,
            onCapture = capture,
            modifier = modifier,
            selectionOverlay = selectionOverlay,
            preview = {
                AndroidView(
                    factory = { viewContext ->
                        PreviewView(viewContext).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }.also { view -> previewView = view }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = previewDescription },
                    update = { view ->
                        view.contentDescription = previewDescription
                    },
                    onRelease = {
                        previewView = null
                    },
                )
                if (!cameraReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                        ) {
                            CircularProgressIndicator(color = colors.surface)
                            CanalGuardMetaText(
                                text = stringResource(R.string.camera_loading),
                                color = colors.surface,
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun CameraPreviewContent(
    inlineHint: String,
    torchOn: Boolean,
    showTorch: Boolean,
    shutterEnabled: Boolean,
    onCancel: () -> Unit,
    onToggleTorch: () -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
    mode: DetectionMode = DetectionMode.Damage,
    selectionOverlay: (@Composable BoxScope.() -> Unit)? = null,
    preview: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.canalGuardColors
    Box(modifier.fillMaxSize().background(colors.ink)) {
        preview()
        CanalGuardCameraModeBanner(
            mode = mode,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    start = CanalGuardSpacing.md,
                    end = CanalGuardSpacing.md,
                    top = CanalGuardSpacing.xxl,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.paper.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center,
            ) {
                CanalGuardBackButton(
                    onClick = onCancel,
                    contentDescription = stringResource(R.string.camera_cancel),
                )
            }
            if (showTorch) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.paper.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CanalGuardTorchToggle(
                        torchOn = torchOn,
                        onToggle = onToggleTorch,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = CanalGuardSpacing.md,
                    end = CanalGuardSpacing.md,
                    bottom = CanalGuardSpacing.lg,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            CanalGuardFramingHint(text = inlineHint)
            CanalGuardShutter(
                onClick = onCapture,
                enabled = shutterEnabled,
            )
        }
        selectionOverlay?.invoke(this)
    }
}

@Composable
private fun CameraPermissionContent(
    onCancel: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize().background(colors.paper)) {
        CanalGuardTopAppBar(
            title = "Scan canal",
            onBack = onCancel,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(CanalGuardSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            CanalGuardEmptyState(
                icon = SolarIcons.Linear.Camera,
                title = stringResource(R.string.camera_permission_title),
                message = stringResource(R.string.camera_permission_message),
                actionText = stringResource(R.string.camera_open_settings),
                onAction = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CameraLoadingContent(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize().background(colors.paper)) {
        CanalGuardTopAppBar(
            title = "Scan canal",
            onBack = onCancel,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(CanalGuardSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            ) {
                CircularProgressIndicator(color = colors.waterInk)
                CanalGuardMetaText(
                    text = stringResource(R.string.camera_loading),
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun CameraUnavailableContent(
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize().background(colors.paper)) {
        CanalGuardTopAppBar(
            title = "Scan canal",
            onBack = onCancel,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(CanalGuardSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            CanalGuardEmptyState(
                icon = SolarIcons.Linear.InfoCircle,
                title = stringResource(R.string.camera_unavailable_title),
                message = stringResource(R.string.camera_unavailable_message),
                actionText = stringResource(R.string.camera_retry),
                onAction = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun isCameraPermissionGranted(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

@Preview(name = "Camera", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CameraScreenPreview() {
    PreviewSurface {
        val colors = MaterialTheme.canalGuardColors
        CameraPreviewContent(
            inlineHint = stringResource(R.string.camera_framing_hint),
            torchOn = false,
            showTorch = true,
            shutterEnabled = true,
            onCancel = {},
            onToggleTorch = {},
            onCapture = {},
            preview = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.inkMuted),
                )
            },
        )
    }
}

@Preview(name = "Camera – permission denied", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CameraPermissionPreview() {
    PreviewSurface {
        CameraPermissionContent(
            onCancel = {},
            onOpenSettings = {},
        )
    }
}
