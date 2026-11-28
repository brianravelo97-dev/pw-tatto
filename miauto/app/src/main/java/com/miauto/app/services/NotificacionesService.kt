package com.miauto.app.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.miauto.app.Contenedor
import com.miauto.app.MiAutoApp
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Preferencias
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Recibe las notificaciones del teléfono.
 *  - Mensajes de WhatsApp, Telegram y SMS → lista en pantalla + lectura en voz alta.
 *  - Su existencia también habilita MediaSessionManager para controlar la música.
 */
class NotificacionesService : NotificationListenerService() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val contenedor: Contenedor get() = (application as MiAutoApp).contenedor

    @Volatile
    private var preferencias = Preferencias()

    override fun onCreate() {
        super.onCreate()
        alcance.launch {
            contenedor.preferencias.preferencias.collect { preferencias = it }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        contenedor.media.iniciar()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val app = AppMensajeria.desdePaquete(this, sbn.packageName) ?: return
        val mensaje = extraerMensaje(sbn, app) ?: return

        val esNuevo = contenedor.mensajes.agregar(mensaje)
        if (esNuevo && preferencias.lecturaActiva && app in preferencias.appsLeidas) {
            contenedor.lectorVoz.leer(mensaje.textoParaLeer())
        }
    }

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }

    private fun extraerMensaje(sbn: StatusBarNotification, app: AppMensajeria): Mensaje? {
        val n = sbn.notification ?: return null
        // Resúmenes de grupo ("3 mensajes de 2 chats"), avisos fijos y llamadas no se leen.
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (sbn.isOngoing) return null
        if (n.category == Notification.CATEGORY_CALL) return null

        val estilo = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        val ultimo = estilo?.messages?.lastOrNull()

        val remitente: String?
        val texto: String?
        val conversacion: String?
        if (estilo != null && ultimo != null) {
            // Sin "person" = mensaje enviado por mí mismo: no se lee.
            remitente = ultimo.person?.name?.toString() ?: return null
            texto = ultimo.text?.toString()
            conversacion = estilo.conversationTitle?.toString()
        } else {
            val extras = n.extras
            remitente = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            texto = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            conversacion = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
        }

        if (remitente.isNullOrBlank() || texto.isNullOrBlank()) return null
        val nombre = remitente.trim()
        return Mensaje(
            app = app,
            remitente = nombre,
            texto = texto.trim(),
            conversacion = conversacion?.trim()?.takeIf { it.isNotEmpty() && it != nombre },
            hora = sbn.postTime,
        )
    }
}
