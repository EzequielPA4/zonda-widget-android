package io.github.ezequielpa4.zonda.ui

import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.HourFormat
import io.github.ezequielpa4.zonda.data.TapAction
import io.github.ezequielpa4.zonda.data.TempUnit
import io.github.ezequielpa4.zonda.data.TextMode
import io.github.ezequielpa4.zonda.data.ThemeId
import io.github.ezequielpa4.zonda.data.WindUnit

/** Nombres en pantalla de cada opción, desde los recursos de texto. */
object Labels {
    val THEME = mapOf(
        ThemeId.SMOKED_GLASS to R.string.theme_smoked, ThemeId.TRANSPARENT to R.string.theme_transparent,
        ThemeId.ADAPTIVE to R.string.theme_adaptive, ThemeId.BORDO to R.string.theme_bordo,
        ThemeId.OLED to R.string.theme_oled, ThemeId.LIGHT to R.string.theme_light,
    )
    val TEXT = mapOf(TextMode.AUTO to R.string.text_auto, TextMode.LIGHT to R.string.text_light, TextMode.DARK to R.string.text_dark)
    val TAP = mapOf(
        TapAction.ALARMS to R.string.tap_alarms, TapAction.CALENDAR to R.string.tap_calendar, TapAction.APP to R.string.tap_app,
        TapAction.REFRESH to R.string.tap_refresh, TapAction.NONE to R.string.tap_none,
    )
    val TEMP = mapOf(TempUnit.C to R.string.unit_c, TempUnit.F to R.string.unit_f)
    val WIND = mapOf(WindUnit.KMH to R.string.unit_kmh, WindUnit.MS to R.string.unit_ms, WindUnit.MPH to R.string.unit_mph, WindUnit.KNOTS to R.string.unit_kt)
    val HOUR = mapOf(HourFormat.AUTO to R.string.hour_auto, HourFormat.H24 to R.string.hour_24, HourFormat.H12 to R.string.hour_12)
}
