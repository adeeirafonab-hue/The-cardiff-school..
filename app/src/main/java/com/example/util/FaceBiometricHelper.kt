package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.util.Log
import com.example.R
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

data class FaceVerificationResult(
    val signature: String,
    val confidence: Double,
    val matched: Boolean,
    val message: String
)

object FaceBiometricHelper {

    fun extractSignature(face: Face): String? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position ?: return null
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position ?: return null
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return null

        val eyeDist = hypot((rightEye.x - leftEye.x).toDouble(), (rightEye.y - leftEye.y).toDouble())
        if (eyeDist < 12.0) return null

        val noseToMouth = hypot(
            ((mouthBottom.x - nose.x)).toDouble(),
            ((mouthBottom.y - nose.y)).toDouble()
        )
        val mouthWidth = hypot(
            (mouthRight.x - mouthLeft.x).toDouble(),
            (mouthRight.y - mouthLeft.y).toDouble()
        )
        val leftEyeToNose = hypot((nose.x - leftEye.x).toDouble(), (nose.y - leftEye.y).toDouble())
        val rightEyeToNose = hypot((nose.x - rightEye.x).toDouble(), (nose.y - rightEye.y).toDouble())
        val eyeCenterY = (leftEye.y + rightEye.y) / 2.0
        val eyeToNoseVertical = abs(nose.y - eyeCenterY)

        val r1 = noseToMouth / eyeDist
        val r2 = mouthWidth / eyeDist
        val r3 = leftEyeToNose / eyeDist
        val r4 = rightEyeToNose / eyeDist
        val r5 = eyeToNoseVertical / eyeDist

        return String.format(Locale.US, "%.3f,%.3f,%.3f,%.3f,%.3f", r1, r2, r3, r4, r5)
    }

    fun compareSignatures(lockedSignature: String, liveSignature: String): FaceVerificationResult {
        val a = lockedSignature.split(",").mapNotNull { it.toDoubleOrNull() }
        val b = liveSignature.split(",").mapNotNull { it.toDoubleOrNull() }
        if (a.size != 5 || b.size != 5) {
            return FaceVerificationResult(
                signature = liveSignature,
                confidence = 0.0,
                matched = false,
                message = "Reference facial signature invalid."
            )
        }
        val avgDiff = a.zip(b).sumOf { (x, y) -> abs(x - y) } / 5.0
        val confidence = (1.0 - (avgDiff / 0.45)).coerceIn(0.0, 1.0)
        val matched = avgDiff <= 0.19
        return FaceVerificationResult(
            signature = liveSignature,
            confidence = confidence,
            matched = matched,
            message = if (matched) {
                "Biometric face matched (${(confidence * 100).toInt()}% confidence)."
            } else {
                "Face mismatch detected (${(confidence * 100).toInt()}%). Check-in rejected."
            }
        )
    }
}

object FeeNotificationHelper {
    private const val CHANNEL_ID = "cardiff_fee_alerts"

    fun postFeeAlertIfPermitted(context: Context, title: String, message: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Cardiff Fee & School Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Automatic alerts for fee payments or dues of ₹3,000 or more"
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(3000, notification)
        } catch (e: SecurityException) {
            Log.w("FeeNotificationHelper", "Notification permission denied", e)
        } catch (e: Exception) {
            Log.w("FeeNotificationHelper", "Failed to post fee alert notification", e)
        }
    }
}
