package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.QrCodeManager
import com.example.ui.theme.EmeraldIgnition
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceElevated
import java.util.concurrent.Executors

@Composable
fun QrCameraScanner(
    onQrDetected: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "Align your printed Wake Up Call QR code inside the frame"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lastScanTimeMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (hasCameraPermission) {
            val previewView = remember { PreviewView(context) }
            val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

            DisposableEffect(lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val mainExecutor = ContextCompat.getMainExecutor(context)

                val listener = Runnable {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().apply {
                            surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(1280, 720))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            val decoded = decodeImageProxy(imageProxy)
                            imageProxy.close()
                            if (!decoded.isNullOrBlank()) {
                                val now = System.currentTimeMillis()
                                if (now - lastScanTimeMs > 900L) {
                                    lastScanTimeMs = now
                                    mainExecutor.execute {
                                        onQrDetected(decoded)
                                    }
                                }
                            }
                        }

                        cameraProvider.unbindAll()
                        boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                    }
                }

                cameraProviderFuture.addListener(listener, mainExecutor)

                onDispose {
                    try {
                        cameraProviderFuture.get().unbindAll()
                    } catch (_: Exception) {
                    }
                    analysisExecutor.shutdown()
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            ScannerReticleOverlay(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(260.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Camera permission needed",
                    tint = EmeraldIgnition,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Camera Permission Required",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Wake Up Call uses your camera locally to verify your printed morning QR sheet. Nothing is recorded or uploaded.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldIgnition),
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text("GRANT CAMERA ACCESS")
                }
            }
        }

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = ObsidianBlack.copy(alpha = 0.78f)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_scanner_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close scanner",
                        tint = Color.White
                    )
                }
            }

            if (hasCameraPermission) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBlack.copy(alpha = 0.78f)
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier.testTag("toggle_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight",
                            tint = if (torchEnabled) EmeraldIgnition else Color.White
                        )
                    }
                }
            }
        }

        // Bottom guidance pill
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceElevated.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 36.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun ScannerReticleOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scan_line")
    val scanYFraction by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cornerLen = 36.dp.toPx()
        val stroke = 4.dp.toPx()

        // Top-left
        drawLine(EmeraldIgnition, Offset(0f, 0f), Offset(cornerLen, 0f), stroke, StrokeCap.Round)
        drawLine(EmeraldIgnition, Offset(0f, 0f), Offset(0f, cornerLen), stroke, StrokeCap.Round)
        // Top-right
        drawLine(EmeraldIgnition, Offset(w - cornerLen, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
        drawLine(EmeraldIgnition, Offset(w, 0f), Offset(w, cornerLen), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(EmeraldIgnition, Offset(0f, h), Offset(cornerLen, h), stroke, StrokeCap.Round)
        drawLine(EmeraldIgnition, Offset(0f, h - cornerLen), Offset(0f, h), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(EmeraldIgnition, Offset(w - cornerLen, h), Offset(w, h), stroke, StrokeCap.Round)
        drawLine(EmeraldIgnition, Offset(w, h - cornerLen), Offset(w, h), stroke, StrokeCap.Round)

        // Animated laser line
        val y = h * scanYFraction
        drawLine(
            color = EmeraldIgnition.copy(alpha = 0.85f),
            start = Offset(14.dp.toPx(), y),
            end = Offset(w - 14.dp.toPx(), y),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun decodeImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val width = imageProxy.width
    val height = imageProxy.height

    val yBytes = ByteArray(width * height)
    if (pixelStride == 1 && rowStride == width) {
        buffer.get(yBytes)
    } else {
        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val toRead = minOf(rowStride, remaining)
            buffer.get(rowBuffer, 0, toRead)
            for (col in 0 until width) {
                val srcIdx = col * pixelStride
                if (srcIdx < toRead) {
                    yBytes[row * width + col] = rowBuffer[srcIdx]
                }
            }
        }
    }

    // Try standard orientation first, then rotated 90 degrees for portrait-held Galaxy S26
    QrCodeManager.decodeQrFromYuv(yBytes, width, height)?.let { return it }
    val rotated = rotateYuv90(yBytes, width, height)
    return QrCodeManager.decodeQrFromYuv(rotated, height, width)
}

private fun rotateYuv90(src: ByteArray, width: Int, height: Int): ByteArray {
    val dst = ByteArray(src.size)
    var index = 0
    for (x in 0 until width) {
        for (y in height - 1 downTo 0) {
            dst[index++] = src[y * width + x]
        }
    }
    return dst
}
