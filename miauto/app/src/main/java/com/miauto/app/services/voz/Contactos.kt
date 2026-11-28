package com.miauto.app.services.voz

import android.content.Context
import android.provider.ContactsContract
import com.miauto.app.data.modelo.Favorito
import com.miauto.app.util.Permisos

data class Contacto(val nombre: String, val numero: String)

/** Busca a quién llamar: primero en los favoritos de MiAuto y luego en los contactos del teléfono. */
object Contactos {

    fun buscar(context: Context, consulta: String, favoritos: List<Favorito>): Contacto? {
        val q = InterpreteOrdenes.normalizar(consulta).removePrefix("mi ").trim()
        if (q.isEmpty()) return null

        favoritos.filterNot { it.vacio }
            .maxByOrNull { puntaje(InterpreteOrdenes.normalizar(it.nombre), q) }
            ?.takeIf { puntaje(InterpreteOrdenes.normalizar(it.nombre), q) > 0 }
            ?.let { return Contacto(it.nombre.ifBlank { it.numero }, it.numero) }

        if (!Permisos.contactos(context)) return null
        val proyeccion = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )
        var mejor: Contacto? = null
        var mejorPuntaje = 0
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, proyeccion, null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val nombre = c.getString(0) ?: continue
                    val numero = c.getString(1) ?: continue
                    val destacado = c.getInt(2) == 1
                    val p = puntaje(InterpreteOrdenes.normalizar(nombre), q) * 2 + if (destacado) 1 else 0
                    if (p > mejorPuntaje && puntaje(InterpreteOrdenes.normalizar(nombre), q) > 0) {
                        mejorPuntaje = p
                        mejor = Contacto(nombre, numero)
                    }
                }
            }
        } catch (e: SecurityException) {
            return null
        }
        return mejor
    }

    /** 3 = igual, 2 = empieza igual, 1 = contiene la palabra, 0 = nada. */
    private fun puntaje(nombre: String, consulta: String): Int = when {
        nombre == consulta -> 3
        nombre.startsWith("$consulta ") || nombre.startsWith(consulta) -> 2
        nombre.split(" ").contains(consulta) || nombre.contains(consulta) -> 1
        else -> 0
    }
}
