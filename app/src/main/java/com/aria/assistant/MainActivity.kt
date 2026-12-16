
package com.aria.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private var speechRecognizer: SpeechRecognizer? = null

    private lateinit var permissionLauncher:
        ActivityResultLauncher<String>

    private var recognizedText by mutableStateOf(
        "Belum ada perintah."
    )

    private var statusText by mutableStateOf(
        "ARIA siap digunakan."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        permissionLauncher =
            registerForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->

                if (granted) {
                    startSpeechRecognition()
                } else {
                    statusText =
                        "Izin mikrofon diperlukan."
                }
            }

        setContent {
            AriaScreen(
                recognizedText = recognizedText,
                statusText = statusText,
                onVoiceClick = {
                    checkMicrophonePermission()
                }
            )
        }
    }

    private fun checkMicrophonePermission() {

        val permission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        )

        if (
            permission == PackageManager.PERMISSION_GRANTED
        ) {
            startSpeechRecognition()
        } else {
            permissionLauncher.launch(
                Manifest.permission.RECORD_AUDIO
            )
        }
    }

    private fun startSpeechRecognition() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText =
                "Layanan pengenalan suara tidak tersedia."
            return
        }

        try {

            speechRecognizer?.destroy()

            speechRecognizer =
                SpeechRecognizer.createSpeechRecognizer(this)

            speechRecognizer?.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(
                        params: Bundle?
                    ) {
                        statusText = "ARIA sedang mendengarkan..."
                    }

                    override fun onBeginningOfSpeech() {
                        statusText = "Suara terdeteksi."
                    }

                    override fun onRmsChanged(
                        rmsdB: Float
                    ) {}

                    override fun onBufferReceived(
                        buffer: ByteArray?
                    ) {}

                    override fun onEndOfSpeech() {
                        statusText = "Memproses ucapan..."
                    }

                    override fun onError(error: Int) {

                        statusText = when (error) {
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Terjadi masalah audio."

                            SpeechRecognizer.ERROR_CLIENT ->
                                "Permintaan pengenalan dibatalkan."

                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Izin mikrofon tidak tersedia."

                            SpeechRecognizer.ERROR_NETWORK ->
                                "Masalah koneksi jaringan."

                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Koneksi mengalami timeout."

                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "Ucapan tidak dikenali."

                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Layanan pengenalan sedang sibuk."

                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Tidak ada ucapan terdeteksi."

                            else ->
                                "Terjadi kesalahan pengenalan suara."
                        }
                    }

                    override fun onResults(
                        results: Bundle?
                    ) {

                        val matches = results?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )

                        if (!matches.isNullOrEmpty()) {

                            recognizedText = matches[0]

                            statusText =
                                "Ucapan berhasil dikenali."
                        } else {
                            statusText =
                                "Tidak ada hasil pengenalan."
                        }
                    }

                    override fun onPartialResults(
                        partialResults: Bundle?
                    ) {}

                    override fun onEvent(
                        eventType: Int,
                        params: Bundle?
                    ) {}
                }
            )

            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "id-ID"
                )

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                    "id-ID"
                )

                putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    true
                )

                putExtra(
                    RecognizerIntent.EXTRA_CALLING_PACKAGE,
                    packageName
                )
            }

            speechRecognizer?.startListening(intent)

        } catch (e: Exception) {

            statusText =
                "Gagal memulai pengenalan suara: ${e.message}"
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null

        super.onDestroy()
    }
}

@Composable
fun AriaScreen(
    recognizedText: String,
    statusText: String,
    onVoiceClick: () -> Unit
) {

    MaterialTheme {

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),

                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "ARIA",
                    style = MaterialTheme.typography.headlineLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Personal AI Assistant",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(40.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onVoiceClick
                ) {
                    Text("Mulai Berbicara")
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Hasil pengenalan suara:",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text(
                        text = recognizedText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
