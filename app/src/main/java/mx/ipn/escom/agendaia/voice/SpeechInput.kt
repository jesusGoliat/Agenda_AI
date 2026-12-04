package mx.ipn.escom.agendaia.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * Dictado con el reconocedor del sistema (diapositiva 13). No pide RECORD_AUDIO:
 * quien lo use debe obtener el permiso antes de llamar a [start].
 */
class SpeechInputController internal constructor(
    private val context: Context,
    private val resultSink: () -> ((String) -> Unit),
    private val errorSink: () -> ((String) -> Unit),
) {
    private val listening = mutableStateOf(false)
    val isListening: State<Boolean> get() = listening
    val isAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    private var recognizer: SpeechRecognizer? = null

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onResults(results: Bundle?) {
            listening.value = false
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (text.isNullOrBlank()) errorSink()("No te escuché bien. Intenta de nuevo.") else resultSink()(text)
        }

        override fun onError(error: Int) {
            listening.value = false
            errorSink()(errorMessage(error))
        }
    }

    fun start() {
        if (!isAvailable) {
            errorSink()("El reconocimiento de voz no está disponible en este teléfono.")
            return
        }
        if (listening.value) return
        // Se crea al empezar (hilo principal) y se reutiliza hasta destroy().
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        listening.value = true
        r.startListening(intent)
    }

    fun stop() {
        recognizer?.stopListening()
        listening.value = false
    }

    internal fun destroy() {
        recognizer?.destroy()
        recognizer = null
        listening.value = false
    }

    companion object {
        /** Mensajes en español por código de `SpeechRecognizer.ERROR_*`. */
        fun errorMessage(code: Int): String = when (code) {
            SpeechRecognizer.ERROR_AUDIO -> "Hubo un problema con el audio del micrófono."
            SpeechRecognizer.ERROR_CLIENT -> "Se canceló el dictado."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta el permiso del micrófono."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "No hay conexión para reconocer la voz."
            SpeechRecognizer.ERROR_NO_MATCH -> "No entendí lo que dijiste. Intenta de nuevo."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocedor de voz está ocupado. Intenta en un momento."
            SpeechRecognizer.ERROR_SERVER -> "El servicio de voz falló. Intenta más tarde."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No escuché nada. Intenta de nuevo."
            else -> "No se pudo reconocer la voz (código $code)."
        }
    }
}

/** Crea el controlador y destruye el reconocedor al salir de la composición. */
@Composable
fun rememberSpeechInput(onResult: (String) -> Unit, onError: (String) -> Unit): SpeechInputController {
    val context = LocalContext.current
    val latestResult = rememberUpdatedState(onResult)
    val latestError = rememberUpdatedState(onError)
    val controller = remember {
        SpeechInputController(context, { latestResult.value }, { latestError.value })
    }
    DisposableEffect(controller) { onDispose { controller.destroy() } }
    return controller
}
