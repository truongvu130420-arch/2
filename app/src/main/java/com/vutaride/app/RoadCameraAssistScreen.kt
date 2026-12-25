package com.vutaride.app

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors

/** Live camera + on-device OCR. OCR output is deliberately advisory, not legal sign classification. */
@ExperimentalGetImage
@Composable
fun RoadCameraAssistScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val recognized = remember { mutableStateOf("Đang chờ hình ảnh…") }
    val cameraError = remember { mutableStateOf("") }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null) { proxy.close(); return@setAnalyzer }
                    val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                    recognizer.process(image)
                        .addOnSuccessListener { result ->
                            val text = result.text.trim()
                            if (text.isNotBlank()) recognized.value = text.take(700)
                        }
                        .addOnFailureListener { cameraError.value = "Không đọc được chữ trong khung hình" }
                        .addOnCompleteListener { proxy.close() }
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (e: Exception) {
                cameraError.value = "Không khởi động được camera: ${e.message ?: "lỗi thiết bị"}"
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (_: Exception) { }
            try { recognizer.close() } catch (_: Exception) { }
            executor.shutdown()
        }
    }

    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("CAMERA HỖ TRỢ GIAO THÔNG", color = Color.White, fontSize = 17.sp)
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().height(260.dp))
        Text("Văn bản đọc được (OCR)", color = Color(0xFFE7C98E), fontSize = 13.sp)
        Surface(color = Color(0xFF202A30), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(recognized.value, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
        }
        if (cameraError.value.isNotBlank()) Text(cameraError.value, color = Color(0xFFFFC857), fontSize = 11.sp)
        Text("OCR có thể đọc sai chữ/số và không xác định chắc chắn loại biển báo. Chưa có mô hình thị giác chuyên dụng để xác nhận biển tốc độ hoặc phân loại đèn đỏ, vàng, xanh. Không nhìn màn hình khi đang lái xe.", color = Color(0xFFFFC857), fontSize = 10.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = onClose) { Text("ĐÓNG CAMERA") }
        }
    }
}
