package com.crazyp83.thorsetup.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crazyp83.thorsetup.data.LocalStore
import com.crazyp83.thorsetup.logic.AppGroup
import com.crazyp83.thorsetup.logic.Catalog
import com.crazyp83.thorsetup.logic.DriverFilter
import com.crazyp83.thorsetup.logic.DriverTargets
import com.crazyp83.thorsetup.logic.RemoteAsset
import com.crazyp83.thorsetup.logic.UnverifiedNotes

private val Ink = Color(0xFF121416)
private val Panel = Color(0xFF1C2126)
private val Amber = Color(0xFFE8A838)
private val Paper = Color(0xFFF4E2B8)

@Composable
fun ThorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Amber,
            onPrimary = Ink,
            background = Ink,
            surface = Panel,
            onBackground = Paper,
            onSurface = Paper,
        ),
        content = content,
    )
}

@Composable
fun ThorApp(model: SetupViewModel = viewModel()) {
    Scaffold(
        containerColor = Ink,
        bottomBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Nav("Home", model.screen == Screen.Home) { model.screen = Screen.Home }
                Nav("Drivers", model.screen == Screen.Drivers) { model.screen = Screen.Drivers }
                Nav("Apps", model.screen == Screen.Apps) { model.screen = Screen.Apps }
                Nav("Library", model.screen == Screen.Library) { model.screen = Screen.Library }
                Nav("Notes", model.screen == Screen.Notes) { model.screen = Screen.Notes }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (model.screen) {
                Screen.Home -> Home(model)
                Screen.Drivers -> Drivers(model)
                Screen.Apps -> Apps(model)
                Screen.Library -> Library(model)
                Screen.Notes -> Notes()
            }
            Log(model)
        }
    }
}

@Composable
private fun Nav(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, color = if (selected) Amber else Paper, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun Home(model: SetupViewModel) {
    Text("Thor Setup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text("Setup for the AYN Thor Max next to Argosy. Argosy stays the launcher. This app installs what Argosy does not, and copies a driver into every emulator that can take one.")
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Shizuku", fontWeight = FontWeight.Bold)
            Text(model.shizuku)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { model.grantShizuku() }, enabled = !model.busy) { Text("Grant") }
                Button(onClick = { model.refreshShizuku() }, enabled = !model.busy) { Text("Refresh") }
            }
        }
    }
    val installed = model.versions.values.count { it != null }
    Text("$installed catalog apps are already installed. Open Apps to add the rest, Drivers for Turnip, and Library for your own BIOS and Syncthing device.")
    Text("${UnverifiedNotes.all.size} items are still unverified on this device. They are listed under Notes.")
    if (!model.store.encrypted) {
        Text("Credential storage fell back to ordinary app preferences on this device.")
    }
}

