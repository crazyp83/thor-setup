package com.crazyp83.thorsetup.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import com.crazyp83.thorsetup.logic.AppEntry
import com.crazyp83.thorsetup.logic.AppSource
import com.crazyp83.thorsetup.logic.AssetSelector
import com.crazyp83.thorsetup.logic.AzaharDualScreen
import com.crazyp83.thorsetup.logic.BiosMap
import com.crazyp83.thorsetup.logic.CemuSettingsXml
import com.crazyp83.thorsetup.logic.DownloadPolicy
import com.crazyp83.thorsetup.logic.DriverFilter
import com.crazyp83.thorsetup.logic.DriverPackage
import com.crazyp83.thorsetup.logic.DriverPlacement
import com.crazyp83.thorsetup.logic.DriverTarget
import com.crazyp83.thorsetup.logic.DriverTargets
import com.crazyp83.thorsetup.logic.EdenDriverConfig
import com.crazyp83.thorsetup.logic.OfficialPages
import com.crazyp83.thorsetup.logic.RemoteAsset
import com.crazyp83.thorsetup.logic.RemoteRelease
import com.crazyp83.thorsetup.logic.StoragePaths
import com.crazyp83.thorsetup.logic.newestStable
import com.crazyp83.thorsetup.shizuku.ShizukuShell
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

