package com.crazyp83.thorsetup.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.crazyp83.thorsetup.data.DriverListing
import com.crazyp83.thorsetup.data.LocalStore
import com.crazyp83.thorsetup.data.SetupWork
import com.crazyp83.thorsetup.logic.AppEntry
import com.crazyp83.thorsetup.logic.AppGroup
import com.crazyp83.thorsetup.logic.Catalog
import com.crazyp83.thorsetup.logic.DriverFilter
import com.crazyp83.thorsetup.logic.SyncthingId
import com.crazyp83.thorsetup.shizuku.ShizukuShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File

class SetupViewModel(app: Application) : AndroidViewModel(app) {
    private val shell = ShizukuShell(app)
    private val work = SetupWork(app, shell)
    val store = LocalStore(app)

    var screen by mutableStateOf(Screen.Home)
    var busy by mutableStateOf(false)
    var shizuku by mutableStateOf("Checking Shizuku…")
    var log by mutableStateOf(listOf<String>())
    var drivers by mutableStateOf<DriverListing?>(null)
    var group by mutableStateOf(AppGroup.EMULATOR)
    var versions by mutableStateOf(mapOf<String, String?>())
    var adrenoText by mutableStateOf(store.adrenoOverride.ifBlank { detectedAdreno()?.toString() ?: "740" })
    var storageRoot by mutableStateOf(store.storageRoot)
    var azaharDir by mutableStateOf(store.azaharDir)
    var serverBase by mutableStateOf(store.serverBase)
    var serverUser by mutableStateOf(store.serverUser)
    var serverPassword by mutableStateOf(store.serverPassword)
    var serverMode by mutableStateOf(store.serverMode)
    var syncthingId by mutableStateOf(store.syncthingId)
    var syncthingAddress by mutableStateOf(store.syncthingAddress)

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { request, result ->
        if (request == REQUEST) refreshShizuku(result == PackageManager.PERMISSION_GRANTED)
    }

    init {
        runCatching { Shizuku.addRequestPermissionResultListener(permissionListener) }
        refreshShizuku()
        refreshVersions()
    }

    fun refreshShizuku(forcedGrant: Boolean? = null) {
        shizuku = when {
            !shell.installed() -> "Shizuku is not running. Install it from Utilities, then start it with wireless debugging."
            forcedGrant == false || !shell.granted() -> "Shizuku is running. Grant Thor Setup permission to copy files and install APKs."
            shell.uid() == 0 -> "Shizuku is granted and running as root."
            else -> "Shizuku is granted and running as the shell user. Private app folders may still reject writes."
        }
    }

    fun grantShizuku() {
        if (!shell.installed()) {
            note("Install and start Shizuku first.")
            return
        }
        shell.requestPermission(REQUEST)
    }

    fun refreshVersions() {
        versions = Catalog.apps.associate { it.id to work.installedVersion(it.packageName) }
    }

    fun loadDrivers() = run("Loading driver releases") {
        val adreno = adreno()
        store.adrenoOverride = adreno.toString()
        drivers = work.loadDrivers(adreno)
        "Loaded K11MCH1 plus the T30, T31v2, and v27.0.0-R2 options for Adreno $adreno."
    }

    fun installDriver(asset: com.crazyp83.thorsetup.logic.RemoteAsset) = run("Installing ${asset.name}") {
        work.installDriver(asset, adreno(), azaharDir, storageRoot).joinToString("\n")
    }

    fun install(entry: AppEntry) = run(entry.name) {
        val result = work.installOrOpen(entry)
        refreshVersions()
        result
    }

    fun applyAzahar() = run("Azahar settings") {
        saveLibrary()
        work.applyAzahar(storageRoot, azaharDir)
    }

    fun copyBios() = run("BIOS copy") {
        saveLibrary()
        work.copyBios(store).joinToString("\n")
    }

    fun saveLibrary() {
        store.storageRoot = storageRoot.trim().ifBlank { com.crazyp83.thorsetup.logic.StoragePaths.DEFAULT_ROOT }
        storageRoot = store.storageRoot
        store.azaharDir = azaharDir.trim()
        store.serverBase = serverBase.trim()
        store.serverUser = serverUser.trim()
        store.serverPassword = serverPassword
        store.serverMode = serverMode
        store.syncthingId = syncthingId.trim()
        store.syncthingAddress = syncthingAddress.trim()
        val normalized = SyncthingId.normalize(store.syncthingId)
        if (store.syncthingId.isNotEmpty() && normalized == null) {
            note("That Syncthing device id does not look like a device id. It was saved anyway so you can edit it.")
        }
    }

    fun copySyncthing() {
        saveLibrary()
        val text = buildString {
            append(store.syncthingId)
            if (store.syncthingAddress.isNotBlank()) append("\n").append(store.syncthingAddress)
        }
        if (text.isBlank()) {
            note("Enter the RetroNAS Syncthing device id first.")
            return
        }
        val clipboard = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("Syncthing", text))
        val launch = getApplication<Application>().packageManager.getLaunchIntentForPackage(
            "com.github.catfriend1.syncthingfork",
        )
        if (launch != null) getApplication<Application>().startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        note("Copied the device id. In Syncthing, add a remote device and paste it. No address is stored in the app except what you typed.")
    }

    fun adreno(): Int = adrenoText.toIntOrNull()?.takeIf { it in 100..999 } ?: 740

    private fun detectedAdreno(): Int? =
        DriverFilter.parseAdreno(runCatching { File("/sys/class/kgsl/kgsl-3d0/gpu_model").readText() }.getOrNull())

    private fun run(title: String, block: () -> String) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val line = withContext(Dispatchers.IO) {
                    runCatching(block).getOrElse { it.message ?: "Failed" }
                }
                log = listOf("$title: $line") + log.take(40)
                refreshVersions()
            } finally {
                busy = false
            }
        }
    }

    private fun note(text: String) {
        log = listOf(text) + log.take(40)
    }

    override fun onCleared() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        shell.unbind()
    }

    companion object {
        private const val REQUEST = 0x5401
    }
}

enum class Screen { Home, Drivers, Apps, Library, Notes }
