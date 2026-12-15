package io.github.ezequielpa4.zonda.widget

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import io.github.ezequielpa4.zonda.R

/**
 * Colores de un tema. La distribución es la misma en todos; solo cambian estos valores.
 * En la etapa 4 se suman los demás temas, la opacidad y el color de texto.
 */
data class WidgetTheme(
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
    @param:DrawableRes val background: Int,
    @param:DrawableRes val pane: Int,
) {
    companion object {
        /** Vidrio ahumado: el diseño original, en los tonos del fondo de pantalla de referencia. */
        val SMOKED_GLASS = WidgetTheme(
            ink = 0xFFFFFFFF.toInt(), soft = 0xFFE9DFD2.toInt(), rim = 0xFFA08C72.toInt(),
            cloud = 0xFFE3E8F0.toInt(), cloudBack = 0xFFB9C1CE.toInt(), accent = 0xFFFFCF66.toInt(),
            moonShade = 0xFF4A5568.toInt(), arcFrom = 0xFFFFD27A.toInt(), arcTo = 0xFFFF8C5A.toInt(),
            tail = 0xFFB8A68E.toInt(), dotHole = 0xFF2B2A35.toInt(),
            background = R.drawable.widget_glass_bg, pane = R.drawable.widget_glass_pane,
        )
    }
}
