package io.github.ezequielpa4.zonda

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.ezequielpa4.zonda.data.AppSettings
import io.github.ezequielpa4.zonda.data.DEFAULT_PLACE
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.diag.DiagReport
import io.github.ezequielpa4.zonda.diag.Diagnostics
import io.github.ezequielpa4.zonda.location.DeviceLocation
import io.github.ezequielpa4.zonda.ui.Choice
import io.github.ezequielpa4.zonda.ui.Labels
import io.github.ezequielpa4.zonda.ui.PlacePicker
import io.github.ezequielpa4.zonda.ui.WidgetPreview
import io.github.ezequielpa4.zonda.ui.ZondaTheme
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider
import io.github.ezequielpa4.zonda.work.Scheduler
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Scheduler.ensure(this)
        setContent { ZondaTheme { ZondaApp() } }
    }
}

private enum class Screen { HOME, FAQ, BATTERY, ABOUT }

@Composable
private fun ZondaApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }
    Scaffold { inner ->
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (screen) {
                Screen.HOME -> Home { screen = it }
                Screen.FAQ -> Faq()
                Screen.BATTERY -> Battery()
                Screen.ABOUT -> About()
            }
            if (screen != Screen.HOME) TextButton(onClick = { screen = Screen.HOME }) { Text(stringResource(R.string.back)) }
        }
    }
}

@Composable
private fun Home(go: (Screen) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var forecast by remember { mutableStateOf<Forecast?>(null) }
    var report by remember { mutableStateOf<DiagReport?>(null) }
    var busy by remember { mutableStateOf(false) }
    // Cambia al volver de la configuración, para redibujar las miniaturas.
    var round by remember { mutableIntStateOf(0) }
    var units by remember { mutableStateOf(AppSettings(context).units) }

    suspend fun reload(trigger: Trigger?) {
        busy = true
        if (trigger != null) WeatherCenter.refresh(context, trigger)
        val place = WeatherCenter.places(context).firstOrNull() ?: DEFAULT_PLACE
        forecast = WeatherCenter.repository(context).cached(place)
        report = Diagnostics.collect(context)
        busy = false
        round++
    }
    // Al abrir la app: primero la ubicación (si algún widget la usa) y después el clima.
    // Acá sí puede entrar MET Norway si Open-Meteo falla.
    LaunchedEffect(Unit) {
        reload(null)
        DeviceLocation.updateWidgets(context)
        reload(Trigger.APP_OPEN)
    }
    // Al volver a la app (por ejemplo, después de tocar la ruedita del widget) se releen los datos guardados.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { reload(null) } }

    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
    Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.titleMedium)
    forecast?.let { NowCard(it) }

    Text(stringResource(R.string.widgets_title), style = MaterialTheme.typography.titleLarge)
    val ids = remember(round) { WeatherCenter.widgetIds(context).toList() }
    if (ids.isEmpty()) Text(stringResource(R.string.home_add_widget), style = MaterialTheme.typography.bodyMedium)
    val settings = remember { WidgetSettings(context) }
    ids.forEachIndexed { i, id ->
        val cfg = remember(round, id) { settings.get(id) }
        Card(Modifier.fillMaxWidth().clickable { openConfig(context, id) }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WidgetPreview(id, cfg, 356f, 228f, 0.4f, key = round)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.widget_n, i + 1), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Labels.THEME.getValue(cfg.theme)), style = MaterialTheme.typography.bodyMedium)
                    Text((if (cfg.useLocation) "⌖ " else "") + cfg.place.name, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { openConfig(context, id) }) { Text(stringResource(R.string.edit)) }
                }
            }
        }
    }
    Button(onClick = { addWidget(context) }) { Text(stringResource(R.string.add_widget)) }

    HorizontalDivider()
    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
    fun saveUnits(u: io.github.ezequielpa4.zonda.data.Units) {
        units = u; AppSettings(context).units = u; ZondaWidgetProvider.updateAll(context); round++
    }
    // El lugar, para todos los widgets a la vez (cada widget también se puede cambiar desde Editar).
    Text(stringResource(R.string.settings_place), style = MaterialTheme.typography.labelLarge)
    val first = remember(round) { WeatherCenter.widgetIds(context).firstOrNull()?.let { WidgetSettings(context).get(it) } }
    var place by remember { mutableStateOf(first?.place ?: AppSettings(context).place) }
    var mine by remember { mutableStateOf(first?.useLocation ?: AppSettings(context).useLocation) }
    PlacePicker(place, mine) { p, m ->
        place = p; mine = m
        AppSettings(context).let { it.place = p; it.useLocation = m }
        val ws = WidgetSettings(context)
        WeatherCenter.widgetIds(context).forEach { id -> ws.set(id, ws.get(id).copy(place = p, useLocation = m)) }
        ZondaWidgetProvider.updateAll(context)
    }
    // Se consulta el clima del lugar nuevo un momento después del último cambio.
    LaunchedEffect(place.key) {
        if (first != null && place.key != first.place.key) {
            kotlinx.coroutines.delay(1_500)
            reload(Trigger.APP_OPEN)
        }
    }
    Text(stringResource(R.string.settings_temp), style = MaterialTheme.typography.labelLarge)
    Choice(Labels.TEMP, units.temp) { saveUnits(units.copy(temp = it)) }
    Text(stringResource(R.string.settings_wind), style = MaterialTheme.typography.labelLarge)
    Choice(Labels.WIND, units.wind) { saveUnits(units.copy(wind = it)) }
    Text(stringResource(R.string.settings_hour), style = MaterialTheme.typography.labelLarge)
    Choice(Labels.HOUR, units.hour) { saveUnits(units.copy(hour = it)) }

    HorizontalDivider()
    if (Diagnostics.isRestricted(context)) Text(stringResource(R.string.battery_warning), color = MaterialTheme.colorScheme.error)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { go(Screen.FAQ) }) { Text(stringResource(R.string.faq_title)) }
        OutlinedButton(onClick = { go(Screen.BATTERY) }) { Text(stringResource(R.string.battery_title)) }
    }
    OutlinedButton(onClick = { go(Screen.ABOUT) }) { Text(stringResource(R.string.about_title)) }

    HorizontalDivider()
    Text(stringResource(R.string.diag_title), style = MaterialTheme.typography.titleLarge)
    report?.rows?.forEach { (k, v) ->
        Column {
            Text(k, style = MaterialTheme.typography.labelMedium)
            Text(v, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(enabled = !busy, onClick = { scope.launch { reload(Trigger.MANUAL_REFRESH) } }) {
            Text(stringResource(if (busy) R.string.diag_updating else R.string.diag_refresh))
        }
        val title = stringResource(R.string.diag_title)
        val copied = stringResource(R.string.diag_copied)
        OutlinedButton(onClick = {
            report?.let {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText(title, it.asText("ZONDA widget · $title")))
                Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            }
        }) { Text(stringResource(R.string.diag_copy)) }
    }
}

