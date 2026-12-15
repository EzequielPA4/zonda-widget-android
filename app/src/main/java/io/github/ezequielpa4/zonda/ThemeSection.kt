package io.github.ezequielpa4.zonda

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ezequielpa4.zonda.data.TextMode
import io.github.ezequielpa4.zonda.data.ThemeId
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider
import kotlin.math.roundToInt

private val THEME_NAMES = mapOf(
    ThemeId.SMOKED_GLASS to R.string.theme_smoked, ThemeId.TRANSPARENT to R.string.theme_transparent,
    ThemeId.ADAPTIVE to R.string.theme_adaptive, ThemeId.BORDO to R.string.theme_bordo,
    ThemeId.OLED to R.string.theme_oled, ThemeId.LIGHT to R.string.theme_light,
)
private val TEXT_NAMES = mapOf(TextMode.AUTO to R.string.text_auto, TextMode.LIGHT to R.string.text_light, TextMode.DARK to R.string.text_dark)

/** Los widgets colocados, cada uno con su tema, opacidad y color de texto. Los cambios se ven al instante en la pantalla. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeSection() {
    val context = LocalContext.current
    val ids = remember {
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, ZondaWidgetProvider::class.java)).toList()
    }
    if (ids.isEmpty()) {
        Text(stringResource(R.string.home_add_widget), style = MaterialTheme.typography.bodyMedium)
        return
    }
    val settings = remember { WidgetSettings(context) }
    ids.forEachIndexed { index, id ->
        var cfg by remember { mutableStateOf(settings.get(id)) }
        var opacity by remember { mutableFloatStateOf(cfg.effectiveOpacity.toFloat()) }
        fun save(new: io.github.ezequielpa4.zonda.data.WidgetConfig) {
            cfg = new; settings.set(id, new); ZondaWidgetProvider.updateAll(context)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.widget_n, index + 1, cfg.place.name), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeId.entries.forEach { t ->
                        FilterChip(selected = cfg.theme == t, label = { Text(stringResource(THEME_NAMES.getValue(t))) }, onClick = {
                            // Al cambiar de tema vuelve la opacidad de fábrica de ese tema.
                            val n = cfg.copy(theme = t, opacity = null); opacity = n.effectiveOpacity.toFloat(); save(n)
                        })
                    }
                }
                Text(stringResource(R.string.opacity_title, opacity.roundToInt()), style = MaterialTheme.typography.labelLarge)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0f..100f,
                    onValueChangeFinished = { save(cfg.copy(opacity = opacity.roundToInt())) })
                Text(stringResource(R.string.text_title), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextMode.entries.forEach { m ->
                        FilterChip(selected = cfg.text == m, label = { Text(stringResource(TEXT_NAMES.getValue(m))) },
                            onClick = { save(cfg.copy(text = m)) })
                    }
                }
            }
        }
    }
}
