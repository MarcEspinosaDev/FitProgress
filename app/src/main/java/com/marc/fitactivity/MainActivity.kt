package com.marc.fitactivity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.File
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo
    private lateinit var fabTakePhoto: FloatingActionButton

    private lateinit var rvPhotos: RecyclerView
    private val photosList = mutableListOf<Photo>()
    private lateinit var photoAdapter: PhotoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fabTakePhoto = findViewById(R.id.fabTakePhoto)
        rvPhotos = findViewById(R.id.rvPhotos)

        photoAdapter = PhotoAdapter(photosList)
        rvPhotos.adapter = photoAdapter
        rvPhotos.layoutManager = LinearLayoutManager(this)

        fabTakePhoto.setOnClickListener { 
            val intent = Intent(this, CameraActivity::class.java)
            startActivity(intent)
        }

        rvPhotos = findViewById(R.id.rvPhotos)
        photoAdapter = PhotoAdapter(photosList)
        rvPhotos.adapter = photoAdapter
        rvPhotos.layoutManager = LinearLayoutManager(this)
        
        setUpBoimetricAuth()
        showBiometricPrompt()
        scheduleDailyNotification()
    }

    override fun onResume() {
        super.onResume()
        loadPhotos()
    }

    private fun scheduleDailyNotification() {
        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(
            1, TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(
                "daily_photo_reminder",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
    }

    private fun loadPhotos() {
        photosList.clear()

        val photosDir = File(filesDir, "photos")
        if (!photosDir.exists()){
            photoAdapter.notifyDataSetChanged()
            return
        }

        val photoFiles = photosDir.listFiles{
            file -> file.extension == "jpg"
        }?.sortedByDescending { it.lastModified()
        }?: emptyList()

        photoFiles.forEach {
            file ->
            val uri = Uri.fromFile(file)
            photosList.add(Photo(uri, file.lastModified()))
        }

        photoAdapter.notifyDataSetChanged()
    }
    private fun setUpBoimetricAuth() {
        val executor = ContextCompat.getMainExecutor(this)
        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback(){
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    Toast.makeText(this@MainActivity, "Autenticacion exitosa", Toast.LENGTH_LONG).show()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(this@MainActivity, "Error en autenticacion", Toast.LENGTH_LONG).show()
                    finish()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(this@MainActivity, "Autenticacion fallida", Toast.LENGTH_LONG).show()
                }
            }
        )
        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("FitProgress")
            .setSubtitle("Autenticate para seguir tu progreso.")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
    }
    private fun showBiometricPrompt() {
        biometricPrompt.authenticate(promptInfo)
    }
}
