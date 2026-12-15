package io.github.ezequielpa4.zonda

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ezequielpa4.zonda.data.Localities
import io.github.ezequielpa4.zonda.data.TapAction
import io.github.ezequielpa4.zonda.data.ThemeId
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WidgetConfig
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.location.DeviceLocation
import io.github.ezequielpa4.zonda.ui.Choice
import io.github.ezequielpa4.zonda.ui.Labels
import io.github.ezequielpa4.zonda.ui.WidgetPreview
import io.github.ezequielpa4.zonda.ui.ZondaTheme
import io.github.ezequielpa4.zonda.widget.WidgetRenderer
import io.github.ezequielpa4.zonda.work.Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Configuración de un widget: se abre al colocarlo y desde la app.
 * La ventana deja ver el fondo de pantalla real, así las vistas previas muestran cómo queda cada tema encima.
 */
class ConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        // Si la persona vuelve atrás sin tocar "Listo", el widget queda con los ajustes de fábrica en vez de desaparecer.
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        setContent { ZondaTheme { ConfigScreen(id) { save(id, it) } } }
    }

    private fun save(id: Int, cfg: WidgetConfig) {
        WidgetSettings(this).set(id, cfg)
        AppWidgetManager.getInstance(this).updateAppWidget(id, WidgetRenderer.build(this, id))
        Scheduler.runNow(this, Trigger.APP_OPEN)
        finish()
    }
}

private const val PREVIEW_W = 356f
private const val PREVIEW_H = 228f

@Composable
private fun ConfigScreen(widgetId: Int, onDone: (WidgetConfig) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(WidgetSettings(context).get(widgetId)) }
    var opacity by remember { mutableFloatStateOf(cfg.effectiveOpacity.toFloat()) }
    var askLocation by remember { mutableStateOf(false) }
    var locationNote by remember { mutableStateOf<String?>(null) }
    val denied = stringResource(R.string.loc_denied)
    val unavailable = stringResource(R.string.loc_unavailable)

    fun useMyLocation() {
        scope.launch {
            val here = DeviceLocation.current(context)
            if (here == null) { locationNote = unavailable; return@launch }
            val near = withContext(Dispatchers.Default) { Localities.nearest(context, here.first, here.second) }
            cfg = cfg.copy(useLocation = true, place = io.github.ezequielpa4.zonda.data.Place.of(
                near?.name ?: "", here.first, here.second, near?.admin, near?.countryName()))
            locationNote = null
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) useMyLocation() else locationNote = denied
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())) {
        // Arriba, sobre el fondo de pantalla real: la vista previa grande y los temas.
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            val scale = (maxWidth.value / PREVIEW_W).coerceAtMost(1f)
            WidgetPreview(widgetId, cfg.copy(opacity = opacity.roundToInt()), PREVIEW_W, PREVIEW_H, scale)
        }
        Text(stringResource(R.string.cfg_pick_theme), color = Color.White, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp).background(Color(0x66000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeId.entries.forEach { t ->
                val selected = cfg.theme == t
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.RadioButton) {
                            cfg = cfg.copy(theme = t, opacity = null); opacity = cfg.effectiveOpacity.toFloat()
                        }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(16.dp)).then(
                            if (selected) Modifier.background(Color.Transparent).padding(0.dp) else Modifier
                        )
                    ) {
                        Surface(color = Color.Transparent, shape = RoundedCornerShape(16.dp),
                            border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null) {
                            Box(Modifier.padding(4.dp)) {
                                WidgetPreview(widgetId, cfg.copy(theme = t, opacity = null), PREVIEW_W, PREVIEW_H, 0.5f)
                            }
                        }
                    }
                    Text(
                        stringResource(Labels.THEME.getValue(t)), color = Color.White, textAlign = TextAlign.Center,
                        style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 4.dp).background(Color(0x80000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Abajo, en una hoja: el resto de los ajustes.
        Surface(shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.opacity_title, opacity.roundToInt()), style = MaterialTheme.typography.titleSmall)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0f..100f,
                    onValueChangeFinished = { cfg = cfg.copy(opacity = opacity.roundToInt()) })
                Text(stringResource(R.string.text_title), style = MaterialTheme.typography.titleSmall)
                Choice(Labels.TEXT, cfg.text) { cfg = cfg.copy(text = it) }
                Text(stringResource(R.string.text_hint), style = MaterialTheme.typography.bodySmall)

                HorizontalDivider()
                Text(stringResource(R.string.place_title), style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { cfg = cfg.copy(useLocation = false) }) {
                    RadioButton(selected = !cfg.useLocation, onClick = { cfg = cfg.copy(useLocation = false) })
                    Text(stringResource(R.string.place_fixed))
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { askLocation = true }) {
                    RadioButton(selected = cfg.useLocation, onClick = { askLocation = true })
                    Text(stringResource(R.string.place_mine))
                }
                locationNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                Text(stringResource(R.string.place_current, cfg.place.name.ifBlank { "—" }), style = MaterialTheme.typography.bodyMedium)
                if (!cfg.useLocation) PlaceSearch { cfg = cfg.copy(place = it.toPlace(), useLocation = false) }

                HorizontalDivider()
                Text(stringResource(R.string.taps_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.tap_on_clock), style = MaterialTheme.typography.labelLarge)
                Choice(Labels.TAP, cfg.tapClock) { cfg = cfg.copy(tapClock = it) }
                Text(stringResource(R.string.tap_on_date), style = MaterialTheme.typography.labelLarge)
                Choice(Labels.TAP, cfg.tapDate) { cfg = cfg.copy(tapDate = it) }
                Text(stringResource(R.string.tap_on_weather), style = MaterialTheme.typography.labelLarge)
                Choice(Labels.TAP, cfg.tapWeather) { cfg = cfg.copy(tapWeather = it) }
                Text(stringResource(R.string.tap_refresh_fixed), style = MaterialTheme.typography.bodySmall)

                Button(onClick = { onDone(cfg.copy(opacity = opacity.roundToInt())) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(stringResource(R.string.cfg_done))
                }
            }
        }
    }

    if (askLocation) {
        AlertDialog(
            onDismissRequest = { askLocation = false },
            text = { Text(stringResource(R.string.loc_explain)) },
            confirmButton = {
                TextButton(onClick = {
                    askLocation = false
                    if (DeviceLocation.granted(context)) useMyLocation() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) { Text(stringResource(R.string.loc_continue)) }
            },
            dismissButton = { TextButton(onClick = { askLocation = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Búsqueda de localidad: filtra mientras se escribe, sobre la lista que viene en la app. */
@Composable
fun PlaceSearch(onPick: (Localities.Entry) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Localities.Entry>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    // La lista se carga apenas se abre la pantalla, así la primera búsqueda es inmediata.
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { Localities.load(context) } }
    LaunchedEffect(query) {
        searching = true
        results = withContext(Dispatchers.Default) { Localities.search(context, query, 12) }
        searching = false
    }
    OutlinedTextField(
        value = query, onValueChange = { query = it }, singleLine = true,
        label = { Text(stringResource(R.string.place_search)) }, modifier = Modifier.fillMaxWidth(),
    )
    if (query.length >= 2 && results.isEmpty() && !searching) Text(stringResource(R.string.place_none), style = MaterialTheme.typography.bodySmall)
    results.forEach { e ->
        Text(
            e.label(), style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onPick(e); query = "" }.padding(vertical = 10.dp, horizontal = 4.dp),
        )
    }
}
