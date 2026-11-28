package com.miauto.app.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import com.miauto.app.data.modelo.EstadoMusica
import com.miauto.app.services.NotificacionesService
import com.miauto.app.util.Permisos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Detecta el reproductor activo (Spotify, YouTube Music, etc.) con MediaSessionManager.
 * Requiere que MiAuto tenga acceso a notificaciones. Debe usarse desde el hilo principal.
 */
class MediaRepository(context: Context) {

    private val appContext = context.applicationContext
    private val gestor = appContext.getSystemService(MediaSessionManager::class.java)
    private val componente = ComponentName(appContext, NotificacionesService::class.java)

    private val _estado = MutableStateFlow(EstadoMusica())
    val estado: StateFlow<EstadoMusica> = _estado.asStateFlow()

    private var controlador: MediaController? = null
    private var escuchandoSesiones = false

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publicar()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publicar()
        override fun onSessionDestroyed() {
            cambiarControlador(null)
            iniciar()
        }
    }

    private val oyenteSesiones = MediaSessionManager.OnActiveSessionsChangedListener { elegir(it) }

    /** Empieza (o reintenta) a escuchar los reproductores. Es seguro llamarlo varias veces. */
    fun iniciar() {
        if (gestor == null || !Permisos.accesoNotificaciones(appContext)) {
            cambiarControlador(null)
            _estado.value = EstadoMusica(permiso = false)
            return
        }
        try {
            if (!escuchandoSesiones) {
                gestor.addOnActiveSessionsChangedListener(oyenteSesiones, componente)
                escuchandoSesiones = true
            }
            elegir(gestor.getActiveSessions(componente))
        } catch (e: SecurityException) {
            escuchandoSesiones = false
            _estado.value = EstadoMusica(permiso = false)
        }
    }

    fun playPausa() {
        val c = controlador ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun pausar() {
        controlador?.transportControls?.pause()
    }

    fun reproducir() {
        controlador?.transportControls?.play()
    }

    fun siguiente() {
        controlador?.transportControls?.skipToNext()
    }

    fun anterior() {
        controlador?.transportControls?.skipToPrevious()
    }

    private fun elegir(sesiones: List<MediaController>?) {
        val lista = sesiones.orEmpty()
        val elegido = lista.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: lista.firstOrNull()
        if (elegido?.sessionToken != controlador?.sessionToken) cambiarControlador(elegido)
        publicar()
    }

    private fun cambiarControlador(nuevo: MediaController?) {
        controlador?.unregisterCallback(callback)
        controlador = nuevo
        nuevo?.registerCallback(callback)
    }

    private fun publicar() {
        val c = controlador
        if (c == null) {
            _estado.value = EstadoMusica(permiso = true, activo = false)
            return
        }
        val m = c.metadata
        _estado.value = EstadoMusica(
            permiso = true,
            activo = true,
            reproduciendo = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            titulo = m?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            album = m?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            artista = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            app = nombreApp(c.packageName),
            paquete = c.packageName,
            caratula = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            duracionMs = m?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
            posicionMs = c.playbackState?.position?.coerceAtLeast(0L) ?: 0L,
            actualizadoEn = c.playbackState?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
            velocidad = c.playbackState?.playbackSpeed ?: 1f,
        )
    }

    private fun nombreApp(paquete: String): String {
        NOMBRES_CONOCIDOS[paquete]?.let { return it }
        return try {
            val pm = appContext.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            paquete
        }
    }

    private companion object {
        val NOMBRES_CONOCIDOS = mapOf(
            "com.spotify.music" to "Spotify",
            "com.google.android.apps.youtube.music" to "YouTube Music",
            "com.google.android.youtube" to "YouTube",
            "com.amazon.mp3" to "Amazon Music",
            "deezer.android.app" to "Deezer",
            "com.apple.android.music" to "Apple Music",
            "com.soundcloud.android" to "SoundCloud",
        )
    }
}
