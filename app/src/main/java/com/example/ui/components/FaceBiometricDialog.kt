package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.util.FaceBiometricHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun FaceBiometricDialog(
    isFirstTimeLock: Boolean,
    lockedSignature: String?,
    onDismiss: () -> Unit,
    onLockSuccess: (signature: String) -> Unit,
    onCheckInVerified: (confidence: Double) -> Unit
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

    var statusText by remember {
        mutableStateOf(
            if (isFirstTimeLock) {
                "First-time biometric setup: align your face inside the frame to lock your reference selfie."
            } else {
                "Daily check-in: align your face inside the frame to verify against your locked reference."
            }
        )
    }
    var detectedSignature by remember { mutableStateOf<String?>(null) }
    var matchConfidence by remember { mutableStateOf<Double?>(null) }
    var isMatched by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Face,
                contentDescription = null,
                tint = DeepNavy,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isFirstTimeLock) "One-Time Biometric Face Lock" else "Live Face-Detection Check-In",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasCameraPermission) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = DeepNavy)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Camera permission is required for live biometric face detection.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                            ) {
                                Text("Grant Camera Permission")
                            }
                        }
                    }
                } else {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    val detector = remember {
                        val opts = FaceDetectorOptions.Builder()
                            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                            .build()
                        FaceDetection.getClient(opts)
                    }

                    DisposableEffect(Unit) {
                        onDispose {
                            detector.close()
                            executor.shutdown()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        val analysis = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                            .also { imageAnalysis ->
                                                imageAnalysis.setAnalyzer(executor) { imageProxy ->
                                                    val mediaImage = imageProxy.image
                                                    if (mediaImage != null) {
                                                        val image = InputImage.fromMediaImage(
                                                            mediaImage,
                                                            imageProxy.imageInfo.rotationDegrees
                                                        )
                                                        detector.process(image)
                                                            .addOnSuccessListener { faces ->
                                                                val face = faces.firstOrNull()
                                                                val sig = face?.let { FaceBiometricHelper.extractSignature(it) }
                                                                if (sig != null) {
                                                                    detectedSignature = sig
                                                                    if (isFirstTimeLock) {
                                                                        isMatched = true
                                                                        matchConfidence = 1.0
                                                                        statusText = "Face landmarks captured! Tap 'Lock Reference Face' to complete setup."
                                                                    } else if (!lockedSignature.isNullOrBlank()) {
                                                                        val res = FaceBiometricHelper.compareSignatures(lockedSignature, sig)
                                                                        isMatched = res.matched
                                                                        matchConfidence = res.confidence
                                                                        statusText = res.message
                                                                    }
                                                                } else if (faces.isEmpty()) {
                                                                    isMatched = false
                                                                    statusText = "No face detected. Position your face clearly in front of the camera."
                                                                } else {
                                                                    isMatched = false
                                                                    statusText = "Hold still — detecting eye, nose, and mouth landmarks..."
                                                                }
                                                            }
                                                            .addOnFailureListener { e ->
                                                                Log.w("FaceBio", "ML Kit analysis error", e)
                                                            }
                                                            .addOnCompleteListener {
                                                                imageProxy.close()
                                                            }
                                                    } else {
                                                        imageProxy.close()
                                                    }
                                                }
                                            }

                                        val selector = when {
                                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                                                CameraSelector.DEFAULT_FRONT_CAMERA
                                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                                                CameraSelector.DEFAULT_BACK_CAMERA
                                            else -> null
                                        }
                                        if (selector != null) {
                                            cameraProvider.unbindAll()
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                selector,
                                                preview,
                                                analysis
                                            )
                                        } else {
                                            cameraError = "No camera hardware available on this device."
                                        }
                                    } catch (e: Exception) {
                                        cameraError = e.localizedMessage ?: "Unable to start camera"
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    cameraError?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isMatched) EmeraldVerified else RoyalGold
                    ),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMatched) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isMatched) EmeraldVerified else RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sig = detectedSignature
                    if (isFirstTimeLock && sig != null) {
                        onLockSuccess(sig)
                        onDismiss()
                    } else if (!isFirstTimeLock && isMatched && matchConfidence != null) {
                        onCheckInVerified(matchConfidence!!)
                        onDismiss()
                    }
                },
                enabled = if (isFirstTimeLock) detectedSignature != null else isMatched,
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                modifier = Modifier.testTag("biometric_confirm_button")
            ) {
                Text(if (isFirstTimeLock) "Lock Reference Face" else "Verify & Check In")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
