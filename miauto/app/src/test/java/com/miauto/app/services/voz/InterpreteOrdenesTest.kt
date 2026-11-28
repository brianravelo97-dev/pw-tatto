package com.miauto.app.services.voz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterpreteOrdenesTest {

    private fun orden(frase: String): Orden {
        val resto = InterpreteOrdenes.textoTrasActivacion(frase) ?: error("No detectó «waton» en: $frase")
        return InterpreteOrdenes.interpretar(resto)
    }

    @Test
    fun detectaLaPalabraDeActivacionYSusVariantes() {
        listOf(
            "Hola Waton", "waton estás?", "Guatón, llama a mamá", "hola batón", "watoncito", "oye watonsito",
            "hola wat on", "gua ton siguiente canción", "hola botón", "hola watón", "huatón", "wuaton",
        ).forEach { assertTrue(it, InterpreteOrdenes.contieneActivacion(it)) }
        listOf("hola", "llama a mamá", "el gato", "un camión", "la casa", "dato")
            .forEach { assertFalse(it, InterpreteOrdenes.contieneActivacion(it)) }
    }

    @Test
    fun saludosSinOrden() {
        assertEquals(Orden.Saludo, orden("hola waton"))
        assertEquals(Orden.Saludo, orden("waton estás?"))
        assertEquals(Orden.Saludo, orden("oye waton, ¿estás ahí?"))
    }

    @Test
    fun llamadas() {
        assertEquals(Orden.Llamar("mama"), orden("Waton llama a mamá"))
        assertEquals(Orden.Llamar("papa"), orden("waton, llámale a papá"))
        assertEquals(Orden.Llamar("juan perez"), orden("hola waton marca a Juan Pérez"))
        assertEquals(Orden.Llamar(null), orden("waton llama"))
    }

    @Test
    fun musica() {
        assertEquals(Orden.Siguiente, orden("waton siguiente canción"))
        assertEquals(Orden.Siguiente, orden("waton cambia la música"))
        assertEquals(Orden.Siguiente, orden("waton pon otra"))
        assertEquals(Orden.Anterior, orden("waton la anterior"))
        assertEquals(Orden.Pausa, orden("waton pausa"))
        assertEquals(Orden.Pausa, orden("waton para la música"))
        assertEquals(Orden.Reanudar, orden("waton dale play"))
        assertEquals(Orden.BuscarMusica("los prisioneros"), orden("waton pon música de Los Prisioneros"))
        assertEquals(Orden.BuscarMusica("bad bunny"), orden("waton busca canciones de bad bunny"))
        assertEquals(Orden.BuscarMusica(null), orden("waton busca música"))
        assertEquals(Orden.BuscarMusica("despacito"), orden("waton coloca la canción despacito"))
        assertEquals(Orden.BuscarMusica("myriam hernandez"), orden("waton colócame música de Myriam Hernández"))
    }

    @Test
    fun navegacion() {
        assertEquals(Orden.Navegar(InterpreteOrdenes.CASA), orden("waton llévame a casa"))
        assertEquals(Orden.Navegar(InterpreteOrdenes.TRABAJO), orden("waton vamos a la pega"))
        assertEquals(Orden.Navegar("costanera center"), orden("waton llévame al Costanera Center"))
    }

    @Test
    fun mensajes() {
        assertEquals(Orden.LeerMensajes, orden("waton lee mis mensajes"))
        assertEquals(Orden.LeerMensajes, orden("waton qué me escribieron"))
        assertEquals(Orden.RepetirUltimo, orden("waton repite"))
        assertEquals(Orden.Detener, orden("waton para"))
    }

    @Test
    fun detenerLecturaSinPalabraDeActivacion() {
        listOf("para", "Para de leer", "no leas", "¡Silencio!", "basta", "cállate", "deja de leer").forEach {
            assertTrue(it, InterpreteOrdenes.esDetener(it))
        }
        // Frases largas que contienen "para" no deben cortar la lectura.
        assertFalse(InterpreteOrdenes.esDetener("voy para la casa de mi abuela ahora mismo"))
        assertFalse(InterpreteOrdenes.esDetener(""))
    }

    @Test
    fun respuestasSiNo() {
        assertEquals(Orden.Si, InterpreteOrdenes.respuestaSiNo("Sí"))
        assertEquals(Orden.Si, InterpreteOrdenes.respuestaSiNo("dale, léelo"))
        assertEquals(Orden.No, InterpreteOrdenes.respuestaSiNo("no, después"))
        assertEquals(Orden.No, InterpreteOrdenes.respuestaSiNo("ahora no"))
        assertNull(InterpreteOrdenes.respuestaSiNo("mmm"))
    }

    @Test
    fun ordenConActivacionPartida() {
        assertEquals(Orden.Llamar("mama"), orden("wat on llama a mamá"))
        assertEquals(Orden.Siguiente, orden("hola gua ton siguiente canción"))
    }

    @Test
    fun coordenadas() {
        assertTrue(InterpreteOrdenes.sonCoordenadas("-33.4372,-70.6506"))
        assertTrue(InterpreteOrdenes.sonCoordenadas(" -33.43 , -70.65 "))
        assertFalse(InterpreteOrdenes.sonCoordenadas("Av. Providencia 1234, Santiago"))
    }

    @Test
    fun ordenDesconocida() {
        assertTrue(orden("waton cuéntame un chiste") is Orden.Desconocida)
    }
}
