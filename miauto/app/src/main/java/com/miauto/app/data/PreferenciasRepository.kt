package com.miauto.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Favorito
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.data.modelo.PreferenciasDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Guarda y lee las preferencias del usuario con DataStore. */
class PreferenciasRepository(context: Context) {

    private val store = context.applicationContext.dataStore

    private object Claves {
        val LECTURA = booleanPreferencesKey("lectura_activa")
        val APPS = stringSetPreferencesKey("apps_leidas")
        val ESCUCHAR_WATON = booleanPreferencesKey("escuchar_waton")
        val NAVEGADOR = stringPreferencesKey("navegador")
        val CASA = stringPreferencesKey("direccion_casa")
        val TRABAJO = stringPreferencesKey("direccion_trabajo")
        val AUTO_DIRECCION = stringPreferencesKey("auto_direccion")
        val AUTO_NOMBRE = stringPreferencesKey("auto_nombre")
        val ABRIR_AL_CONECTAR = booleanPreferencesKey("abrir_al_conectar")
        fun favNombre(i: Int) = stringPreferencesKey("fav_${i}_nombre")
        fun favNumero(i: Int) = stringPreferencesKey("fav_${i}_numero")
    }

    val preferencias: Flow<Preferencias> = store.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { p ->
            val defecto = Preferencias()
            Preferencias(
                lecturaActiva = p[Claves.LECTURA] ?: defecto.lecturaActiva,
                appsLeidas = p[Claves.APPS]
                    ?.mapNotNull { nombre -> AppMensajeria.entries.firstOrNull { it.name == nombre } }
                    ?.toSet()
                    ?: defecto.appsLeidas,
                escucharWaton = p[Claves.ESCUCHAR_WATON] ?: defecto.escucharWaton,
                navegador = Navegador.entries.firstOrNull { it.name == p[Claves.NAVEGADOR] } ?: defecto.navegador,
                direccionCasa = p[Claves.CASA] ?: "",
                direccionTrabajo = p[Claves.TRABAJO] ?: "",
                autoDireccion = p[Claves.AUTO_DIRECCION],
                autoNombre = p[Claves.AUTO_NOMBRE],
                abrirAlConectar = p[Claves.ABRIR_AL_CONECTAR] ?: defecto.abrirAlConectar,
                favoritos = List(PreferenciasDefaults.FAVORITOS) { i ->
                    Favorito(p[Claves.favNombre(i)] ?: "", p[Claves.favNumero(i)] ?: "")
                },
            )
        }

    suspend fun actualizarLectura(activa: Boolean) {
        store.edit { it[Claves.LECTURA] = activa }
    }

    suspend fun actualizarEscucharWaton(escuchar: Boolean) {
        store.edit { it[Claves.ESCUCHAR_WATON] = escuchar }
    }

    suspend fun alternarApp(app: AppMensajeria, leer: Boolean) {
        store.edit { p ->
            val actuales = p[Claves.APPS] ?: AppMensajeria.entries.map { it.name }.toSet()
            p[Claves.APPS] = if (leer) actuales + app.name else actuales - app.name
        }
    }

    suspend fun actualizarNavegador(navegador: Navegador) {
        store.edit { it[Claves.NAVEGADOR] = navegador.name }
    }

    suspend fun actualizarDirecciones(casa: String, trabajo: String) {
        store.edit {
            it[Claves.CASA] = casa.trim()
            it[Claves.TRABAJO] = trabajo.trim()
        }
    }

    suspend fun actualizarAuto(direccion: String?, nombre: String?) {
        store.edit {
            if (direccion == null) {
                it.remove(Claves.AUTO_DIRECCION)
                it.remove(Claves.AUTO_NOMBRE)
            } else {
                it[Claves.AUTO_DIRECCION] = direccion
                it[Claves.AUTO_NOMBRE] = nombre ?: direccion
            }
        }
    }

    suspend fun actualizarAbrirAlConectar(abrir: Boolean) {
        store.edit { it[Claves.ABRIR_AL_CONECTAR] = abrir }
    }

    suspend fun actualizarFavoritos(favoritos: List<Favorito>) {
        store.edit { p ->
            favoritos.take(PreferenciasDefaults.FAVORITOS).forEachIndexed { i, fav ->
                p[Claves.favNombre(i)] = fav.nombre.trim()
                p[Claves.favNumero(i)] = fav.numero.trim()
            }
        }
    }
}
