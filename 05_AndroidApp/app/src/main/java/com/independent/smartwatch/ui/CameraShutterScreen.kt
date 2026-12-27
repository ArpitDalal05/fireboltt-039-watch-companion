package com.independent.smartwatch.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.independent.smartwatch.ui.components.PrimaryPinkButton
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.theme.AppTokens
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun CameraShutterScreen(
    watchTrigger: SharedFlow<Unit>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    var statusText by remember { mutableStateOf("Tap watch shutter or Snap below") }
    var captureAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(watchTrigger) {
        watchTrigger.collect {
            statusText = "Watch shutter triggered!"
            captureAction?.invoke()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Watch Camera Shutter", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                Text(statusText, fontSize = 12.sp, color = AppTokens.TextSecondary)
            }
            SecondaryBoneButton(text = "Close", onClick = onClose)
        }

        if (!hasCameraPerm) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Text("Camera permission is required to use the watch shutter.", color = AppTokens.TextPrimary)
                    PrimaryPinkButton(text = "Grant Camera Permission", onClick = { permLauncher.launch(Manifest.permission.CAMERA) })
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Camera2Preview(
                    onReadyToCapture = { snapFn -> captureAction = snapFn },
                    onPhotoSaved = { msg -> statusText = msg }
                )
            }
            PrimaryPinkButton(
                text = "Take Photo",
                onClick = { captureAction?.invoke() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun Camera2Preview(
    onReadyToCapture: (() -> Unit) -> Unit,
    onPhotoSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val bgThread = remember { HandlerThread("WatchCameraBg").apply { start() } }
    val bgHandler = remember { Handler(bgThread.looper) }
    var cameraDevice by remember { mutableStateOf<CameraDevice?>(null) }
    var captureSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
    var imageReader by remember { mutableStateOf<ImageReader?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { imageReader?.close() }
            runCatching { bgThread.quitSafely() }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        val mgr = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                        val camId = mgr.cameraIdList.firstOrNull { id ->
                            mgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                        } ?: mgr.cameraIdList.firstOrNull() ?: return

                        val reader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 2)
                        imageReader = reader
                        reader.setOnImageAvailableListener({ ir ->
                            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                            val buf = img.planes[0].buffer
                            val bytes = ByteArray(buf.remaining())
                            buf.get(bytes)
                            img.close()
                            saveJpegToGallery(ctx, bytes, onPhotoSaved)
                        }, bgHandler)

                        mgr.openCamera(camId, object : CameraDevice.StateCallback() {
                            override fun onOpened(cam: CameraDevice) {
                                cameraDevice = cam
                                val previewSurface = Surface(st)
                                val targets = listOf(previewSurface, reader.surface)
                                cam.createCaptureSession(targets, object : CameraCaptureSession.StateCallback() {
                                    override fun onConfigured(session: CameraCaptureSession) {
                                        captureSession = session
                                        val req = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                            addTarget(previewSurface)
                                        }.build()
                                        session.setRepeatingRequest(req, null, bgHandler)
                                        onReadyToCapture {
                                            runCatching {
                                                val snap = cam.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                                    addTarget(reader.surface)
                                                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                                }.build()
                                                session.capture(snap, null, bgHandler)
                                            }
                                        }
                                    }
                                    override fun onConfigureFailed(session: CameraCaptureSession) {
                                        onPhotoSaved("Camera preview failed")
                                    }
                                }, bgHandler)
                            }
                            override fun onDisconnected(cam: CameraDevice) { cam.close() }
                            override fun onError(cam: CameraDevice, error: Int) { cam.close() }
                        }, bgHandler)
                    }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun saveJpegToGallery(context: Context, bytes: ByteArray, onResult: (String) -> Unit) {
    val name = "WatchCompanion_${System.currentTimeMillis()}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/WatchCompanion")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        onResult("Photo saved: $name")
    } else {
        onResult("Failed to save photo")
    }
}
