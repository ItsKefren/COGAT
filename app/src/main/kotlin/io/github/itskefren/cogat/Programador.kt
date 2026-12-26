package io.github.itskefren.cogat

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object Programador {

    private const val SEGUNDO_PLANO = "GameAlertsBackground"
    private const val PRIMER_PLANO = "GameAlertsForeground"
    private const val MANUAL = "GameAlertsManual"

    const val CLAVE_FORZAR = "forzar"

    private fun conRed() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Consulta periódica con la app cerrada. */
    fun programarSegundoPlano(context: Context) {
        val minutos = Ajustes(context).frecuenciaMinutos.coerceAtLeast(15)

        val trabajo = PeriodicWorkRequestBuilder<GameWorker>(
            minutos.toLong(),
            TimeUnit.MINUTES
        )
            .setConstraints(conRed())
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                SEGUNDO_PLANO,
                ExistingPeriodicWorkPolicy.UPDATE,
                trabajo
            )
    }

    fun cancelarSegundoPlano(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(SEGUNDO_PLANO)
    }

    /** Consulta automática mientras la app está abierta. */
    fun consultarEnPrimerPlano(context: Context) {
        val trabajo = OneTimeWorkRequestBuilder<GameWorker>()
            .setConstraints(conRed())
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(PRIMER_PLANO, ExistingWorkPolicy.KEEP, trabajo)
    }

    /** Botón "Actualizar ahora": también refresca las ofertas. */
    fun consultarManual(context: Context) {
        val trabajo = OneTimeWorkRequestBuilder<GameWorker>()
            .setConstraints(conRed())
            .setInputData(
                Data.Builder().putBoolean(CLAVE_FORZAR, true).build()
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(MANUAL, ExistingWorkPolicy.REPLACE, trabajo)
    }
}
