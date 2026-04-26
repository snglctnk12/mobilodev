package com.example.mobilodev
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var viewFinder: PreviewView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main) // Burası kırmızıysa üst menüden Build > Clean yap

        viewFinder = findViewById(R.id.viewFinder)
        tts = TextToSpeech(this, this)

        // Kamera izni var mı kontrol et, yoksa iste
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 10)
        }

        // Butona basınca rengi analiz et
        findViewById<Button>(R.id.btnAnalyze).setOnClickListener {
            analyzeAndSpeak()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            } catch (e: Exception) { }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyzeAndSpeak() {
        val bitmap = viewFinder.bitmap ?: return
        val centerX = bitmap.width / 2
        val centerY = bitmap.height / 2
        val pixel = bitmap.getPixel(centerX, centerY)

        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)

        val colorName = when {
            // Temel Renkler
            r > 200 && g > 200 && b > 200 -> "Beyaz"
            r < 50 && g < 50 && b < 50 -> "Siyah"

            // Ana Renkler
            r > 150 && g < 100 && b < 100 -> "Kırmızı"
            g > 150 && r < 120 && b < 120 -> "Yeşil"
            b > 150 && r < 120 && g < 120 -> "Mavi"

            // Ara Renkler (Senin istediklerin)
            r > 180 && g > 180 && b < 100 -> "Sarı"
            r > 180 && g > 100 && b < 50 -> "Turuncu"

            // Pembe: Kırmızı yüksek, mavi orta-yüksek, yeşil düşük
            r > 200 && g < 150 && b > 150 -> "Pembe"

            // Mor: Kırmızı ve Mavi yüksek, yeşil düşük
            r > 100 && g < 100 && b > 150 -> "Mor"

            // Kahverengi: Kırmızı orta, yeşil ve mavi daha düşük
            r > 100 && r < 180 && g < 100 && b < 80 -> "Kahverengi"

            // Gri: Üçü de birbirine yakın ama orta seviyelerde
            Math.abs(r - g) < 20 && Math.abs(g - b) < 20 && r > 100 && r < 200 -> "Gri"

            // Lacivert: Sadece mavi orta seviyede, diğerleri çok düşük
            r < 80 && g < 80 && b > 100 && b < 180 -> "Lacivert"
            else -> "tanımlanamadı"
        }

        tts.speak("Bu renk $colorName", TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("tr", "TR") // Türkçe konuş
        }
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        baseContext, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
}