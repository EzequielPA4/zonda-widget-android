package io.github.ezequielpa4.zonda.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.Localities
import io.github.ezequielpa4.zonda.data.Place
import io.github.ezequielpa4.zonda.location.DeviceLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Elegir el lugar: ciudad fija (buscada por nombre) o mi ubicación.
 * Se usa en la configuración de cada widget y en el menú principal (para todos a la vez).
 */
@Composable
fun PlacePicker(place: Place, useLocation: Boolean, onChange: (Place, Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ask by remember { mutableStateOf(false) }
    var looking by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val denied = stringResource(R.string.loc_denied)
    val unavailable = stringResource(R.string.loc_unavailable)

    fun near(lat: Double, lon: Double): Place {
        val n = Localities.nearest(context, lat, lon)
        return Place.of(n?.name ?: "", lat, lon, n?.admin, n?.countryName())
    }

    // Primero la última ubicación que ya conoce el teléfono (instantánea); después, si hace falta, una nueva.
    fun locate() {
        note = null
        looking = true
        onChange(place, true)
        scope.launch {
            DeviceLocation.lastKnown(context)?.let { (lat, lon) ->
                onChange(withContext(Dispatchers.Default) { near(lat, lon) }, true)
            }
            val fresh = DeviceLocation.current(context)
            looking = false
            if (fresh == null) { note = unavailable; return@launch }
            onChange(withContext(Dispatchers.Default) { near(fresh.first, fresh.second) }, true)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) locate() else { note = denied; onChange(place, false) }
    }
    fun chooseMine() {
        // Si ya hay permiso, no hace falta explicar ni preguntar nada.
        if (DeviceLocation.granted(context)) locate() else ask = true
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { note = null; onChange(place, false) }) {
        RadioButton(selected = !useLocation, onClick = { note = null; onChange(place, false) })
        Text(stringResource(R.string.place_fixed))
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { chooseMine() }) {
        RadioButton(selected = useLocation, onClick = { chooseMine() })
        Text(stringResource(R.string.place_mine))
    }
    note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.place_current, place.name.ifBlank { "—" }), style = MaterialTheme.typography.bodyMedium)
        if (looking) CircularProgressIndicator(Modifier.padding(start = 8.dp).size(16.dp), strokeWidth = 2.dp)
    }
    if (!useLocation) PlaceSearch { onChange(it.toPlace(), false) }

    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            text = { Text(stringResource(R.string.loc_explain)) },
            confirmButton = {
                TextButton(onClick = { ask = false; permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                    Text(stringResource(R.string.loc_continue))
                }
            },
            dismissButton = { TextButton(onClick = { ask = false }) { Text(stringResource(R.string.cancel)) } },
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
