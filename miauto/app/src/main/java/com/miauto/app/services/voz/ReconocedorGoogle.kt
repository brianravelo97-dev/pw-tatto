package com.miauto.app.services.voz

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Reconocimiento de una sola frase con el servicio de voz del teléfono (Google).
 * Se usa después de "waton" para entender bien nombres de canciones y contactos.
 * Debe usarse desde el hilo principal.
 */
class ReconocedorGoogle(private val context: Context) {

    companion object {
        const val OCUPADO = "El micrófono está ocupado"
    }

    private var reconocedor: SpeechRecognizer? = null

    fun disponible(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    /**
     * Escucha una frase. [alTerminar] recibe el texto, o null y un mensaje de error en español.
     */
    fun escuchar(alNivel: (Float) -> Unit, alParcial: (String) -> Unit, alTerminar: (String?, String?) -> Unit) {
        cancelar()
        val r = SpeechRecognizer.createSpeechRecognizer(context)
        reconocedor = r
        var terminado = false
        fun fin(texto: String?, error: String? = null) {
            if (terminado) return
            terminado = true
            cancelar()
            alTerminar(texto, error)
        }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = alNivel(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) = fin(null, mensajeError(error))
            override fun onResults(results: Bundle?) = fin(primero(results))
            override fun onPartialResults(partialResults: Bundle?) {
                primero(partialResults)?.let(alParcial)
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        r.startListening(intent)
    }

    fun cancelar() {
        reconocedor?.let {
            it.cancel()
            it.destroy()
        }
        reconocedor = null
    }

    private fun mensajeError(codigo: Int): String = when (codigo) {
        SpeechRecognizer.ERROR_NO_MATCH -> "No te entendí"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No escuché nada"
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
            "Sin conexión a internet para entender la orden"
        SpeechRecognizer.ERROR_AUDIO -> "El micrófono no está disponible"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> OCUPADO
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta el permiso de micrófono"
        else -> "No pude escuchar (error $codigo)"
    }

    private fun primero(b: Bundle?): String? =
        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }
}