private fun openConfig(context: android.content.Context, id: Int) {
    context.startActivity(Intent(context, ConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
}

/** Le pide al launcher que agregue un widget; si no puede, se explica cómo hacerlo a mano. */
private fun addWidget(context: android.content.Context) {
    val m = AppWidgetManager.getInstance(context)
    if (!m.isRequestPinAppWidgetSupported || !m.requestPinAppWidget(ComponentName(context, ZondaWidgetProvider::class.java), null, null)) {
        Toast.makeText(context, R.string.home_add_widget, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun NowCard(f: Forecast) {
    val context = LocalContext.current
    val u = AppSettings(context).units
    val sd = stringResource(R.string.no_data)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.home_now, f.place.name), style = MaterialTheme.typography.labelLarge)
            Text("${u.temp(f.current.temperature)}${u.tempSymbol} · ${stringResource(f.current.condition.label)}",
                style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_feels,
                f.current.apparentTemperature?.let { "${u.temp(it)}°" } ?: sd,
                f.current.humidity?.let { "${it.roundToInt()} %" } ?: sd,
                f.current.windSpeedKmh?.let { u.wind(it) } ?: sd), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_source, Diagnostics.sourceText(context, f.source)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Faq() {
    Text(stringResource(R.string.faq_title), style = MaterialTheme.typography.headlineSmall)
    val q = stringArrayResource(R.array.faq_q)
    val a = stringArrayResource(R.array.faq_a)
    q.indices.forEach { i ->
        var open by remember { mutableStateOf(false) }
        Card(Modifier.fillMaxWidth().clickable { open = !open }) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(q[i], style = MaterialTheme.typography.titleSmall)
                if (open) Text(a.getOrElse(i) { "" }, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Battery() {
    val context = LocalContext.current
    Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(R.string.battery_state, Diagnostics.battery(context)), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.battery_data_state, Diagnostics.dataSaver(context)), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.battery_intro), style = MaterialTheme.typography.bodyMedium)
    stringArrayResource(R.array.battery_steps).forEachIndexed { i, s -> Text("${i + 1}. $s", style = MaterialTheme.typography.bodyMedium) }
    Button(onClick = {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }) { Text(stringResource(R.string.battery_open_app)) }
    Text(stringResource(R.string.battery_data_intro), style = MaterialTheme.typography.bodyMedium)
    OutlinedButton(onClick = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
        }
    }) { Text(stringResource(R.string.battery_open_data)) }
}

@Composable
private fun About() {
    val context = LocalContext.current
    Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineSmall)
    Text("${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodyMedium)
    val url = stringResource(R.string.about_code_url)
    TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }) { Text(url) }
    Text(stringResource(R.string.about_credits_title), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(R.string.about_credits), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyMedium)
}
