package com.example.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.view.animation.BounceInterpolator
import android.view.animation.CycleInterpolator
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Calendar
import java.util.Locale



class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var recognizerIntent: Intent
    private lateinit var tvResultado: TextView
    private lateinit var btnHablar: Button
    private lateinit var ivAvatar: ImageView
    private lateinit var tts: TextToSpeech

    private var isTtsReady = false

    private lateinit var speakingAnimation: Animation
    private lateinit var idleAnimation: Animation

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                Toast.makeText(this, "Permiso de micrófono concedido", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "El permiso del micrófono es necesario para usar el asistente", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvResultado = findViewById(R.id.tvResultado)
        btnHablar = findViewById(R.id.btnHablar)
        ivAvatar = findViewById(R.id.ivAvatar)

        tts = TextToSpeech(this, this)

        speakingAnimation = AnimationUtils.loadAnimation(this, R.anim.avatar_speaking_animation).apply {
            interpolator = LinearInterpolator()
        }
        idleAnimation = AnimationUtils.loadAnimation(this, R.anim.avatar_idle_animation)

        ivAvatar.startAnimation(idleAnimation)

        solicitarPermisoMicrofono()
        configurarSpeechRecognizer()

        btnHablar.setOnClickListener {
            if (isTtsReady && tts.isSpeaking) {
                tts.stop()
            }

            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                speechRecognizer.startListening(recognizerIntent)
            } else {
                Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun solicitarPermisoMicrofono() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Permiso ya concedido
            }
            shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) -> {
                Toast.makeText(this, "Necesitamos acceso al micrófono para que puedas hablarle al asistente.", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun configurarSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora...")
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {
                tvResultado.text = "Escuchando..."
                ivAvatar.clearAnimation()
                ivAvatar.setImageResource(R.drawable.avatar_listening)
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                tvResultado.text = "Procesando..."
                ivAvatar.setImageResource(R.drawable.avatar_idle)
                ivAvatar.startAnimation(idleAnimation)
            }
            override fun onError(error: Int) {
                tvResultado.text = "Error: ${obtenerMensajeError(error)}"
                ivAvatar.setImageResource(R.drawable.avatar_idle)
                ivAvatar.startAnimation(idleAnimation)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (matches != null && matches.isNotEmpty()) {
                    val textoReconocido = matches[0]
                    tvResultado.text = "Tú: $textoReconocido"
                    procesarComando(textoReconocido)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun procesarComando(comando: String) {
        val respuesta = when {
            comando.contains("hola", ignoreCase = true) -> "¡Hola! Bienvenido a la Suprema Corte de la Nación. ¿Cómo puedo ayudarte?"
            comando.contains("necesito ayuda mis derechos fueron violados", ignoreCase = true) -> "Lamento que tus derechos fueran violados, ahora mismo te asignaré al área correspondiente y serás atendido por uno de nuestros profesionales"
            comando.contains("como estas", ignoreCase = true) -> "Estoy funcionando correctamente, ¡gracias por preguntar!"
            comando.contains("gracias", ignoreCase = true) -> "Que tengas un excelente dia"
            comando.contains("que hora es", ignoreCase = true) -> {
                val calendario = Calendar.getInstance()
                val hora = calendario.get(Calendar.HOUR_OF_DAY)
                val minuto = calendario.get(Calendar.MINUTE)
                "Son las $hora y $minuto minutos."
            }
            comando.contains("fecha de hoy", ignoreCase = true) -> {
                val calendario = Calendar.getInstance()
                val dia = calendario.get(Calendar.DAY_OF_MONTH)
                val mesActual = when (calendario.get(Calendar.MONTH)) {
                    0 -> "enero"
                    1 -> "febrero"
                    2 -> "marzo"
                    3 -> "abril"
                    4 -> "mayo"
                    5 -> "junio"
                    6 -> "julio"
                    7 -> "agosto"
                    8 -> "septiembre"
                    9 -> "octubre"
                    10 -> "noviembre"
                    11 -> "diciembre"
                    else -> ""
                }
                val anio = calendario.get(Calendar.YEAR)
                "Hoy es $dia de $mesActual de $anio."
            }
            else -> "No entendí lo que dijiste. ¿Puedes repetirlo?"
        }
        hablar(respuesta)
    }

    private fun hablar(texto: String) {
        if (isTtsReady) {
            tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "utteranceId")
        } else {
            Toast.makeText(this, "Text-to-Speech no está listo.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun obtenerMensajeError(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Error de audio"
            SpeechRecognizer.ERROR_CLIENT -> "Error del cliente"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permisos insuficientes"
            SpeechRecognizer.ERROR_NETWORK -> "Error de red"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Tiempo de espera de red"
            SpeechRecognizer.ERROR_NO_MATCH -> "No se encontró ninguna coincidencia"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocedor está ocupado"
            SpeechRecognizer.ERROR_SERVER -> "Error del servidor"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se detectó voz"
            else -> "Error desconocido"
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            val result = tts.setLanguage(Locale("es", "ES"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TTS", "El lenguaje (Español) no es compatible o faltan datos.")
                Toast.makeText(this, "El lenguaje del TTS no es compatible.", Toast.LENGTH_LONG).show()
            }

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String) {
                    runOnUiThread {
                        ivAvatar.setImageResource(R.drawable.avatar_sepeaking)
                        ivAvatar.startAnimation(speakingAnimation)
                    }
                }

                override fun onDone(utteranceId: String) {
                    runOnUiThread {
                        ivAvatar.setImageResource(R.drawable.avatar_idle)
                        ivAvatar.startAnimation(idleAnimation)
                    }
                }

                override fun onError(p0: String?) {
                    TODO("Not yet implemented")
                }

                override fun onError(utteranceId: String, errorCode: Int) {
                    Log.e("TTS", "Error en TTS. UtteranceId: $utteranceId, ErrorCode: $errorCode")
                    runOnUiThread {
                        ivAvatar.setImageResource(R.drawable.avatar_idle)
                        ivAvatar.startAnimation(idleAnimation)
                    }
                }
            })
        } else {
            isTtsReady = false
            Log.e("TTS", "Inicialización de Text-to-Speech falló.")
            Toast.makeText(this, "No se pudo inicializar Text-to-Speech.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer.destroy()
        // La forma correcta de comprobar si una lateinit var ha sido inicializada
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
    }
}