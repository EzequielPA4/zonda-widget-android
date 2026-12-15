package io.github.ezequielpa4.zonda.diag

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import io.github.ezequielpa4.zonda.BuildConfig
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.Source
import io.github.ezequielpa4.zonda.data.UpdateStatus
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.location.DeviceLocation
import io.github.ezequielpa4.zonda.data.source.FetchError
import io.github.ezequielpa4.zonda.work.Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/** Lo que muestra la pantalla de diagnóstico. Nunca incluye coordenadas ni claves. */
data class DiagReport(val rows: List<Pair<String, String>>) {
    fun asText(title: String) = buildString {
        appendLine(title)
        rows.forEach { (k, v) -> appendLine("$k: $v") }
    }
}

object Diagnostics {
    fun errorText(context: Context, e: FetchError?): String = context.getString(when (e) {
        null -> return context.getString(R.string.diag_none)
        FetchError.NO_CONNECTION -> R.string.err_no_connection
        FetchError.TIMEOUT -> R.string.err_timeout
        FetchError.SERVER_ERROR -> R.string.err_server
        FetchError.RATE_LIMITED -> R.string.err_rate
        FetchError.BAD_DATA -> R.string.err_bad_data
        FetchError.BLOCKED -> R.string.err_blocked
    })

    fun sourceText(context: Context, s: Source?): String = when (s) {
        Source.OPEN_METEO -> context.getString(R.string.source_open_meteo)
        Source.MET_NORWAY -> context.getString(R.string.source_met_norway)
        Source.SAVED_FORECAST -> context.getString(R.string.source_saved)
        null -> context.getString(R.string.diag_none)
    }

    /** Si algún widget usa "mi ubicación" y si hay permiso; nunca las coordenadas. */
    private fun location(context: Context): String {
        val settings = WidgetSettings(context)
        val wanted = WeatherCenter.widgetIds(context).any { settings.get(it).useLocation }
        return context.getString(
            when {
                !wanted -> R.string.diag_loc_unused
                !DeviceLocation.granted(context) -> R.string.diag_loc_denied
                !DeviceLocation.enabled(context) -> R.string.diag_loc_off
                else -> R.string.diag_loc_ok
            }
        )
    }

    suspend fun collect(context: Context): DiagReport = withContext(Dispatchers.IO) {
        val st: UpdateStatus = WeatherCenter.store(context).loadStatus()
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        fun time(t: Long?) = t?.let { fmt.format(Date(it)) } ?: context.getString(R.string.diag_never)
        val next = runCatching {
            WorkManager.getInstance(context).getWorkInfosForUniqueWork(Scheduler.PERIODIC).get()
                .firstOrNull { it.state == WorkInfo.State.ENQUEUED }?.nextScheduleTimeMillis
        }.getOrNull()
        val errLine = if (st.lastError == null) context.getString(R.string.diag_none)
            else "${errorText(context, st.lastError)} (${sourceText(context, st.lastErrorSource)}, ${time(st.lastErrorAt)})"
        DiagReport(listOf(
            context.getString(R.string.diag_last_ok) to time(st.lastSuccessAt),
            context.getString(R.string.diag_last_try) to time(st.lastAttemptAt),
            context.getString(R.string.diag_last_error) to errLine,
            context.getString(R.string.diag_source) to sourceText(context, st.currentSource),
            context.getString(R.string.diag_next) to (next?.takeIf { it < Long.MAX_VALUE }?.let(::time) ?: context.getString(R.string.diag_unknown)),
            context.getString(R.string.diag_runs) to context.getString(R.string.diag_runs_value, st.runsOk, st.runsTotal, st.runsBackground),
            context.getString(R.string.diag_calls) to context.getString(R.string.diag_calls_value, st.callsToday, io.github.ezequielpa4.zonda.data.WeatherConfig.DAILY_CALL_CAP, st.capHits),
            context.getString(R.string.diag_permissions) to context.getString(R.string.diag_permissions_value, location(context)),
            context.getString(R.string.diag_battery) to battery(context),
            context.getString(R.string.diag_data_saver) to dataSaver(context),
            "Versión" to "${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE}",
        ))
    }

    /** Ahorro de datos: si está activo, con datos móviles el widget solo se actualiza con la app abierta. */
    fun dataSaver(context: Context): String {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        return context.getString(when (cm.restrictBackgroundStatus) {
            android.net.ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED -> R.string.diag_data_saver_on
            android.net.ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED -> R.string.diag_data_saver_allowed
            else -> R.string.diag_data_saver_off
        })
    }

    /** Si el sistema frena la app: restricción en segundo plano y grupo de espera. */
    fun battery(context: Context): String {
        val am = context.getSystemService(ActivityManager::class.java)
        val pm = context.getSystemService(PowerManager::class.java)
        val usm = context.getSystemService(UsageStatsManager::class.java)
        if (am.isBackgroundRestricted) return context.getString(R.string.diag_battery_restricted)
        if (pm.isIgnoringBatteryOptimizations(context.packageName)) return context.getString(R.string.diag_battery_unrestricted)
        val bucket = when (usm.appStandbyBucket) {
            UsageStatsManager.STANDBY_BUCKET_ACTIVE -> "activa"
            UsageStatsManager.STANDBY_BUCKET_WORKING_SET -> "de uso frecuente"
            UsageStatsManager.STANDBY_BUCKET_FREQUENT -> "frecuente"
            UsageStatsManager.STANDBY_BUCKET_RARE -> "rara"
            UsageStatsManager.STANDBY_BUCKET_RESTRICTED -> "restringida"
            else -> usm.appStandbyBucket.toString()
        }
        return context.getString(R.string.diag_battery_ok, bucket)
    }

    fun isRestricted(context: Context): Boolean =
        context.getSystemService(ActivityManager::class.java).isBackgroundRestricted ||
            context.getSystemService(UsageStatsManager::class.java).appStandbyBucket == UsageStatsManager.STANDBY_BUCKET_RESTRICTED
}
