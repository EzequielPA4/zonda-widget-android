package io.github.ezequielpa4.zonda.widget

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.TextMode
import io.github.ezequielpa4.zonda.data.ThemeId
import io.github.ezequielpa4.zonda.data.WidgetConfig

/** Colores de los textos y dibujos. */
data class Ink(
    @param:ColorInt val ink: Int,
    @param:ColorInt val soft: Int,
    @param:ColorInt val rim: Int,
    @param:ColorInt val cloud: Int,
    @param:ColorInt val cloudBack: Int,
    @param:ColorInt val accent: Int,
    @param:ColorInt val moonShade: Int,
    @param:ColorInt val arcFrom: Int,
    @param:ColorInt val arcTo: Int,
    @param:ColorInt val tail: Int,
    @param:ColorInt val dotHole: Int,
)

/**
 * Un tema ya resuelto para un widget: colores, fondo, paneles y si el texto va oscuro.
 * La distribución es la misma en todos; solo cambian estos valores.
 */
class WidgetTheme(
    val colors: Ink,
    @param:DrawableRes val background: Int,
    /** Panel interno; 0 si el tema no lleva panel. */
    @param:DrawableRes val pane: Int,
    val darkText: Boolean,
    /** 0 a 255. */
    val backgroundAlpha: Int,
    /** En el tema adaptable el texto toma colores del sistema, que cambian solos con el fondo de pantalla. */
    @param:ColorRes val inkRes: Int = 0,
    @param:ColorRes val softRes: Int = 0,
) {
    val ink get() = colors.ink
    val soft get() = colors.soft
    val rim get() = colors.rim
    val cloud get() = colors.cloud
    val cloudBack get() = colors.cloudBack
    val accent get() = colors.accent
    val moonShade get() = colors.moonShade
    val arcFrom get() = colors.arcFrom
    val arcTo get() = colors.arcTo
    val tail get() = colors.tail
    val dotHole get() = colors.dotHole

    companion object {
        private fun c(v: Long) = v.toInt()

        /** Texto claro: el del vidrio ahumado original. */
        val LIGHT_INK = Ink(c(0xFFFFFFFF), c(0xFFE9DFD2), c(0xFFA08C72), c(0xFFE3E8F0), c(0xFFB9C1CE), c(0xFFFFCF66),
            c(0xFF4A5568), c(0xFFFFD27A), c(0xFFFF8C5A), c(0xFFB8A68E), c(0xFF2B2A35))

        /** Texto oscuro, para fondos claros. */
        val DARK_INK = Ink(c(0xFF1B1F27), c(0xFF3F4652), c(0xFF9AA3AF), c(0xFF6F7B8E), c(0xFFA3ADBB), c(0xFFE89A10),
            c(0xFFC5CDD8), c(0xFFF2A516), c(0xFFE0603A), c(0xFF8A94A2), c(0xFFF4F1EC))

        private val BORDO_INK = LIGHT_INK.copy(soft = c(0xFFF0D9DE), rim = c(0xFF8C4A5E), tail = c(0xFFB48A96), dotHole = c(0xFF2A1A2B))
        private val OLED_INK = LIGHT_INK.copy(soft = c(0xFFBDBDBD), rim = c(0xFF3A3A3A), tail = c(0xFF8A8A8A),
            dotHole = c(0xFF000000), moonShade = c(0xFF3A3F47))

        /** Vidrio ahumado de fábrica, para la vista previa y las pruebas. */
        val SMOKED_GLASS = WidgetTheme(LIGHT_INK, R.drawable.widget_glass_bg, R.drawable.widget_glass_pane, false, 255)

        fun resolve(context: Context, cfg: WidgetConfig): WidgetTheme {
            val t = cfg.theme
            val dark = when (cfg.text) {
                TextMode.LIGHT -> false
                TextMode.DARK -> true
                TextMode.AUTO -> when (t) {
                    ThemeId.LIGHT -> true
                    ThemeId.TRANSPARENT -> wallpaperWantsDarkText(context)
                    else -> false
                }
            }
            val alpha = cfg.effectiveOpacity * 255 / 100
            val basePane = if (dark) R.drawable.widget_pane_dark else R.drawable.widget_pane_light
            return when (t) {
                ThemeId.SMOKED_GLASS -> WidgetTheme(if (dark) DARK_INK else LIGHT_INK, R.drawable.widget_glass_bg,
                    if (dark) basePane else R.drawable.widget_glass_pane, dark, alpha)
                ThemeId.TRANSPARENT -> WidgetTheme(if (dark) DARK_INK else LIGHT_INK,
                    if (dark) R.drawable.widget_veil_light else R.drawable.widget_veil_dark,
                    if (dark) R.drawable.widget_pane_faint_dark else R.drawable.widget_pane_faint_light, dark, alpha)
                ThemeId.BORDO -> WidgetTheme(if (dark) DARK_INK else BORDO_INK, R.drawable.widget_bordo_bg, basePane, dark, alpha)
                ThemeId.OLED -> WidgetTheme(if (dark) DARK_INK else OLED_INK, R.drawable.widget_oled_bg, basePane, dark, alpha)
                ThemeId.LIGHT -> WidgetTheme(if (dark) DARK_INK else LIGHT_INK.copy(rim = c(0xFF9AA3AF)), R.drawable.widget_light_bg,
                    basePane, dark, alpha)
                ThemeId.ADAPTIVE -> adaptive(context, dark, alpha)
            }
        }

        private fun adaptive(context: Context, dark: Boolean, alpha: Int): WidgetTheme {
            fun s(id: Int) = context.getColor(id)
            return if (!dark) {
                WidgetTheme(LIGHT_INK.copy(
                    ink = s(android.R.color.system_accent1_10), soft = s(android.R.color.system_accent2_100),
                    rim = s(android.R.color.system_accent1_400), cloud = s(android.R.color.system_accent2_50),
                    cloudBack = s(android.R.color.system_accent2_200), accent = s(android.R.color.system_accent3_200),
                    moonShade = s(android.R.color.system_neutral2_600), arcFrom = s(android.R.color.system_accent3_100),
                    arcTo = s(android.R.color.system_accent3_300), tail = s(android.R.color.system_accent2_300),
                    dotHole = s(android.R.color.system_neutral1_900),
                ), R.drawable.widget_adaptive_bg, R.drawable.widget_pane_adaptive, false, alpha,
                    android.R.color.system_accent1_10, android.R.color.system_accent2_100)
            } else {
                WidgetTheme(DARK_INK.copy(
                    ink = s(android.R.color.system_neutral1_900), soft = s(android.R.color.system_neutral2_700),
                    rim = s(android.R.color.system_accent1_300), cloud = s(android.R.color.system_accent2_500),
                    cloudBack = s(android.R.color.system_accent2_300), accent = s(android.R.color.system_accent3_500),
                    moonShade = s(android.R.color.system_neutral2_200), dotHole = s(android.R.color.system_accent2_50),
                ), R.drawable.widget_adaptive_light_bg, R.drawable.widget_pane_dark, true, alpha,
                    android.R.color.system_neutral1_900, android.R.color.system_neutral2_700)
            }
        }

        /** Android avisa si el fondo de pantalla es claro y conviene texto oscuro. Si no se sabe, texto claro. */
        fun wallpaperWantsDarkText(context: Context): Boolean = runCatching {
            val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            colors != null && (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        }.getOrDefault(false)
    }
}
