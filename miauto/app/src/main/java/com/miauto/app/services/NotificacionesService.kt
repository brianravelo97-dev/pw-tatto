package com.miauto.app.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.miauto.app.Contenedor
import com.miauto.app.MiAutoApp
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Mensaje

/**
 * Recibe las notificaciones del teléfono.
 *  - Mensajes de WhatsApp, Telegram y SMS → lista en pantalla + lectura en voz alta.
 *  - Su existencia también habilita MediaSessionManager para controlar la música.
 */
class NotificacionesService : NotificationListenerService() {

    private val contenedor: Contenedor get() = (application as MiAutoApp).contenedor

    override fun onListenerConnected() {
        super.onListenerConnected()
        contenedor.media.iniciar()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val app = AppMensajeria.desdePaquete(this, sbn.packageName) ?: return
        val mensaje = extraerMensaje(sbn, app) ?: return

        if (contenedor.mensajes.agregar(mensaje)) contenedor.asistente.nuevoMensaje(mensaje)
    }

    private fun extraerMensaje(sbn: StatusBarNotification, app: AppMensajeria): Mensaje? {
        val n = sbn.notification ?: return null
        // Resúmenes de grupo ("3 mensajes de 2 chats"), avisos fijos y llamadas no se leen.
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (sbn.isOngoing) return null
        if (n.category == Notification.CATEGORY_CALL) return null

        if (app.esCorreo) return extraerCorreo(sbn)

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

    /** Gmail y Outlook: título = remitente, texto = asunto, texto largo = asunto + comienzo del correo. */
    private fun extraerCorreo(sbn: StatusBarNotification): Mensaje? {
        val extras = sbn.notification.extras
        val remitente = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val asunto = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        if (remitente.isNullOrEmpty() || asunto.isNullOrEmpty()) return null
        val largo = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val detalle = largo?.removePrefix(asunto)?.trim()?.takeIf { it.isNotEmpty() }
        return Mensaje(
            app = AppMensajeria.CORREO,
            remitente = remitente,
            texto = asunto,
            detalle = detalle,
            origen = AppMensajeria.nombreCorreo(sbn.packageName),
            hora = sbn.postTime,
        )
    }
}
