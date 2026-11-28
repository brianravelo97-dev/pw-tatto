package com.miauto.app.services.voz

import android.content.Context
import android.util.Log
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.IOException

/**
 * Escucha de forma continua y sin internet con Vosk (modelo en español incluido en el APK).
 * Entrega cada frase reconocida; quien lo usa decide si contiene "waton" o "para".
 * Las llamadas de vuelta llegan en el hilo principal.
 */
class DetectorVosk(
    private val context: Context,
    private val alParcial: (String) -> Unit,
    private val alFrase: (String) -> Unit,
    private val alCambiarEstado: (Estado) -> Unit,
) {
    enum class Estado { CARGANDO, ESCUCHANDO, DETENIDO, ERROR }

    private var modelo: Model? = null
    private var servicio: SpeechService? = null
    private var cargando = false
    private var quiereEscuchar = false

    private val oyente = object : RecognitionListener {
        override fun onPartialResult(hypothesis: String?) {
            leer(hypothesis, "partial")?.let(alParcial)
        }

        override fun onResult(hypothesis: String?) {
            leer(hypothesis, "text")?.let(alFrase)
        }

        override fun onFinalResult(hypothesis: String?) {
            leer(hypothesis, "text")?.let(alFrase)
        }

        override fun onError(exception: Exception?) {
            Log.e(TAG, "Error de Vosk", exception)
            detener()
            alCambiarEstado(Estado.ERROR)
        }

        override fun onTimeout() {
            detener()
        }
    }

    /** Empieza a escuchar. La primera vez copia el modelo desde el APK (tarda unos segundos). */
    fun iniciar() {
        quiereEscuchar = true
        val m = modelo
        if (m != null) {
            escuchar(m)
            return
        }
        if (cargando) return
        cargando = true
        alCambiarEstado(Estado.CARGANDO)
        StorageService.unpack(
            context.applicationContext,
            CARPETA_ASSETS,
            CARPETA_DESTINO,
            { cargado ->
                cargando = false
                modelo = cargado
                if (quiereEscuchar) escuchar(cargado) else alCambiarEstado(Estado.DETENIDO)
            },
            { error ->
                cargando = false
                Log.e(TAG, "No se pudo cargar el modelo de voz", error)
                alCambiarEstado(Estado.ERROR)
            },
        )
    }

    /** Suelta el micrófono (por ejemplo, para que lo use el reconocedor de Google). */
    fun detener() {
        quiereEscuchar = false
        servicio?.let {
            it.stop()
            it.shutdown()
        }
        servicio = null
        alCambiarEstado(Estado.DETENIDO)
    }

    fun liberar() {
        detener()
        modelo?.close()
        modelo = null
    }

    private fun escuchar(m: Model) {
        if (servicio != null) return
        try {
            val reconocedor = Recognizer(m, FRECUENCIA)
            servicio = SpeechService(reconocedor, FRECUENCIA).also { it.startListening(oyente) }
            alCambiarEstado(Estado.ESCUCHANDO)
        } catch (e: IOException) {
            Log.e(TAG, "No se pudo abrir el micrófono", e)
            alCambiarEstado(Estado.ERROR)
        }
    }

    private fun leer(json: String?, clave: String): String? =
        json?.let { runCatching { JSONObject(it).optString(clave) }.getOrNull() }?.trim()?.takeIf { it.isNotEmpty() }

    private companion object {
        const val TAG = "DetectorVosk"
        const val FRECUENCIA = 16000f
        /** Carpeta dentro de assets/ donde Gradle deja el modelo (ver app/build.gradle.kts). */
        const val CARPETA_ASSETS = "modelo-es"
        const val CARPETA_DESTINO = "modelo-voz"
    }
}
