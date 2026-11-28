package com.miauto.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.SearchManager
import android.net.Uri
import android.provider.CallLog
import android.provider.MediaStore
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.services.voz.InterpreteOrdenes

enum class ResultadoApertura { OK, NO_INSTALADA, ERROR }

/** Abre otras apps (mapas, música, marcador) y detecta si están instaladas. */
object AppsExternas {

    const val SPOTIFY = "com.spotify.music"
    const val YOUTUBE_MUSIC = "com.google.android.apps.youtube.music"
    const val YOUTUBE = "com.google.android.youtube"

    fun instalada(context: Context, paquete: String): Boolean = try {
        context.packageManager.getPackageInfo(paquete, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun abrirApp(context: Context, paquete: String): ResultadoApertura {
        val intent = context.packageManager.getLaunchIntentForPackage(paquete) ?: return ResultadoApertura.NO_INSTALADA
        return lanzar(context, intent)
    }

    /** Abre la navegación directa hacia una dirección. */
    fun navegar(context: Context, navegador: Navegador, direccion: String): ResultadoApertura {
        if (!instalada(context, navegador.paquete)) return ResultadoApertura.NO_INSTALADA
        val esPunto = InterpreteOrdenes.sonCoordenadas(direccion)
        val destino = if (esPunto) direccion.replace(" ", "") else Uri.encode(direccion)
        val uri = when (navegador) {
            Navegador.GOOGLE_MAPS -> Uri.parse("google.navigation:q=$destino")
            Navegador.WAZE ->
                if (esPunto) Uri.parse("https://waze.com/ul?ll=$destino&navigate=yes")
                else Uri.parse("https://waze.com/ul?q=$destino&navigate=yes")
        }
        return lanzar(context, Intent(Intent.ACTION_VIEW, uri).setPackage(navegador.paquete))
    }

    /** Busca y reproduce música: Spotify si está instalada; si no, YouTube Music. */
    fun buscarMusica(context: Context, consulta: String): ResultadoApertura {
        val paquete = listOf(SPOTIFY, YOUTUBE_MUSIC).firstOrNull { instalada(context, it) }
            ?: return ResultadoApertura.NO_INSTALADA
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(SearchManager.QUERY, consulta)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            .setPackage(paquete)
        return lanzar(context, intent)
    }

    /** Historial de llamadas de la app de teléfono. */
    fun abrirRecientes(context: Context): ResultadoApertura {
        val resultado = lanzar(context, Intent(Intent.ACTION_VIEW, CallLog.Calls.CONTENT_URI))
        return if (resultado == ResultadoApertura.OK) resultado else abrirMarcador(context)
    }

    fun abrirPlayStore(context: Context, paquete: String) {
        val tienda = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$paquete"))
        if (lanzar(context, tienda) != ResultadoApertura.OK) {
            lanzar(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$paquete")))
        }
    }

    fun abrirMarcador(context: Context, numero: String? = null): ResultadoApertura {
        val uri = if (numero.isNullOrBlank()) Uri.parse("tel:") else Uri.fromParts("tel", numero, null)
        return lanzar(context, Intent(Intent.ACTION_DIAL, uri))
    }

    /** Llama directo si hay permiso; si no, abre el marcador con el número listo. */
    fun llamar(context: Context, numero: String): ResultadoApertura =
        if (Permisos.llamadas(context)) {
            lanzar(context, Intent(Intent.ACTION_CALL, Uri.fromParts("tel", numero, null)))
        } else {
            abrirMarcador(context, numero)
        }

    private fun lanzar(context: Context, intent: Intent): ResultadoApertura = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        ResultadoApertura.OK
    } catch (e: ActivityNotFoundException) {
        ResultadoApertura.NO_INSTALADA
    } catch (e: SecurityException) {
        ResultadoApertura.ERROR
    }
}
