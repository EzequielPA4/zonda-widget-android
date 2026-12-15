package io.github.ezequielpa4.zonda

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ezequielpa4.zonda.data.DEFAULT_PLACE
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.diag.DiagReport
import io.github.ezequielpa4.zonda.diag.Diagnostics
import io.github.ezequielpa4.zonda.work.Scheduler
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Scheduler.ensure(this)
        setContent { ZondaApp() }
    }
}

@Composable
private fun ZondaApp() {
    val context = LocalContext.current
    val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val scope = rememberCoroutineScope()
    var forecast by remember { mutableStateOf<Forecast?>(null) }
    var report by remember { mutableStateOf<DiagReport?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun reload(trigger: Trigger?) {
        busy = true
        if (trigger != null) WeatherCenter.refresh(context, trigger)
        val place = WeatherCenter.places(context).firstOrNull() ?: DEFAULT_PLACE
        forecast = WeatherCenter.repository(context).cached(place)
        report = Diagnostics.collect(context)
        busy = false
    }
    // Al abrir la app se actualiza (acá sí puede entrar MET Norway si Open-Meteo falla).
    LaunchedEffect(Unit) { reload(null); reload(Trigger.APP_OPEN) }

    MaterialTheme(colorScheme = scheme) {
        Scaffold { inner ->
            Column(
                modifier = Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.titleMedium)
                forecast?.let { f -> NowCard(f) }
                Text(stringResource(R.string.widgets_title), style = MaterialTheme.typography.titleLarge)
                ThemeSection()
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
                                .setPrimaryClip(ClipData.newPlainText(title, it.asText("ZONDA · $title")))
                            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(stringResource(R.string.diag_copy)) }
                }
            }
        }
    }
}

@Composable
private fun NowCard(f: Forecast) {
    val context = LocalContext.current
    val sd = stringResource(R.string.no_data)
    fun n(v: Double?, unit: String) = v?.let { "${it.roundToInt()}$unit" } ?: sd
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.home_now, f.place.name), style = MaterialTheme.typography.labelLarge)
            Text("${f.current.temperature.roundToInt()}° · ${stringResource(f.current.condition.label)}",
                style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_feels, n(f.current.apparentTemperature, "°"), n(f.current.humidity, " %"),
                n(f.current.windSpeedKmh, " km/h")), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_source, Diagnostics.sourceText(context, f.source)), style = MaterialTheme.typography.bodySmall)
        }
    }
}
