package io.github.ezequielpa4.zonda.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WeatherConfig
import java.util.concurrent.TimeUnit

/** Programa las actualizaciones con WorkManager, sin servicios permanentes. */
object Scheduler {
    const val PERIODIC = "zonda-periodica"
    const val NOW = "zonda-ahora"

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun periodic() = PeriodicWorkRequestBuilder<RefreshWorker>(WeatherConfig.UPDATE_EVERY_MINUTES, TimeUnit.MINUTES)
        .setConstraints(online)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
        .setInputData(workDataOf(RefreshWorker.KEY_TRIGGER to Trigger.BACKGROUND.name))
        .build()

    /**
     * Se llama al abrir la app, al reiniciar, al actualizar la app, al cambiar la hora y desde el widget.
     * Deja la periódica programada y, si hace más de 3 h que no hay datos nuevos, la reprograma
     * y pide una actualización apenas haya internet.
     */
    fun ensure(context: Context, now: Long = System.currentTimeMillis()) {
        val wm = WorkManager.getInstance(context)
        val last = WeatherCenter.store(context).loadStatus().lastSuccessAt
        val stale = last == null || now - last > WeatherConfig.SELF_HEAL_AFTER_MS
        wm.enqueueUniquePeriodicWork(
            PERIODIC,
            if (stale && last != null) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            periodic(),
        )
        if (stale) runNow(context, Trigger.BACKGROUND, replace = false)
    }

    /** Actualización inmediata: al tocar refrescar o al abrir la app. */
    fun runNow(context: Context, trigger: Trigger, replace: Boolean = true) {
        val req = OneTimeWorkRequestBuilder<RefreshWorker>()
            .setInputData(workDataOf(RefreshWorker.KEY_TRIGGER to trigger.name))
            // Siempre con internet como condición: Android solo deja usar la red a las tareas que la piden.
            // Sin eso, con la app cerrada la consulta salía sin conexión y se mostraba lo guardado.
            .setConstraints(online)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW, if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
    }

    /** Un redibujo sin red, por si la actualización quedó esperando internet. */
    fun redrawLater(context: Context, delayMs: Long) {
        val req = OneTimeWorkRequestBuilder<RedrawWorker>()
            .setInitialDelay(delayMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("redraw", ExistingWorkPolicy.REPLACE, req)
    }
}
