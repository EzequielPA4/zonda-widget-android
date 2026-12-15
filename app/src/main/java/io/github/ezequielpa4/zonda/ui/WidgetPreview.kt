package io.github.ezequielpa4.zonda.ui

import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.ezequielpa4.zonda.data.AppSettings
import io.github.ezequielpa4.zonda.data.WidgetConfig
import io.github.ezequielpa4.zonda.widget.WidgetRenderer

/**
 * El widget de verdad, dibujado con el mismo código que en la pantalla de inicio, a escala.
 * [wDp] y [hDp] son el tamaño del widget; [scale] lo achica para las miniaturas.
 */
@Composable
fun WidgetPreview(widgetId: Int, cfg: WidgetConfig, wDp: Float, hDp: Float, scale: Float, modifier: Modifier = Modifier, key: Any? = null) {
    val context = LocalContext.current
    val units = AppSettings(context).units
    val views = remember(cfg, wDp, hDp, units, key) { WidgetRenderer.preview(context, widgetId, cfg, wDp, hDp) }
    Box(modifier.size((wDp * scale).dp, (hDp * scale).dp), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { FrameLayout(it) },
            update = { frame ->
                frame.removeAllViews()
                frame.addView(views.apply(frame.context, frame))
            },
            modifier = Modifier.requiredSize(wDp.dp, hDp.dp).graphicsLayer { scaleX = scale; scaleY = scale },
        )
    }
}
