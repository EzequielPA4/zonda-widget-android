package io.github.ezequielpa4.zonda.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.ezequielpa4.zonda.widget.Refreshing
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider

/** Redibuja el widget sin consultar nada: frena la ruedita si la actualización quedó esperando internet. */
class RedrawWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Refreshing.stop(applicationContext)
        ZondaWidgetProvider.updateAll(applicationContext)
        return Result.success()
    }
}
