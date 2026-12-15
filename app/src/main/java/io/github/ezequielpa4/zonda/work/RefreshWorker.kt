package io.github.ezequielpa4.zonda.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WeatherConfig

/** Una actualización. Si falla, WorkManager reintenta con esperas que crecen. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val trigger = runCatching { Trigger.valueOf(inputData.getString(KEY_TRIGGER) ?: "") }.getOrDefault(Trigger.BACKGROUND)
        val out = WeatherCenter.refresh(applicationContext, trigger)
        // Un toque manual no se reintenta: si falló, ya se muestra lo guardado.
        return if (out.fresh || trigger != Trigger.BACKGROUND || runAttemptCount >= WeatherConfig.MAX_RETRIES) Result.success() else Result.retry()
    }

    companion object { const val KEY_TRIGGER = "trigger" }
}
