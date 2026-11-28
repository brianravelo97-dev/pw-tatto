package com.miauto.app.services.voz

import android.content.Context
import com.miauto.app.data.MediaRepository
import com.miauto.app.data.MensajesRepository
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.services.LectorVoz
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos
import com.miauto.app.util.ResultadoApertura
import com.miauto.app.util.VolverAMiAuto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FaseAsistente {
    /** Sin escuchar (desactivado o sin permiso de micrófono). */
    APAGADO,
    CARGANDO,
    /** Escuchando de fondo, esperando «Waton». */
    ESPERANDO_PALABRA,
    /** Escuchando la orden (panel «Te escucho…» visible). */
    ESCUCHANDO_ORDEN,
    /** Respondiendo en voz alta a una orden. */
    RESPONDIENDO,
    /** Preguntó «¿quieres que lo lea?» y espera un sí o un no. */
    ESPERANDO_SI_NO,
    ERROR,
}

data class EstadoAsistente(
    val fase: FaseAsistente = FaseAsistente.APAGADO,
    /** Lo que se está escuchando o se entendió. */
    val transcripcion: String = "",
    /** Lo que MiAuto responde. */
    val respuesta: String = "",
    /** Volumen del micrófono (0..1) para animar las ondas. */
    val nivel: Float = 0f,
    val error: String? = null,
) {
    val panelVisible: Boolean
        get() = fase == FaseAsistente.ESCUCHANDO_ORDEN || fase == FaseAsistente.RESPONDIENDO
}

/**
 * El asistente «Waton»:
 *  - Escucha de fondo con Vosk. Si oye «para / no leas…» mientras lee, se calla.
 *  - Si oye «waton …» interpreta la orden. Si solo lo saludaron, responde y escucha la orden con Google.
 *  - Lee los mensajes nuevos; los correos los anuncia y pregunta si leerlos.
 * Todo ocurre en el hilo principal.
 */
