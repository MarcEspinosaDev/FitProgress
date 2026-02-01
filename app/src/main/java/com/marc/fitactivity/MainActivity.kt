package com.marc.fitactivity

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo
    private lateinit var fabTakePhoto: FloatingActionButton

    private var photoUri: Uri? = null

    private lateinit var rvPhotos: RecyclerView
    private val photosList = mutableListOf<Photo>()
    private lateinit var photoAdapter: PhotoAdapter

    private val requestPermisionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        isGranted -> if (isGranted){
            openCamera()
        } else{
            Toast.makeText(this, "Permiso de camara denegado", Toast.LENGTH_LONG).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) {
        success -> if (success){
            Toast.makeText(this, "Foto guardada", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Error al hacer la foto", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fabTakePhoto = findViewById(R.id.fabTakePhoto)
        fabTakePhoto.setOnClickListener { 
            checkCameraPermission()
        }

        rvPhotos = findViewById(R.id.rvPhotos)
        photoAdapter = PhotoAdapter(photosList)
        rvPhotos.adapter = photoAdapter
        rvPhotos.layoutManager = LinearLayoutManager(this)
        
        setUpBoimetricAuth()
        showBiometricPrompt()
        loadPhotos()
    }

    private fun loadPhotos() {
        photosList.clear()

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED
        )

        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("%Pictures/FitProgress%")

        contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use {
            cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

            while (cursor.moveToNext()){
                val id =cursor.getLong(idColumn)
                val dateAdded = cursor.getLong(dateColumn)
                val uri = Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id.toString()
                )
                photosList.add(Photo(uri, dateAdded * 1000))
            }
        }
    }

    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                openCamera()
            }
            else -> {
                requestPermisionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        photoAdapter.notifyDataSetChanged()
    }
    private fun openCamera(){
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "FitProgress_$timestamp.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FitProgress")
        }

        photoUri = contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        )

        photoUri?.let { uri ->
            takePictureLauncher.launch(uri)
        } ?: run {
            Toast.makeText(this, "Error al crear URI para la foto", Toast.LENGTH_SHORT).show()
        }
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
