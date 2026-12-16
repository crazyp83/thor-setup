package com.crazyp83.thorsetup.data

import com.crazyp83.thorsetup.logic.DownloadPolicy
import com.crazyp83.thorsetup.logic.RemoteAsset
import com.crazyp83.thorsetup.logic.RemoteRelease
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class Net {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getText(url: String, user: String = "", password: String = "", bearer: String = ""): String {
        require(DownloadPolicy.allowsAppOrDriver(url) || bearer.isNotEmpty() || user.isNotEmpty() || url.startsWith("http")) {
            "Refusing $url"
        }
        val call = http.newCall(request(url, user, password, bearer)).execute()
        call.use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            return body
        }
    }

    fun download(url: String, dest: File, user: String = "", password: String = "", bearer: String = ""): File {
        if (bearer.isEmpty() && user.isEmpty()) {
            require(DownloadPolicy.allowsAppOrDriver(url)) { "Refusing download from $url" }
        }
        dest.parentFile?.mkdirs()
        http.newCall(request(url, user, password, bearer)).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code} downloading $url")
            val body = response.body ?: error("Empty download")
            dest.outputStream().use { out -> body.byteStream().use { it.copyTo(out) } }
        }
        return dest
    }

    fun githubRelease(owner: String, repo: String, latest: Boolean = true): List<RemoteRelease> {
        val url = if (latest) {
            "https://api.github.com/repos/$owner/$repo/releases/latest"
        } else {
            "https://api.github.com/repos/$owner/$repo/releases?per_page=20"
        }
        val text = getText(url)
        val trimmed = text.trim()
        return if (trimmed.startsWith("[")) parseReleaseArray(JSONArray(trimmed)) else listOf(parseRelease(JSONObject(trimmed)))
    }

    fun edenRelease(): RemoteRelease = parseRelease(JSONObject(getText("https://stable.eden-emu.dev/latest/release.json")))

    fun citronReleases(): List<RemoteRelease> =
        parseReleaseArray(JSONArray(getText("https://git.mythrax-rs.org/api/v1/repos/Citron-NEO/emulator/releases?limit=10")))

    private fun request(url: String, user: String, password: String, bearer: String): Request {
        val builder = Request.Builder().url(url).header("User-Agent", "ThorSetup")
        if (bearer.isNotEmpty()) builder.header("Authorization", "Bearer $bearer")
        else if (user.isNotEmpty()) builder.header("Authorization", Credentials.basic(user, password))
        return builder.build()
    }

    private fun parseReleaseArray(array: JSONArray): List<RemoteRelease> =
        (0 until array.length()).map { parseRelease(array.getJSONObject(it)) }

    private fun parseRelease(json: JSONObject): RemoteRelease {
        val assetsJson = json.optJSONArray("assets") ?: JSONArray()
        val assets = (0 until assetsJson.length()).map { index ->
            val asset = assetsJson.getJSONObject(index)
            RemoteAsset(
                name = asset.optString("name"),
                downloadUrl = asset.optString("browser_download_url"),
                size = asset.optLong("size"),
            )
        }.filter { it.name.isNotEmpty() && it.downloadUrl.isNotEmpty() }
        return RemoteRelease(
            tag = json.optString("tag_name"),
            name = json.optString("name"),
            prerelease = json.optBoolean("prerelease"),
            draft = json.optBoolean("draft"),
            assets = assets,
        )
    }

    fun postForm(url: String, form: String): Pair<Int, String> {
        val body = form.toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val request = Request.Builder().url(url).header("User-Agent", "ThorSetup").post(body).build()
        http.newCall(request).execute().use { response ->
            return response.code to response.body?.string().orEmpty()
        }
    }

    fun postJson(url: String, json: String): Pair<Int, String> {
        val body = json.toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(url).header("User-Agent", "ThorSetup").post(body).build()
        http.newCall(request).execute().use { response ->
            return response.code to response.body?.string().orEmpty()
        }
    }
}
