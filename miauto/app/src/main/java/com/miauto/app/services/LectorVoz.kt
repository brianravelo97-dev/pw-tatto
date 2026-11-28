package com.miauto.app.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

enum class EstadoVoz { INICIANDO, LISTA, SIN_IDIOMA, ERROR }

/**
 * Lee textos en voz alta en español (es-CL si está disponible).
 * Pide "audio focus" temporal para que la música baje el volumen mientras habla.
 */
class LectorVoz(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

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

    private val pendientes = mutableListOf<String>()
    private val enCurso = AtomicInteger(0)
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
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = terminarUno()

            @Deprecated("Requerido por la API antigua")
            override fun onError(utteranceId: String?) = terminarUno()
            override fun onError(utteranceId: String?, errorCode: Int) = terminarUno()
        })
        _estado.value = EstadoVoz.LISTA
        synchronized(pendientes) {
            pendientes.forEach(::hablar)
            pendientes.clear()
        }
    }

    fun leer(texto: String) {
        when (_estado.value) {
            EstadoVoz.LISTA -> hablar(texto)
            EstadoVoz.INICIANDO -> synchronized(pendientes) { pendientes.add(texto) }
            else -> Unit // Sin voz en español o error: no se puede leer.
        }
    }

    fun detener() {
        tts.stop()
        enCurso.set(0)
        audioManager.abandonAudioFocusRequest(solicitudFoco)
    }

    private fun hablar(texto: String) {
        if (enCurso.getAndIncrement() == 0) audioManager.requestAudioFocus(solicitudFoco)
        tts.speak(texto, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString())
    }

    private fun terminarUno() {
        if (enCurso.decrementAndGet() <= 0) {
            enCurso.set(0)
            audioManager.abandonAudioFocusRequest(solicitudFoco)
        }
    }
}