@Composable
private fun Drivers(model: SetupViewModel) {
    Text("GPU drivers", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Main source is K11MCH1/AdrenoToolsDrivers. T30, T31v2, and StevenMXZ v27.0.0-R2 are the optional picks. v27.0.0-R3 is hidden on Adreno 7xx. K11's own v26.0.0 R3 is a different driver.")
    OutlinedTextField(
        value = model.adrenoText,
        onValueChange = { model.adrenoText = it.filter(Char::isDigit).take(4) },
        label = { Text("Adreno") },
        modifier = Modifier.fillMaxWidth(),
    )
    Button(onClick = { model.loadDrivers() }, enabled = !model.busy) { Text(if (model.busy) "Working…" else "Load driver releases") }
    val listing = model.drivers
    if (listing != null) {
        DriverButton("Recommended K11 Turnip", listing.recommendedK11, model)
        DriverButton("Mr. Purple T30", listing.purpleT30, model)
        DriverButton("Mr. Purple T31v2", listing.purpleT31, model)
        DriverButton("StevenMXZ v27.0.0-R2", listing.stevenR2, model)
        Text("Other K11 zips", fontWeight = FontWeight.Bold)
        listing.k11.forEach { release ->
            release.assets.forEach { asset ->
                val risk = if (DriverFilter.riskyQualcommForArmsx(asset.name)) " · flagged for ARMSX2" else ""
                DriverButton("${release.tag} · ${asset.name}$risk", asset, model)
            }
        }
    }
    Text("Where a copy cannot be selected for you", fontWeight = FontWeight.Bold)
    DriverTargets.all.forEach { target ->
        Text("${target.label}: ${target.manual}")
    }
    DriverTargets.manualOnly.forEach { (name, text) -> Text("$name: $text") }
}

@Composable
private fun DriverButton(label: String, asset: RemoteAsset?, model: SetupViewModel) {
    if (asset == null) {
        Text("$label is not in the current releases.")
        return
    }
    Button(onClick = { model.installDriver(asset) }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}

@Composable
private fun Apps(model: SetupViewModel) {
    Text("Apps", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Official sources only. Play Store apps open their store page. One APK is chosen when a repo ships several.")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AppGroup.entries.forEach { group ->
            FilterChip(
                selected = model.group == group,
                onClick = { model.group = group },
                label = { Text(group.name.lowercase().replaceFirstChar { it.uppercase() }) },
            )
        }
    }
    Catalog.apps.filter { it.group == model.group }.forEach { entry ->
        val installed = model.versions[entry.id]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(entry.name, fontWeight = FontWeight.Bold)
                Text(entry.summary)
                Text(if (installed == null) "Not installed" else "Installed $installed")
                entry.dualScreen?.let { Text(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { model.install(entry) }, enabled = !model.busy) {
                        Text(if (installed == null) "Install" else "Update")
                    }
                    if (entry.id == "azahar") {
                        Button(onClick = { model.applyAzahar() }, enabled = !model.busy) { Text("Dual-screen") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Library(model: SetupViewModel) {
    Text("Your files", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("BIOS and keys are copied only from the address you enter. Nothing in this app downloads them from the internet.")
    Field("Storage root", model.storageRoot) { model.storageRoot = it }
    Field("Azahar user folder", model.azaharDir) { model.azaharDir = it }
    Field("RetroNAS or RomM URL", model.serverBase) { model.serverBase = it }
    Field("Username", model.serverUser) { model.serverUser = it }
    Field("Password", model.serverPassword) { model.serverPassword = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = model.serverMode == LocalStore.MODE_FOLDER, onClick = { model.serverMode = LocalStore.MODE_FOLDER }, label = { Text("Folder") })
        FilterChip(selected = model.serverMode == LocalStore.MODE_ROMM, onClick = { model.serverMode = LocalStore.MODE_ROMM }, label = { Text("RomM") })
    }
    Button(onClick = { model.copyBios() }, enabled = !model.busy && model.serverBase.isNotBlank()) { Text("Copy BIOS and keys") }
    Text("Syncthing", fontWeight = FontWeight.Bold)
    Text("Install Syncthing-Fork from Apps, then enter the RetroNAS device id. Pairing stays inside Syncthing.")
    Field("Device id", model.syncthingId) { model.syncthingId = it }
    Field("Address", model.syncthingAddress) { model.syncthingAddress = it }
    Button(onClick = { model.copySyncthing() }, enabled = !model.busy) { Text("Copy id and open Syncthing") }
    Button(onClick = { model.saveLibrary() }, enabled = !model.busy) { Text("Save") }
    Text("Share these folders in Syncthing if you want saves on the NAS. Paths are the usual ones and were not checked on this Thor.")
    listOf(
        "Android/data/dev.eden.eden_emulator/files",
        "Android/data/org.dolphinemu.dolphinemu/files",
        "Android/data/org.ppsspp.ppsspp/files",
        "Android/data/com.github.stenzek.duckstation/files",
        "RetroArch/saves",
        "The Azahar user folder you entered above",
    ).forEach { Text("· $it") }
}

@Composable
private fun Notes() {
    Text("Unverified on this device", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    UnverifiedNotes.all.forEach { note ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(note.title, fontWeight = FontWeight.Bold)
                Text(note.detail)
            }
        }
    }
}

@Composable
private fun Log(model: SetupViewModel) {
    if (model.log.isEmpty()) return
    Text("Activity", fontWeight = FontWeight.Bold)
    model.log.take(8).forEach { line ->
        Surface(color = Panel, modifier = Modifier.fillMaxWidth()) {
            Text(line, Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
}
