package com.minevera.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.minevera.app.MainActivity
import com.minevera.app.R

/** Canal, permisos y construcción de las notificaciones locales de caducidad. */
object Notificaciones {

    const val CANAL_AVISOS = "avisos_caducidad"
    const val EXTRA_ALIMENTO_ID = "alimento_id"
    private const val ID_PRUEBA = 999_001

    fun crearCanal(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CANAL_AVISOS) != null) return
        val canal = NotificationChannel(
            CANAL_AVISOS,
            "Avisos de caducidad",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Te avisa cuando un alimento de tu nevera está a punto de caducar."
            enableVibration(true)
        }
        manager.createNotificationChannel(canal)
    }

    /** Permiso runtime de Android 13+ (POST_NOTIFICATIONS). */
    fun permisoConcedido(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Si el usuario ha desactivado las notificaciones de la app en los ajustes del sistema. */
    fun notificacionesHabilitadasEnSistema(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun puedeNotificar(context: Context): Boolean =
        permisoConcedido(context) && notificacionesHabilitadasEnSistema(context)

    fun mostrarAvisoCaducidad(context: Context, alimento: Alimento, caducidad: Caducidad) {
        val cuando = when (caducidad.diasRestantes) {
            0L -> "caduca hoy"
            1L -> "caduca mañana"
            else -> "caduca en ${caducidad.diasRestantes} días"
        }
        val titulo = "${alimento.nombre}: $cuando"
        val cuerpo = when (caducidad.diasRestantes) {
            0L -> "Consúmelo cuanto antes. Toca para ver cómo conservarlo y aprovecharlo."
            1L -> "Te queda 1 día. Toca para ver cómo conservarlo y aprovecharlo."
            else -> "Te quedan ${caducidad.diasRestantes} días. Toca para ver cómo conservarlo y aprovecharlo."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_ALIMENTO_ID, alimento.id)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            alimento.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, CANAL_AVISOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF4FC3F7.toInt())
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alimento.id.hashCode(), notificacion)
        } catch (_: SecurityException) {
            // El permiso se ha revocado entre la comprobación y el envío: no hay nada que hacer.
        }
    }

    /** Notificación inmediata para comprobar desde Ajustes que los avisos llegan bien. */
    fun mostrarPrueba(context: Context) {
        if (!puedeNotificar(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(context, CANAL_AVISOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Los avisos funcionan")
            .setContentText("Así te avisaré cuando un alimento esté a punto de caducar.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Así te avisaré cuando un alimento esté a punto de caducar. Puedes cambiar la antelación (1 o 2 días) en Ajustes."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF4FC3F7.toInt())
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID_PRUEBA, notificacion)
        } catch (_: SecurityException) {
        }
    }

    /** Quita el aviso de caducidad de un alimento concreto (por ejemplo, al eliminarlo). */
    fun cancelarAviso(context: Context, alimentoId: String) {
        try {
            NotificationManagerCompat.from(context).cancel(alimentoId.hashCode())
        } catch (_: SecurityException) {
        }
    }

    fun cancelarTodas(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancelAll()
        } catch (_: SecurityException) {
        }
    }
}
