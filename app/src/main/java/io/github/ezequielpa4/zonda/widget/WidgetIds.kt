package io.github.ezequielpa4.zonda.widget

import io.github.ezequielpa4.zonda.R

// Generado por herramientas/layouts-widget.js. No editar a mano.
/** Textos de cada diseño según su color: principal o secundario. */
object WidgetIds {
    class Texts(val ink: IntArray, val soft: IntArray)

    val BY_LAYOUT: Map<String, Texts> = mapOf(
        "widget_mini" to Texts(
            intArrayOf(R.id.clock, R.id.date, R.id.temp),
            intArrayOf(R.id.place_line),
        ),
        "widget_small" to Texts(
            intArrayOf(R.id.clock, R.id.date, R.id.temp, R.id.f1_value, R.id.f2_value),
            intArrayOf(R.id.place_line, R.id.f1_label, R.id.f2_label),
        ),
        "widget_flat" to Texts(
            intArrayOf(R.id.clock, R.id.temp),
            intArrayOf(R.id.date, R.id.place_line),
        ),
        "widget_wide" to Texts(
            intArrayOf(R.id.clock, R.id.date, R.id.temp, R.id.f1_value, R.id.f2_value, R.id.f3_value, R.id.f4_value, R.id.f5_value, R.id.f6_value, R.id.f7_value, R.id.f8_value, R.id.rise, R.id.set, R.id.moon_pct),
            intArrayOf(R.id.state, R.id.place_line, R.id.f1_label, R.id.f2_label, R.id.f3_label, R.id.f4_label, R.id.f5_label, R.id.f6_label, R.id.f7_label, R.id.f8_label),
        ),
        "widget_tall" to Texts(
            intArrayOf(R.id.clock, R.id.date, R.id.temp, R.id.state, R.id.rise, R.id.set, R.id.f1_value, R.id.f2_value, R.id.f3_value, R.id.f4_value, R.id.moon_phase),
            intArrayOf(R.id.place_line, R.id.f1_label, R.id.f2_label, R.id.f3_label, R.id.f4_label, R.id.moon_pct),
        ),
        "widget_large" to Texts(
            intArrayOf(R.id.date_long, R.id.clock, R.id.temp, R.id.state, R.id.f1_value, R.id.f2_value, R.id.f3_value, R.id.f4_value, R.id.f5_value, R.id.f6_value, R.id.f7_value, R.id.f8_value, R.id.rise, R.id.set, R.id.moon_pct, R.id.moon_rise, R.id.moon_set),
            intArrayOf(R.id.place_line, R.id.f1_label, R.id.f2_label, R.id.f3_label, R.id.f4_label, R.id.f5_label, R.id.f6_label, R.id.f7_label, R.id.f8_label, R.id.sun_title, R.id.moon_phase, R.id.moon_full),
        ),
    )
}
