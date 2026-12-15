package io.github.ezequielpa4.zonda.widget

import android.content.Context
import androidx.core.content.edit

/** Marca de "actualizando" para que la ruedita gire en el widget mientras llega el dato nuevo. */
object Refreshing {
    /** Si no hay internet la consulta espera; la rueda deja de girar a lo sumo después de esto. */
    const val MAX_MS = 45_000L

    private fun prefs(context: Context) = context.getSharedPreferences("refreshing", Context.MODE_PRIVATE)

    fun start(context: Context, now: Long = System.currentTimeMillis()) = prefs(context).edit { putLong("until", now + MAX_MS) }
    fun stop(context: Context) = prefs(context).edit { remove("until") }
    fun active(context: Context, now: Long = System.currentTimeMillis()) = now < prefs(context).getLong("until", 0L)
}
