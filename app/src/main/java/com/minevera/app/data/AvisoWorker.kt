package com.minevera.app.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.minevera.app.MiNeveraApp
import java.util.concurrent.TimeUnit

/**
 * Trabajo periódico (cada 12 h) que revisa la nevera y lanza avisos de caducidad.
 * WorkManager lo reprograma automáticamente tras reiniciar el teléfono.
 */
class AvisoWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? MiNeveraApp ?: return Result.success()
        return try {
            app.repositorio.revisarAvisos()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object PlanificadorAvisos {
    private const val TRABAJO_PERIODICO = "minevera_avisos_periodicos"
    private const val TRABAJO_INMEDIATO = "minevera_avisos_inmediatos"

    fun programar(context: Context) {
        val peticion = PeriodicWorkRequestBuilder<AvisoWorker>(
            12, TimeUnit.HOURS,
            2, TimeUnit.HOURS
        )
            .setInitialDelay(6, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(TRABAJO_PERIODICO, ExistingPeriodicWorkPolicy.UPDATE, peticion)
    }

    fun cancelar(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(TRABAJO_PERIODICO)
        wm.cancelUniqueWork(TRABAJO_INMEDIATO)
    }

    /** Comprobación inmediata (al abrir la app o al añadir/editar un alimento). */
    fun revisarAhora(context: Context) {
        val peticion = OneTimeWorkRequestBuilder<AvisoWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(TRABAJO_INMEDIATO, ExistingWorkPolicy.REPLACE, peticion)
    }

    fun aplicarAjustes(context: Context, ajustes: Ajustes) {
        if (ajustes.avisosActivados) {
            programar(context)
            revisarAhora(context)
        } else {
            cancelar(context)
            Notificaciones.cancelarTodas(context)
        }
    }
}
