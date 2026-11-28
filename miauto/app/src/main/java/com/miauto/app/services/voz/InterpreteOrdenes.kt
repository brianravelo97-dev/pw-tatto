package com.miauto.app.services.voz

import java.text.Normalizer

/** Lo que el usuario pidió por voz. */
sealed interface Orden {
    data object Saludo : Orden
    data object Detener : Orden
    data object Siguiente : Orden
    data object Anterior : Orden
    data object Pausa : Orden
    data object Reanudar : Orden
    data class BuscarMusica(val consulta: String?) : Orden
    data class Llamar(val contacto: String?) : Orden
    /** [destino] es "casa", "trabajo" o una dirección libre. */
    data class Navegar(val destino: String?) : Orden
    data object LeerMensajes : Orden
    data object RepetirUltimo : Orden
    data object Si : Orden
    data object No : Orden
    data class Desconocida(val texto: String) : Orden
}

/**
 * Convierte frases habladas en órdenes. Sin dependencias de Android para poder probarlo.
 * Todo se compara normalizado: minúsculas, sin tildes ni signos.
 */
object InterpreteOrdenes {

    const val CASA = "casa"
    const val TRABAJO = "trabajo"

    /**
     * Formas en que un reconocedor suele escribir «waton» (guatón, watón, batón…).
     * Se acepta también una letra de diferencia («botón», «baton») y la palabra partida en dos («wat on»).
     */
    private val formasActivacion = listOf("waton", "guaton", "baton", "vaton", "gaton", "uaton")
    private val diminutivos = Regex("""(cito|sito|zito)$""")

    private val detener = Regex(
        """\b(para|parale|detente|deten|no leas|no lo leas|no me leas|silencio|basta|callate|deja de leer|stop|ya basta)\b""",
    )
    private val relleno = Regex("""^(?:(?:hola|oye|ey|hey|estas|ahi|que tal|por favor|porfa|porfis|y)\s*)+""")
    private val siguiente = Regex(
        """\b(siguiente|otra cancion|otra|cambia|cambiar|cambiale|salta|saltar|saltala|proxima|adelanta)\b""",
    )
    private val anterior = Regex("""\b(anterior|la de antes|vuelve|atras|retrocede)\b""")
    private val pausa = Regex("""\b(pausa|pausar|pausala|para la musica|deten la musica|apaga la musica)\b""")
    private val reanudar = Regex("""\b(continua|continuar|reanuda|reanudar|sigue|seguir|dale play|play|pon play)\b""")
    private val buscar = Regex(
        """^(?:pon|ponme|ponle|pone|ponga|coloca|colocame|colocar|busca|buscar|buscame|reproduce|reproducir|quiero escuchar|toca|tocame)\b""" +
            """(?:\s+(?:las|los|la|el|una|un)\b)?""" +
            """(?:\s+(?:musica|canciones|cancion|temas|tema|disco|album)\b)?""" +
            """(?:\s+(?:del|de)\b)?\s*(.*)$""",
    )
    private val llamar = Regex("""^(?:llama|llamar|llamale|llamame|marca|marcale)\b(?:\s+(?:al|a)\b)?\s*(.*)$""")
    private val navegar = Regex(
        """^(?:llevame|vamos|ir|irnos|navega|navegar|como llego|guiame)\b""" +
            """(?:\s+(?:al|a|hacia|hasta|para)\b)?(?:\s+(?:la|mi|el)\b)?\s*(.*)$""",
    )
    private val leerMensajes = Regex("""\b(lee|leeme|leer)\b.*\b(mensaje|mensajes|correo|correos|whatsapp)\b|\bque me (escribieron|llego)\b""")
    private val repetir = Regex("""\b(repite|repetir|repitelo|de nuevo|otra vez)\b""")
    private val si = Regex("""^(si|sip|dale|ya|claro|obvio|lee|leelo|leemelo|ok|okey|bueno|por favor|porfa|de una)\b""")
    private val no = Regex("""^(no|nop|despues|mas tarde|ahora no|deja|dejalo|nada)\b""")

    fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
            .replace(Regex("""[^a-z0-9 ]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    fun contieneActivacion(texto: String): Boolean = buscarActivacion(normalizar(texto).split(" ")) != null

    /** Lo que se dijo después de "waton", sin saludos de relleno. Null si no se dijo "waton". */
    fun textoTrasActivacion(texto: String): String? {
        val palabras = normalizar(texto).split(" ").filter { it.isNotEmpty() }
        val fin = buscarActivacion(palabras) ?: return null
        return palabras.drop(fin).joinToString(" ").replace(relleno, "").trim()
    }

    /** Posición siguiente a la palabra de activación, o null si no está. */
    private fun buscarActivacion(palabras: List<String>): Int? {
        for (i in palabras.indices) {
            if (esActivacion(palabras[i])) return i + 1
            if (i + 1 < palabras.size && esActivacion(palabras[i] + palabras[i + 1])) return i + 2
        }
        return null
    }

    private fun esActivacion(palabra: String): Boolean {
        val base = palabra.replace(diminutivos, "")
        if (base.length < 4) return false
        return formasActivacion.any { forma -> base == forma || (base.length >= 5 && distancia(base, forma) <= 1) }
    }

    /** Distancia de edición (cuántas letras hay que cambiar, agregar o quitar). */
    internal fun distancia(a: String, b: String): Int {
        val fila = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var diagonal = fila[0]
            fila[0] = i
            for (j in 1..b.length) {
                val arriba = fila[j]
                fila[j] = minOf(fila[j] + 1, fila[j - 1] + 1, diagonal + if (a[i - 1] == b[j - 1]) 0 else 1)
                diagonal = arriba
            }
        }
        return fila[b.length]
    }

    private val coordenadas = Regex("""^\s*-?\d{1,3}(\.\d+)?\s*,\s*-?\d{1,3}(\.\d+)?\s*$""")

    /** true si el destino es «latitud,longitud» (guardado con «Usar dónde estoy ahora»). */
    fun sonCoordenadas(texto: String): Boolean = coordenadas.matches(texto)

    /** Frase corta para detener la lectura ("para", "no leas", "silencio"…). */
    fun esDetener(texto: String): Boolean {
        val n = normalizar(texto)
        return n.isNotEmpty() && n.split(" ").size <= MAX_PALABRAS_DETENER && detener.containsMatchIn(n)
    }

    fun respuestaSiNo(texto: String): Orden? {
        val n = normalizar(texto)
        return when {
            no.containsMatchIn(n) -> Orden.No
            si.containsMatchIn(n) -> Orden.Si
            else -> null
        }
    }

    /** Interpreta la orden que viene después de la palabra de activación. */
    fun interpretar(orden: String): Orden {
        val n = normalizar(orden).replace(relleno, "").trim()
        if (n.isEmpty()) return Orden.Saludo

        llamar.find(n)?.let { return Orden.Llamar(it.groupValues[1].limpio()) }
        navegar.find(n)?.let { return Orden.Navegar(destino(it.groupValues[1])) }
        if (leerMensajes.containsMatchIn(n)) return Orden.LeerMensajes
        if (pausa.containsMatchIn(n)) return Orden.Pausa
        if (esDetener(n)) return Orden.Detener
        if (siguiente.containsMatchIn(n)) return Orden.Siguiente
        if (anterior.containsMatchIn(n)) return Orden.Anterior
        buscar.find(n)?.let { return Orden.BuscarMusica(it.groupValues[1].limpio()) }
        if (reanudar.containsMatchIn(n)) return Orden.Reanudar
        if (repetir.containsMatchIn(n)) return Orden.RepetirUltimo
        return Orden.Desconocida(n)
    }

    /** Una respuesta libre después de preguntar "¿qué quieres escuchar?" o "¿a quién llamo?". */
    fun consultaLibre(texto: String): String? = normalizar(texto).replace(relleno, "").trim().limpio()

    private fun destino(texto: String): String? {
        val d = texto.limpio() ?: return null
        return when (d) {
            "casa", "mi casa", "la casa" -> CASA
            "trabajo", "pega", "la pega", "oficina", "la oficina", "mi trabajo" -> TRABAJO
            else -> d
        }
    }

    private fun String.limpio(): String? = trim().takeIf { it.isNotEmpty() }

    private const val MAX_PALABRAS_DETENER = 4
}
