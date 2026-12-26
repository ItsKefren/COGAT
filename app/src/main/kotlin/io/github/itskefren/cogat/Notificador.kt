package io.github.itskefren.cogat

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log

object Notificador {

    const val CANAL_GRATIS = "gratis_v2"
    const val CANAL_RECORDATORIOS = "game_alerts_reminders"
    const val CANAL_OFERTAS = "ofertas_v2"
    const val CANAL_SISTEMA = "game_alerts_system"

    /** Seguro de llamar varias veces. */
    fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)

        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_GRATIS,
                "Juegos gratis",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos de nuevas promociones de juegos gratis"
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_RECORDATORIOS,
                "Recordatorios",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Aviso antes de que termine una promoción gratuita"
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_OFERTAS,
                "Ofertas con descuento",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Juegos de Steam, GOG y Epic con gran descuento"
            }
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_SISTEMA,
                "Estado de la app",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Avisos si COGAT no puede leer una tienda"
            }
        )
    }

    /**
     * Si url es null, al tocar la notificación se abre la app.
     */
    fun enviar(
        context: Context,
        canal: String,
        id: Int,
        titulo: String,
        texto: String,
        url: String?
    ) {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w("GameAlerts", "Permiso de notificaciones no concedido")
            return
        }

        crearCanales(context)

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val hora = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val callado = Ajustes(context).silencioNocturno && (hora >= 22 || hora < 8)
        if (callado) manager.createNotificationChannel(
            NotificationChannel("noche", "Avisos nocturnos", NotificationManager.IMPORTANCE_LOW)
        )

        val intent = if (url != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        } else {
            Intent(context, MainActivity::class.java)
        }

        val abrir = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(context, if (callado) "noche" else canal)
            .setSmallIcon(R.drawable.ic_stat_game)
            .setColor(0xFF8B6CFF.toInt())
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(Notification.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()

        manager.notify(id, notification)
    }
}
