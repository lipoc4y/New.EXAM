package com.example.ujianscan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScannerActivity : BaseActivity() {

    companion object {
        const val EXTRA_RESULT = "scan_result"
    }

    private lateinit var previewView: PreviewView
    private lateinit var executor: ExecutorService
    private val scanner = BarcodeScanning.getClient()
    private val done = AtomicBoolean(false)
    private lateinit var btnFlash: ImageButton
    private var camera: Camera? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashOn = false

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else {
                Toast.makeText(this, "Izin kamera diperlukan untuk scan barcode.", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scanner)
        previewView = findViewById(R.id.previewView)
        executor = Executors.newSingleThreadExecutor()
        btnFlash = findViewById(R.id.btnFlash)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        btnFlash.setOnClickListener { toggleFlash() }
        findViewById<ImageButton>(R.id.btnFlip).setOnClickListener { switchCamera() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) startCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { proxy ->
                val media = proxy.image
                if (media == null || done.get()) {
                    proxy.close(); return@setAnalyzer
                }
                val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                scanner.process(image)
                    .addOnSuccessListener { codes ->
                        val value = codes.firstNotNullOfOrNull { it.rawValue }
                        if (value != null && done.compareAndSet(false, true)) {
                            setResult(RESULT_OK, Intent().putExtra(EXTRA_RESULT, value))
                            finish()
                        }
                    }
                    .addOnCompleteListener { proxy.close() }
            }

            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            if (!provider.hasCamera(selector)) {
                Toast.makeText(this, "Kamera tidak tersedia.", Toast.LENGTH_SHORT).show()
                lensFacing = CameraSelector.LENS_FACING_BACK
                return@addListener
            }

            provider.unbindAll()
            camera = provider.bindToLifecycle(this, selector, preview, analysis)

            // Senter hanya tampil jika kamera punya lampu (kamera depan biasanya tidak)
            flashOn = false
            updateFlashIcon()
            btnFlash.visibility =
                if (camera?.cameraInfo?.hasFlashUnit() == true) View.VISIBLE else View.GONE
        }, ContextCompat.getMainExecutor(this))
    }

    private fun toggleFlash() {
        val cam = camera ?: return
        if (!cam.cameraInfo.hasFlashUnit()) return
        flashOn = !flashOn
        cam.cameraControl.enableTorch(flashOn)
        updateFlashIcon()
    }

    private fun updateFlashIcon() {
        btnFlash.setImageResource(if (flashOn) R.drawable.ic_flash_on else R.drawable.ic_flash_off)
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        startCamera()
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
        scanner.close()
    }
}
