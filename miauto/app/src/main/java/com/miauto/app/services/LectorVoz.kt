package com.miauto.app.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.miauto.app.data.modelo.Mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class EstadoVoz { INICIANDO, LISTA, SIN_IDIOMA, ERROR }

/**
 * Habla en español (es-CL si está disponible) y pide "audio focus" temporal
 * para que la música baje el volumen mientras habla.
 */
class LectorVoz(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val principal = Handler(Looper.getMainLooper())

    private val atributos = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val solicitudFoco = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(atributos)
        .setOnAudioFocusChangeListener { }
        .build()

    private val _estado = MutableStateFlow(EstadoVoz.INICIANDO)
    val estado: StateFlow<EstadoVoz> = _estado.asStateFlow()

    private val _hablando = MutableStateFlow(false)
    val hablando: StateFlow<Boolean> = _hablando.asStateFlow()

    /** Mensaje que se está leyendo ahora (para el aviso "Leyendo…"). */
    private val _leyendo = MutableStateFlow<Mensaje?>(null)
    val leyendo: StateFlow<Mensaje?> = _leyendo.asStateFlow()

    /** Texto que se está diciendo ahora, para no confundir la propia voz con una orden. */
    @Volatile
    private var textoActual: String = ""

    @Volatile
    private var ultimoTexto: String = ""

    @Volatile
    private var terminoEn: Long = 0L

    /** Lo que MiAuto está diciendo, o lo último que dijo hace menos de 3 segundos (para descartar el eco). */
    fun textoReciente(): String = when {
        textoActual.isNotEmpty() -> textoActual
        SystemClock.elapsedRealtime() - terminoEn < VENTANA_ECO_MS -> ultimoTexto
        else -> ""
    }

    private class Frase(val texto: String, val mensaje: Mensaje?, val alTerminar: (() -> Unit)?)

    private val enCola = ConcurrentHashMap<String, Frase>()
    private val pendientesInicio = mutableListOf<Pair<String, Frase>>()
    private val tts = TextToSpeech(appContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _estado.value = EstadoVoz.ERROR
            return
        }
        val candidatos = listOf("es-CL", "es-419", "es-US", "es-ES", "es").map(Locale::forLanguageTag)
        val idioma = candidatos.firstOrNull { tts.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
        if (idioma == null) {
            _estado.value = EstadoVoz.SIN_IDIOMA
            return
        }
        tts.language = idioma
        tts.setAudioAttributes(atributos)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val frase = utteranceId?.let { enCola[it] } ?: return
                principal.post {
                    if (textoActual.isNotEmpty()) ultimoTexto = textoActual
                    textoActual = frase.texto
                    _leyendo.value = frase.mensaje
                    _hablando.value = true
                }
            }

            override fun onDone(utteranceId: String?) = terminar(utteranceId, ejecutarCallback = true)

            @Deprecated("Requerido por la API antigua")
            override fun onError(utteranceId: String?) = terminar(utteranceId, ejecutarCallback = false)
            override fun onError(utteranceId: String?, errorCode: Int) = terminar(utteranceId, ejecutarCallback = false)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = terminar(utteranceId, ejecutarCallback = false)
        })
        _estado.value = EstadoVoz.LISTA
        synchronized(pendientesInicio) {
            pendientesInicio.forEach { (id, frase) -> encolar(id, frase) }
            pendientesInicio.clear()
        }
    }

    /** Lee un texto (normalmente un mensaje). Se pone en cola detrás de lo que se esté leyendo. */
    fun leer(texto: String, mensaje: Mensaje? = null, alTerminar: (() -> Unit)? = null) {
        val id = UUID.randomUUID().toString()
        val frase = Frase(texto, mensaje, alTerminar)
        when (_estado.value) {
            EstadoVoz.LISTA -> encolar(id, frase)
            EstadoVoz.INICIANDO -> synchronized(pendientesInicio) { pendientesInicio.add(id to frase) }
            else -> alTerminar?.let { principal.post(it) } // Sin voz: se sigue el flujo igual.
        }
    }

    /** Corta todo lo que se esté leyendo y lo que está en cola. */
    fun detener() {
        enCola.clear()
        synchronized(pendientesInicio) { pendientesInicio.clear() }
        tts.stop()
        quedarEnSilencio()
    }

    private fun encolar(id: String, frase: Frase) {
        if (enCola.isEmpty()) audioManager.requestAudioFocus(solicitudFoco)
        enCola[id] = frase
        tts.speak(frase.texto, TextToSpeech.QUEUE_ADD, null, id)
    }

    private fun terminar(utteranceId: String?, ejecutarCallback: Boolean) {
        val frase = utteranceId?.let { enCola.remove(it) }
        principal.post {
            if (enCola.isEmpty()) quedarEnSilencio()
            if (ejecutarCallback) frase?.alTerminar?.invoke()
        }
    }

    private fun quedarEnSilencio() {
        if (textoActual.isNotEmpty()) {
            ultimoTexto = textoActual
            terminoEn = SystemClock.elapsedRealtime()
        }
        textoActual = ""
        _leyendo.value = null
        _hablando.value = false
        audioManager.abandonAudioFocusRequest(solicitudFoco)
    }

    private companion object {
        const val VENTANA_ECO_MS = 3_000L
    }
}