class AsistenteVoz(
    context: Context,
    private val lector: LectorVoz,
    private val media: MediaRepository,
    private val mensajes: MensajesRepository,
    preferenciasRepo: PreferenciasRepository,
) {
    private val ctx = context.applicationContext
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _estado = MutableStateFlow(EstadoAsistente())
    val estado: StateFlow<EstadoAsistente> = _estado.asStateFlow()

    /** Lo último que entendió el detector de fondo: sirve para ver cómo escribe «waton» en este teléfono. */
    private val _ultimoOido = MutableStateFlow("")
    val ultimoOido: StateFlow<String> = _ultimoOido.asStateFlow()

    private var prefs = Preferencias()
    private var activo = false
    private var correoPendiente: Mensaje? = null
    private var esperaSiNo: Job? = null

    private val detector = DetectorVosk(
        context = ctx,
        alParcial = ::alParcial,
        alFrase = ::alFrase,
        alCambiarEstado = ::alCambiarDetector,
    )
    private val google = ReconocedorGoogle(ctx)

    private enum class Contexto { GENERAL, BUSCAR, LLAMAR, NAVEGAR }

    init {
        alcance.launch { preferenciasRepo.preferencias.collect { prefs = it } }
    }

    // ---------- Control ----------

    /** Empieza a escuchar «Waton» de fondo. */
    fun iniciar() {
        if (!Permisos.microfono(ctx)) {
            fase(FaseAsistente.APAGADO, error = "Falta el permiso de micrófono")
            return
        }
        activo = true
        detector.iniciar()
    }

    fun detener() {
        activo = false
        esperaSiNo?.cancel()
        google.cancelar()
        detector.detener()
        fase(FaseAsistente.APAGADO)
    }

    /** Botón del micrófono: escucha una orden sin necesidad de decir «Waton». */
    fun activarManual() {
        lector.detener()
        if (!Permisos.microfono(ctx)) {
            fase(FaseAsistente.ERROR, error = "Activa el permiso de micrófono en Ajustes")
            return
        }
        escucharOrden(Contexto.GENERAL)
    }

    /** Cierra el panel de voz. */
    fun cancelar() {
        google.cancelar()
        volverAEscuchar()
    }

    // ---------- Mensajes nuevos ----------

    /** Si MiAuto está cerrada no se lee nada (el mensaje igual queda guardado en la lista). */
    var appActiva: () -> Boolean = { true }

    fun nuevoMensaje(m: Mensaje) {
        if (!appActiva() || !prefs.lecturaActiva || m.app !in prefs.appsLeidas) return
        if (m.app.esCorreo && puedePreguntar()) {
            correoPendiente = m
            lector.leer(m.preguntaCorreo(), alTerminar = ::esperarSiNo)
        } else {
            lector.leer(m.textoParaLeer(), m)
        }
    }

    fun releer(m: Mensaje) = lector.leer(m.textoParaLeer(), m)

    private fun puedePreguntar(): Boolean =
        activo && _estado.value.fase in setOf(FaseAsistente.ESPERANDO_PALABRA, FaseAsistente.RESPONDIENDO)

    private fun esperarSiNo() {
        if (correoPendiente == null) return
        fase(FaseAsistente.ESPERANDO_SI_NO)
        esperaSiNo?.cancel()
        esperaSiNo = alcance.launch {
            delay(ESPERA_SI_NO_MS)
            correoPendiente = null
            if (_estado.value.fase == FaseAsistente.ESPERANDO_SI_NO) volverAEscuchar()
        }
    }

    // ---------- Lo que oye Vosk ----------

    private fun alParcial(texto: String) {
        // Corte rápido: no espera a que termine la frase para callarse.
        if (lector.hablando.value && InterpreteOrdenes.esDetener(texto) && !esEcoDeLaVoz(texto)) lector.detener()
    }

    private fun alFrase(texto: String) {
        _ultimoOido.value = texto
        if (!activo) return
        val fase = _estado.value.fase
        if (fase == FaseAsistente.ESCUCHANDO_ORDEN) return // El micrófono ya es de Google.

        if (fase == FaseAsistente.ESPERANDO_SI_NO) {
            when (InterpreteOrdenes.respuestaSiNo(texto)) {
                Orden.Si -> {
                    esperaSiNo?.cancel()
                    val correo = correoPendiente
                    correoPendiente = null
                    volverAEscuchar()
                    correo?.let { lector.leer(it.textoParaLeer(), it) }
                    return
                }
                Orden.No -> {
                    esperaSiNo?.cancel()
                    correoPendiente = null
                    responder("Ya, lo dejo para después.", texto)
                    return
                }
                else -> Unit
            }
        }

        if (lector.hablando.value && InterpreteOrdenes.esDetener(texto) && !esEcoDeLaVoz(texto)) {
            lector.detener()
            return
        }

        val resto = InterpreteOrdenes.textoTrasActivacion(texto) ?: return
        // Mientras responde, su propia voz dice «watonsito»: no debe tomarlo como una orden.
        if (fase == FaseAsistente.RESPONDIENDO || esEcoDeLaVoz(texto)) return
        ejecutar(InterpreteOrdenes.interpretar(resto), texto)
    }

    private fun alCambiarDetector(e: DetectorVosk.Estado) {
        when (e) {
            DetectorVosk.Estado.CARGANDO -> if (activo) fase(FaseAsistente.CARGANDO)
            DetectorVosk.Estado.ESCUCHANDO ->
                if (_estado.value.fase in setOf(FaseAsistente.CARGANDO, FaseAsistente.APAGADO, FaseAsistente.ERROR)) {
                    fase(FaseAsistente.ESPERANDO_PALABRA)
                }
            DetectorVosk.Estado.ERROR -> fase(FaseAsistente.ERROR, error = "No se pudo iniciar el reconocimiento de voz")
            DetectorVosk.Estado.DETENIDO -> Unit
        }
    }

    /** El micrófono también oye a MiAuto: se ignora lo que forma parte de lo que está diciendo. */
    private fun esEcoDeLaVoz(texto: String): Boolean {
        val dicho = InterpreteOrdenes.normalizar(lector.textoReciente())
        val oido = InterpreteOrdenes.normalizar(texto)
        return dicho.isNotEmpty() && oido.isNotEmpty() && dicho.contains(oido)
    }

    // ---------- Órdenes ----------

    private fun ejecutar(orden: Orden, oido: String) {
        when (orden) {
            Orden.Saludo -> responder(SALUDOS.random(), oido) { escucharOrden(Contexto.GENERAL) }
            Orden.Detener -> {
                lector.detener()
                volverAEscuchar()
            }
            Orden.Siguiente -> accionMusica(oido, "Siguiente canción") { media.siguiente() }
            Orden.Anterior -> accionMusica(oido, "Canción anterior") { media.anterior() }
            Orden.Pausa -> accionMusica(oido, "Pausa") { media.pausar() }
            Orden.Reanudar -> accionMusica(oido, "Play") { media.reproducir() }
            is Orden.BuscarMusica ->
                if (orden.consulta == null) responder("¿Qué quieres escuchar?", oido) { escucharOrden(Contexto.BUSCAR) }
                else buscarMusica(orden.consulta, oido)
            is Orden.Llamar ->
                if (orden.contacto == null) responder("¿A quién llamo?", oido) { escucharOrden(Contexto.LLAMAR) }
                else llamar(orden.contacto, oido)
            is Orden.Navegar ->
                if (orden.destino == null) responder("¿A dónde vamos?", oido) { escucharOrden(Contexto.NAVEGAR) }
                else navegar(orden.destino, oido)
            Orden.LeerMensajes -> leerUltimos(oido)
            Orden.RepetirUltimo -> {
                val ultimo = mensajes.mensajes.value.firstOrNull()
                if (ultimo == null) responder("No tienes mensajes nuevos.", oido) else {
                    volverAEscuchar()
                    releer(ultimo)
                }
            }
            Orden.Si, Orden.No -> volverAEscuchar()
            is Orden.Desconocida -> responder("No te entendí, watonsito. Prueba con «Waton, siguiente canción».", oido)
        }
    }

    private fun accionMusica(oido: String, etiqueta: String, accion: () -> Unit) {
        accion()
        // Sin hablar: no interrumpir la música. Solo se muestra un momento en pantalla.
        _estado.update { it.copy(fase = FaseAsistente.RESPONDIENDO, transcripcion = oido, respuesta = etiqueta) }
        alcance.launch {
            delay(1_500)
            if (_estado.value.fase == FaseAsistente.RESPONDIENDO && _estado.value.respuesta == etiqueta) volverAEscuchar()
        }
    }

    private fun buscarMusica(consulta: String, oido: String) {
        // Primero se intenta sin salir de MiAuto, a través de la sesión del reproductor.
        if (media.buscarYReproducir(consulta)) {
            responder("Poniendo $consulta.", oido)
            return
        }
        // Si el reproductor está cerrado hay que abrirlo; MiAuto vuelve sola al frente.
        when (AppsExternas.buscarMusica(ctx, consulta)) {
            ResultadoApertura.OK -> {
                VolverAMiAuto.programar(ctx, VOLVER_DESDE_MUSICA_MS)
                responder("Poniendo $consulta.", oido)
            }
            ResultadoApertura.NO_INSTALADA -> responder("No encontré Spotify ni YouTube Music en el teléfono.", oido)
            ResultadoApertura.ERROR -> responder("No pude buscar esa música.", oido)
        }
    }

    private fun llamar(nombre: String, oido: String) {
        val contacto = Contactos.buscar(ctx, nombre, prefs.favoritos)
        when {
            contacto != null -> responder("Llamando a ${contacto.nombre}.", oido) {
                AppsExternas.llamar(ctx, contacto.numero)
            }
            !Permisos.contactos(ctx) ->
                responder("No encontré a $nombre en tus favoritos. Activa el permiso de contactos para buscar en tu agenda.", oido)
            else -> responder("No encontré a $nombre en tus contactos.", oido)
        }
    }

    private fun navegar(destino: String, oido: String) {
        val (direccion, nombre) = when (destino) {
            InterpreteOrdenes.CASA -> prefs.direccionCasa to "casa"
            InterpreteOrdenes.TRABAJO -> prefs.direccionTrabajo to "el trabajo"
            else -> destino to destino
        }
        if (direccion.isBlank()) {
            responder("Aún no configuras la dirección de $nombre. Hazlo en Ajustes.", oido)
            return
        }
        responder("Vamos a $nombre.", oido) {
            if (AppsExternas.navegar(ctx, prefs.navegador, direccion) == ResultadoApertura.OK) {
                VolverAMiAuto.programar(ctx, VOLVER_DESDE_MAPAS_MS)
            }
        }
    }

    private fun leerUltimos(oido: String) {
        val ultimos = mensajes.mensajes.value.take(3)
        if (ultimos.isEmpty()) {
            responder("No tienes mensajes nuevos.", oido)
            return
        }
        volverAEscuchar()
        ultimos.reversed().forEach { releer(it) }
    }

    // ---------- Escuchar una orden con Google ----------

    private fun escucharOrden(contexto: Contexto, intento: Int = 1) {
        if (!google.disponible()) {
            responder("Este teléfono no tiene reconocimiento de voz de Google. Di la orden junto con «Waton».", "")
            return
        }
        detector.detener() // Google necesita el micrófono…
        _estado.update { EstadoAsistente(fase = FaseAsistente.ESCUCHANDO_ORDEN) }
        alcance.launch {
            delay(ESPERA_MICROFONO_MS) // …y el detector tarda un momento en soltarlo.
            if (_estado.value.fase != FaseAsistente.ESCUCHANDO_ORDEN) return@launch
            google.escuchar(
                alNivel = { n -> _estado.update { it.copy(nivel = n) } },
                alParcial = { t -> _estado.update { it.copy(transcripcion = t) } },
                alTerminar = { texto, error -> alTerminarOrden(contexto, intento, texto, error) },
            )
        }
    }

    private fun alTerminarOrden(contexto: Contexto, intento: Int, texto: String?, error: String?) {
        if (texto == null) {
            if (error == ReconocedorGoogle.OCUPADO && intento == 1) {
                escucharOrden(contexto, intento = 2)
                return
            }
            if (activo) detector.iniciar()
            mostrarError(error ?: "No te escuché")
            return
        }
        if (activo) detector.iniciar()
        val orden = when (contexto) {
            Contexto.GENERAL -> InterpreteOrdenes.interpretar(InterpreteOrdenes.textoTrasActivacion(texto) ?: texto)
            Contexto.BUSCAR -> Orden.BuscarMusica(InterpreteOrdenes.consultaLibre(texto))
            Contexto.LLAMAR -> Orden.Llamar(InterpreteOrdenes.consultaLibre(texto))
            Contexto.NAVEGAR -> InterpreteOrdenes.interpretar("llevame a $texto")
        }
        ejecutar(orden, texto)
    }

    /** Muestra el problema en el panel un par de segundos (sin hablar encima de la música). */
    private fun mostrarError(mensaje: String) {
        _estado.update { EstadoAsistente(fase = FaseAsistente.RESPONDIENDO, respuesta = mensaje) }
        alcance.launch {
            delay(2_500)
            if (_estado.value.fase == FaseAsistente.RESPONDIENDO && _estado.value.respuesta == mensaje) volverAEscuchar()
        }
    }

    // ---------- Utilidades ----------

    private fun responder(texto: String, oido: String, despues: (() -> Unit)? = null) {
        _estado.update { it.copy(fase = FaseAsistente.RESPONDIENDO, transcripcion = oido, respuesta = texto) }
        lector.leer(texto) {
            if (_estado.value.fase == FaseAsistente.RESPONDIENDO) volverAEscuchar()
            despues?.invoke()
        }
    }

    private fun volverAEscuchar() {
        if (activo) {
            detector.iniciar()
            fase(FaseAsistente.ESPERANDO_PALABRA)
        } else {
            fase(FaseAsistente.APAGADO)
        }
    }

    private fun fase(f: FaseAsistente, error: String? = null) {
        _estado.value = EstadoAsistente(fase = f, error = error)
    }

    private companion object {
        const val ESPERA_SI_NO_MS = 8_000L
        const val ESPERA_MICROFONO_MS = 450L
        const val VOLVER_DESDE_MUSICA_MS = 3_000L
        const val VOLVER_DESDE_MAPAS_MS = 5_000L
        val SALUDOS = listOf(
            "¡Hola, watonsito! ¿Qué necesitas?",
            "Aquí estoy, watonsito. Dime.",
            "¡Hola, hola! ¿En qué te ayudo?",
            "Te escucho, watonsito.",
        )
    }
}