class SetupWork(
    private val context: Context,
    private val shell: ShizukuShell,
    private val net: Net = Net(),
) {
    fun installedVersion(packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return try {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            info.versionName
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun openEntry(entry: AppEntry) {
        val intent = when (val source = entry.source) {
            is AppSource.PlayStore -> storeIntent(source.packageName)
            is AppSource.PlaySearch -> Intent(Intent.ACTION_VIEW, Uri.parse(source.url))
            is AppSource.Website -> Intent(Intent.ACTION_VIEW, Uri.parse(source.url))
            is AppSource.GitHub -> Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${source.owner}/${source.repo}/releases"))
            is AppSource.Direct -> Intent(Intent.ACTION_VIEW, Uri.parse(source.pageUrl))
            is AppSource.Eden -> Intent(Intent.ACTION_VIEW, Uri.parse("https://git.eden-emu.dev/eden-emu/eden/releases"))
            is AppSource.Forgejo -> Intent(Intent.ACTION_VIEW, Uri.parse("https://git.mythrax-rs.org/Citron-NEO/emulator/releases"))
        }
        start(intent)
    }

    fun installOrOpen(entry: AppEntry): String = when (val source = entry.source) {
        is AppSource.PlayStore -> {
            openEntry(entry)
            "Opened the Play Store page for ${entry.name}."
        }
        is AppSource.PlaySearch, is AppSource.Website -> {
            openEntry(entry)
            "Opened ${entry.name}."
        }
        is AppSource.GitHub -> installAsset(entry.name, fetchGithubApk(source))
        is AppSource.Direct -> installDirect(entry, source)
        is AppSource.Eden -> installAsset(entry.name, select(net.edenRelease().assets, source.rule))
        is AppSource.Forgejo -> {
            val release = newestStable(net.citronReleases()) ?: error("Citron NEO has no stable release")
            installAsset(entry.name, select(release.assets, source.rule))
        }
    }

    fun loadDrivers(adreno: Int): DriverListing {
        val k11 = net.githubRelease("K11MCH1", "AdrenoToolsDrivers", latest = false)
            .mapNotNull { DriverFilter.visibleRelease(adreno, it) }
        val purple = net.githubRelease("MrPurple666", "purple-turnip", latest = false)
        val steven = net.githubRelease("StevenMXZ", "Adreno-Tools-Drivers", latest = false)
            .mapNotNull { DriverFilter.visibleRelease(adreno, it) }
        return DriverListing(
            k11 = k11,
            recommendedK11 = DriverFilter.pickK11Turnip(k11, adreno),
            purpleT30 = DriverFilter.pickPurple(purple, DriverFilter.PurpleKind.T30),
            purpleT31 = DriverFilter.pickPurple(purple, DriverFilter.PurpleKind.T31V2),
            stevenR2 = DriverFilter.pickStevenR2(steven, adreno),
        )
    }

    fun installDriver(asset: RemoteAsset, adreno: Int, azaharDir: String, storageRoot: String): List<String> {
        if (DriverFilter.blockedOnAdreno(adreno, asset.name)) {
            return listOf("Refusing ${asset.name}. Turnip v27.0.0-R3 is not offered on Adreno 7xx.")
        }
        val lines = mutableListOf<String>()
        if (DriverFilter.riskyQualcommForArmsx(asset.name)) {
            lines += "Warning: ${asset.name} is one of the Qualcomm packages reported to crash ARMSX2/3 on the Adreno 740."
        }
        val connect = shell.ensureBound()
        if (connect != null) return lines + connect
        val zip = stage(asset.name)
        net.download(asset.downloadUrl, zip)
        val meta = readMeta(zip)
        if (meta == null || !DriverPackage.isCompatible(meta)) {
            return lines + "Downloaded ${asset.name}, but it has no AdrenoTools meta.json this app can install. Import it from the emulator's own driver screen. Saved at ${zip.absolutePath}."
        }
        val driverName = DriverPackage.stringField(meta, "name") ?: asset.name.removeSuffix(".zip")
        lines += "Downloaded ${asset.name}."
        DriverTargets.all.forEach { target ->
            if (installedVersion(target.packageName) == null && target.id != "azahar") {
                lines += "${target.label} is not installed, skipped."
                return@forEach
            }
            lines += installInto(target, zip, meta, driverName, azaharDir, storageRoot)
        }
        DriverTargets.manualOnly.forEach { (name, text) -> lines += "$name: $text" }
        return lines
    }

    fun applyAzahar(storageRoot: String, azaharDir: String): String {
        if (azaharDir.isBlank()) return "Enter Azahar's user folder first. It is the folder you chose the first time Azahar opened."
        val connect = shell.ensureBound() ?: ""
        if (connect.isNotEmpty()) return connect
        val config = File(azaharDir, "config.ini")
        val current = shell.exec(listOf("cat", config.absolutePath))
        val patched = AzaharDualScreen.apply(if (current.ok) current.text else "")
        val staged = writeStage("azahar-config.ini", patched)
        val copied = shell.exec(listOf("cp", staged.absolutePath, config.absolutePath))
        return if (copied.ok) {
            "Wrote Azahar dual-screen settings to ${config.absolutePath}."
        } else {
            "Could not write ${config.absolutePath}. ${copied.text}. Open Azahar and set landscape layout to Single Screen and the secondary display to Bottom Screen."
        }
    }

    fun copyBios(store: LocalStore): List<String> {
        val base = store.serverBase
        if (base.isBlank()) return listOf("Enter the RetroNAS or RomM address first. Nothing is downloaded from the public internet.")
        val connect = shell.ensureBound()
        if (connect != null) return listOf(connect)
        return if (store.serverMode == LocalStore.MODE_ROMM) {
            copyFromRomm(store)
        } else {
            copyFromFolder(store)
        }
    }

    private fun copyFromFolder(store: LocalStore): List<String> {
        val lines = mutableListOf<String>()
        val listing = runCatching { net.getText(store.serverBase, store.serverUser, store.serverPassword) }.getOrNull()
        val discovered = listing?.let(OfficialPages::linkedFileNames).orEmpty()
        val names = (discovered + KNOWN_BIOS).distinct()
        var copied = 0
        names.forEach { name ->
            val url = DownloadPolicy.biosFileUrl(store.serverBase, name) ?: return@forEach
            if (!DownloadPolicy.allowsBios(url, store.serverBase)) return@forEach
            val dests = BiosMap.destinations(name, store.azaharDir)
            if (dests.isEmpty()) return@forEach
            val file = runCatching {
                net.download(url, stage(name), store.serverUser, store.serverPassword)
            }.getOrNull() ?: return@forEach
            if (file.length() == 0L) return@forEach
            dests.forEach { relative ->
                val absolute = runCatching { BiosMap.resolve(store.storageRoot, relative) }.getOrElse {
                    lines += it.message ?: "Bad path"
                    return@forEach
                }
                val result = copyFile(file, absolute, name)
                if (result.ok) {
                    copied++
                    lines += "Copied $name to $absolute"
                } else {
                    lines += "Could not copy $name to $absolute. ${result.text}"
                }
            }
        }
        if (copied == 0) lines += "No matching BIOS or key files were found at that address."
        return lines
    }

    private fun copyFromRomm(store: LocalStore): List<String> {
        val token = rommToken(store) ?: return listOf("RomM did not return a token. Check the address, username, and password. The folder mode can be used when the files are served over HTTP.")
        val platforms = runCatching { net.getText(join(store.serverBase, "/api/platforms"), bearer = token) }.getOrElse {
            return listOf("RomM platforms request failed: ${it.message}")
        }
        val lines = mutableListOf<String>()
        var copied = 0
        romObjects(platforms).forEach { platform ->
            val id = platform.opt("id")?.toString() ?: return@forEach
            val roms = runCatching {
                net.getText(join(store.serverBase, "/api/roms?platform_id=$id&limit=200"), bearer = token)
            }.getOrNull() ?: return@forEach
            romObjects(roms).forEach { rom ->
                val name = listOf("fs_name", "file_name", "name").firstNotNullOfOrNull { key ->
                    rom.optString(key).takeIf { it.isNotBlank() }
                } ?: return@forEach
                val fileName = name.substringAfterLast('/')
                val dests = BiosMap.destinations(fileName, store.azaharDir)
                if (dests.isEmpty()) return@forEach
                val romId = rom.opt("id")?.toString() ?: return@forEach
                val url = join(store.serverBase, "/api/roms/$romId/content")
                if (!DownloadPolicy.allowsBios(url, store.serverBase)) return@forEach
                val file = runCatching { net.download(url, stage(fileName), bearer = token) }.getOrNull() ?: return@forEach
                dests.forEach { relative ->
                    val absolute = runCatching { BiosMap.resolve(store.storageRoot, relative) }.getOrNull() ?: return@forEach
                    val result = copyFile(file, absolute, fileName)
                    if (result.ok) {
                        copied++
                        lines += "Copied $fileName to $absolute"
                    }
                }
            }
        }
        if (copied == 0) lines += "Connected to RomM, but none of the listed files matched a BIOS or key name this app knows."
        return lines
    }

    private fun installDirect(entry: AppEntry, source: AppSource.Direct): String {
        val url = if (entry.id == "retroarch") {
            val listing = runCatching { net.getText(source.pageUrl) }.getOrNull()
            listing?.let(OfficialPages::retroArchApkFromListing) ?: source.apkUrl
        } else {
            source.apkUrl
        }
        require(DownloadPolicy.allowsAppOrDriver(url)) { "Refusing $url" }
        val file = stage(url.substringAfterLast('/'))
        net.download(url, file)
        return installApk(entry.name, file)
    }

    private fun fetchGithubApk(source: AppSource.GitHub): RemoteAsset {
        val release = if (source.repo == "syncthing-android" || source.rule.include != null) {
            newestStable(net.githubRelease(source.owner, source.repo, latest = false).ifEmpty {
                listOf(net.githubRelease(source.owner, source.repo, latest = true).first())
            })
        } else {
            net.githubRelease(source.owner, source.repo, latest = true).firstOrNull()
        } ?: error("No stable release")
        return select(release.assets, source.rule)
    }

    private fun select(assets: List<RemoteAsset>, rule: com.crazyp83.thorsetup.logic.AssetRule): RemoteAsset {
        val selection = AssetSelector.select(assets, rule)
        return selection.asset ?: error(
            if (selection.options.isEmpty()) "No matching APK" else "Several APKs matched: ${selection.options.joinToString { it.name }}",
        )
    }

    private fun installAsset(label: String, asset: RemoteAsset): String {
        require(DownloadPolicy.allowsAppOrDriver(asset.downloadUrl)) { "Refusing ${asset.downloadUrl}" }
        val file = stage(asset.name)
        net.download(asset.downloadUrl, file)
        return installApk("$label ${asset.name}", file)
    }

    private fun installApk(label: String, file: File): String {
        val connect = shell.ensureBound()
        if (connect == null) {
            val tmp = "/data/local/tmp/thorsetup-install.apk"
            val copied = shell.exec(listOf("cp", file.absolutePath, tmp))
            val target = if (copied.ok) tmp else file.absolutePath
            val installed = shell.exec(listOf("pm", "install", "-r", "-d", "--user", "0", target))
            if (installed.ok || installed.text.contains("Success", ignoreCase = true)) {
                return "Installed $label with Shizuku."
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        start(intent)
        val reason = connect ?: "Shizuku install did not complete, so Android's installer is open."
        return "Asking you to confirm $label. $reason"
    }

    private fun installInto(
        target: DriverTarget,
        zip: File,
        meta: String,
        driverName: String,
        azaharDir: String,
        storageRoot: String,
    ): String {
        if (target.id == "azahar") {
            if (azaharDir.isBlank()) return "Azahar: ${target.manual}"
            val dir = File(azaharDir, "gpu_drivers").absolutePath
            val copied = copyFile(zip, dir, zip.name)
            return if (copied.ok) {
                "Azahar: copied ${zip.name} to $dir. Open Options > GPU Driver Manager and select it."
            } else {
                "Azahar: could not copy into $dir. ${copied.text}. ${target.manual}"
            }
        }
        return when (target.placement) {
            DriverPlacement.COPY_ZIP -> {
                val dir = StoragePaths.join(storageRoot, target.relativeDir ?: return target.manual)
                val copied = copyFile(zip, dir, zip.name)
                if (!copied.ok) return "${target.label}: copy failed. ${copied.text}. ${target.manual}"
                val zipPath = "$dir/${zip.name}"
                val configRel = target.configRelative ?: return "${target.label}: copied the zip to $zipPath."
                val config = StoragePaths.join(storageRoot, configRel)
                val current = shell.exec(listOf("cat", config))
                val patched = EdenDriverConfig.withDriverPath(if (current.ok) current.text else "", zipPath)
                val staged = writeStage("${target.id}-config.ini", patched)
                val written = shell.exec(listOf("mkdir", "-p", config.substringBeforeLast('/')))
                val replaced = shell.exec(listOf("cp", staged.absolutePath, config))
                if (written.ok && replaced.ok) {
                    "${target.label}: installed $zipPath and set driver_path."
                } else {
                    "${target.label}: zip copied, config not updated. ${replaced.text}. ${target.manual}"
                }
            }
            DriverPlacement.EXTRACT_TREE -> {
                val extract = File(stageDir(), target.id)
                extract.deleteRecursively()
                extract.mkdirs()
                unzip(zip, extract)
                val folder = DriverPackage.safeFolderName(driverName)
                val dest = target.internalDir?.let { DriverTargets.internalPath(target, folder) }
                    ?: StoragePaths.join(storageRoot, "${target.relativeDir}/${DriverPackage.folderId(driverName, meta)}")
                val made = shell.exec(listOf("mkdir", "-p", dest))
                if (!made.ok) return "${target.label}: cannot create $dest. ${made.text}. ${target.manual}"
                extract.listFiles().orEmpty().forEach { child ->
                    shell.exec(listOf("cp", "-R", child.absolutePath, dest))
                }
                val seen = shell.exec(listOf("ls", dest))
                if (!seen.ok || !seen.text.contains("meta.json")) {
                    return "${target.label}: files did not land in $dest. ${seen.text}. ${target.manual}"
                }
                if (target.id == "cemu") {
                    val settings = StoragePaths.join(storageRoot, target.configRelative!!)
                    val current = shell.exec(listOf("cat", settings))
                    val patched = CemuSettingsXml.setCustomDriverPath(if (current.ok) current.text else null, dest)
                    val staged = writeStage("cemu-settings.xml", patched)
                    val replaced = shell.exec(listOf("cp", staged.absolutePath, settings))
                    return if (replaced.ok) {
                        "${target.label}: extracted to $dest and set custom_driver_path. ${target.manual}"
                    } else {
                        "${target.label}: extracted to $dest. settings.xml was not updated. ${target.manual}"
                    }
                }
                if (target.id == "ppsspp") {
                    val ini = "/data/data/org.ppsspp.ppsspp/files/ppsspp.ini"
                    val current = shell.exec(listOf("cat", ini))
                    val body = if (current.ok) current.text else ""
                    val patched = com.crazyp83.thorsetup.logic.IniFile.set(body, "General", mapOf("CustomDriver" to folder))
                    val staged = writeStage("ppsspp.ini", patched)
                    shell.exec(listOf("cp", staged.absolutePath, ini))
                }
                if (target.id == "vita3k") {
                    val note = writeStage("driver_name.txt", folder + "\n")
                    shell.exec(listOf("cp", note.absolutePath, "/data/data/org.vita3k.emulator/files/driver/driver_name.txt"))
                }
                "${target.label}: extracted to $dest. ${target.manual}"
            }
            DriverPlacement.MANUAL -> target.manual
        }
    }

    private fun copyFile(file: File, directory: String, name: String): com.crazyp83.thorsetup.shizuku.ShellOutput {
        val made = shell.exec(listOf("mkdir", "-p", directory))
        if (!made.ok) return made
        return shell.exec(listOf("cp", file.absolutePath, "$directory/$name"))
    }

    private fun unzip(zip: File, dest: File) {
        ZipFile(zip).use { archive ->
            val entries = archive.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || entry.name.contains("..")) continue
                val out = File(dest, entry.name.substringAfterLast('/'))
                archive.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
            }
        }
    }

    private fun readMeta(zip: File): String? = runCatching {
        ZipFile(zip).use { archive ->
            val names = archive.entries().toList().map { it.name }
            val entryName = DriverPackage.metaEntry(names) ?: return null
            archive.getEntry(entryName)?.let { entry ->
                archive.getInputStream(entry).bufferedReader().use { it.readText() }
            }
        }
    }.getOrNull()

    private fun rommToken(store: LocalStore): String? {
        val form = "username=${Uri.encode(store.serverUser)}&password=${Uri.encode(store.serverPassword)}&grant_type=password"
        val tokenTry = net.postForm(join(store.serverBase, "/api/token"), form)
        tokenOf(tokenTry.second)?.let { return it }
        val login = net.postJson(
            join(store.serverBase, "/api/login"),
            JSONObject().put("username", store.serverUser).put("password", store.serverPassword).toString(),
        )
        return tokenOf(login.second)
    }

    private fun tokenOf(body: String): String? = runCatching {
        val json = JSONObject(body)
        json.optString("access_token").ifBlank { json.optString("token") }.ifBlank { null }
    }.getOrNull()

    private fun romObjects(body: String): List<JSONObject> {
        val trimmed = body.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("items") ?: obj.optJSONArray("roms") ?: obj.optJSONArray("platforms") ?: JSONArray()
            }
            else -> JSONArray()
        }
        return (0 until array.length()).mapNotNull { index ->
            runCatching { array.getJSONObject(index) }.getOrNull()
        }
    }

    private fun join(base: String, path: String): String = base.trimEnd('/') + path

    private fun stage(name: String): File {
        val safe = name.substringAfterLast('/').replace(Regex("""[^A-Za-z0-9._-]+"""), "_")
        return File(stageDir(), safe.ifEmpty { "download.bin" })
    }

    private fun writeStage(name: String, text: String): File = stage(name).apply { writeText(text) }

    private fun stageDir(): File = File(context.getExternalFilesDir(null), "stage").apply { mkdirs() }

    private fun start(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        Handler(Looper.getMainLooper()).post { context.startActivity(intent) }
    }

    private fun storeIntent(packageName: String): Intent {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        return if (market.resolveActivity(context.packageManager) != null) market
        else Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
    }

    companion object {
        private val KNOWN_BIOS = listOf(
            "bios7.bin", "bios9.bin", "firmware.bin",
            "scph1001.bin", "scph5500.bin", "scph5501.bin", "scph5502.bin",
            "dc_boot.bin", "dc_flash.bin",
            "prod.keys", "title.keys", "keys.txt",
            "shared_font.bin", "seeddb.bin",
        )
    }
}

data class DriverListing(
    val k11: List<RemoteRelease>,
    val recommendedK11: RemoteAsset?,
    val purpleT30: RemoteAsset?,
    val purpleT31: RemoteAsset?,
    val stevenR2: RemoteAsset?,
)
