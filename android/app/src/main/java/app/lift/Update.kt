package app.lift

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

private const val releases = "https://github.com/iamshen/Lift/releases/"
private val mirror = BuildConfig.CNB_REPO.takeIf { it.isNotEmpty() }?.let { "https://cnb.cool/$it/-/releases/" }

internal suspend fun <T> fromSources(cnb: String?, github: String, attempt: suspend (String) -> T): T {
    if (cnb != null) {
        try {
            return attempt(cnb)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
        }
    }
    return attempt(github)
}

internal fun checkDue(now: Long, last: Long) = last == 0L || now < last || now - last >= 86_400_000L

internal data class Release(val code: Long, val name: String, val size: Long, val hash: String, val notes: String) {
    val apk = "Lift-v$name.apk"
    fun downloadUrl(source: String) = source + "download/v$name/$apk"

    init {
        require(code in 1..2100000000L && name.matches(Regex("""[0-9]+\.[0-9]+\.[0-9]+""")))
        require(size in 1..100_000_000L && hash.matches(Regex("[a-f0-9]{64}")))
    }

    fun shouldOffer(installed: Long, skipped: Long, manual: Boolean) =
        code > installed && (manual || code != skipped)
}

private val cnbHosts = setOf("cnb.cool", "asset.cnb.cool")
private val githubHosts = setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

internal fun trusted(url: URL, cnb: Boolean = false) = url.protocol == "https" && url.userInfo == null &&
    url.port in listOf(-1, 443) && url.host in (if (cnb) cnbHosts else githubHosts)

private suspend fun <T> fetch(address: String, read: suspend (InputStream) -> T): T {
    var url = URL(address)
    repeat(5) {
        currentCoroutineContext().ensureActive()
        require(trusted(url, address.startsWith("https://cnb.cool/")))
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.useCaches = false
            connection.setRequestProperty("Accept-Encoding", "identity")
            when (connection.responseCode) {
                200 -> return connection.inputStream.use { read(it) }
                301, 302, 303, 307, 308 -> url = URL(url, connection.getHeaderField("Location") ?: error("Location"))
                404 -> throw java.io.FileNotFoundException()
                else -> error("HTTP ${connection.responseCode}")
            }
        } finally {
            connection.disconnect()
        }
    }
    error("Too many redirects")
}

internal suspend fun latestRelease() = fromSources(mirror, releases) { source ->
    fetch(source + "latest/download/update.json", ::readManifest)
}

private suspend fun readManifest(input: InputStream): Release {
    val bytes = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(4096)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        require(bytes.size() + n <= 65536)
        bytes.write(buffer, 0, n)
    }
    val json = JSONObject(bytes.toString("UTF-8"))
    val lines = json.getJSONArray("releaseNotes")
    val notes = (0 until lines.length()).joinToString("\n") { "• " + lines.getString(it) }
    return Release(json.getLong("versionCode"), json.getString("versionName"), json.getLong("size"),
        json.getString("sha256"), notes).also { require(it.apk == json.getString("apk")) }
}

@Suppress("DEPRECATION")
internal fun PackageInfo.code() = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()

@Suppress("DEPRECATION")
private fun checkPackage(context: Context, file: File, release: Release) {
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    fun PackageInfo.signers() = if (Build.VERSION.SDK_INT >= 28) signingInfo?.apkContentsSigners else signatures
    val installed = pm.getPackageInfo(context.packageName, flags)
    val archive = requireNotNull(pm.getPackageArchiveInfo(file.path, flags))
    require(archive.packageName == installed.packageName && archive.code() == release.code &&
        archive.versionName == release.name && archive.code() > installed.code())
    val expected = requireNotNull(installed.signers()).toSet()
    require(expected.isNotEmpty() && archive.signers()?.toSet() == expected)
}

internal suspend fun copyVerified(input: InputStream, file: File, release: Release, progress: (Int) -> Unit) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(65536)
    var total = 0L
    var percent = 0
    file.outputStream().use { output ->
        while (true) {
            currentCoroutineContext().ensureActive()
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            require(total <= release.size)
            digest.update(buffer, 0, n)
            output.write(buffer, 0, n)
            val next = (100 * total / release.size).toInt()
            if (next != percent) progress(next)
            percent = next
        }
    }
    require(total == release.size && digest.digest().joinToString("") { "%02x".format(it) } == release.hash)
}

internal fun Context.updateDir() = File(cacheDir, "updates")

internal suspend fun download(context: Context, release: Release, file: File, progress: (Int) -> Unit) {
    file.parentFile?.mkdirs()
    fromSources(mirror, releases) { source ->
        progress(0)
        fetch(release.downloadUrl(source)) { copyVerified(it, file, release, progress) }
    }
    currentCoroutineContext().ensureActive()
    checkPackage(context, file, release)
}
