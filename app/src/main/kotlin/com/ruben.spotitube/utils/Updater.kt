/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import androidx.datastore.preferences.core.edit
import com.ruben.spotitube.App
import com.ruben.spotitube.constants.GitHubReleasesEtagKey
import com.ruben.spotitube.constants.GitHubReleasesFingerprintKey
import com.ruben.spotitube.constants.GitHubReleasesJsonKey
import com.ruben.spotitube.constants.GitHubReleasesLastCheckedAtKey
import com.ruben.spotitube.constants.UpdateChannel
import com.ruben.spotitube.constants.UpdateChannelKey
import com.ruben.spotitube.innertube.utils.runCatchingCancellable
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class GitCommit(
    val sha: String,
    val message: String,
    val author: String,
    val date: String,
    val url: String
)

data class ReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String?,
    val publishedAt: String,
    val htmlUrl: String
)

data class NightlyInfo(
    val versionName: String,
    val apkUrl: String,
    val changelog: String?,
    val publishedAt: String
)

/**
 * Resultado de [Updater.checkForUpdate].
 *
 * @param tagName        Tag del release en GitHub (ej. "v1.4.2")
 * @param versionName    Versión normalizada sin prefijo "v" (ej. "1.4.2")
 * @param downloadUrl    URL directa a `app-universal-release.apk` del release
 * @param releasePageUrl URL de la página HTML del release en GitHub
 * @param releaseNotes   Changelog / body del release (puede ser null)
 * @param publishedAt    Fecha de publicación en ISO 8601
 */
data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val releaseNotes: String?,
    val publishedAt: String,
)

private const val APK_ASSET_NAME = "app-universal-release.apk"
private const val NIGHTLY_JSON_URL = "https://pub-2218e6bbd5b948e1b5d882cf4d92086d.r2.dev/update.json"

private data class ReleasesNetworkResult(
    val status: HttpStatusCode,
    val body: String?,
    val etag: String?,
)

object Updater {
    private val client = HttpClient {
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000L
            socketTimeoutMillis = 15_000L
            requestTimeoutMillis = 20_000L
        }
    }
    private const val RELEASE_CACHE_CHECK_INTERVAL_MS: Long = 6 * 60 * 60 * 1000L
    var lastCheckTime = -1L
        private set

    @Volatile
    private var cachedNightlyInfo: NightlyInfo? = null

    private data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: List<PreReleaseIdentifier>,
    ) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int {
            val majorCompare = major.compareTo(other.major)
            if (majorCompare != 0) return majorCompare
            val minorCompare = minor.compareTo(other.minor)
            if (minorCompare != 0) return minorCompare
            val patchCompare = patch.compareTo(other.patch)
            if (patchCompare != 0) return patchCompare

            val thisIsStable = preRelease.isEmpty()
            val otherIsStable = other.preRelease.isEmpty()
            if (thisIsStable && !otherIsStable) return 1
            if (!thisIsStable && otherIsStable) return -1

            val maxIndex = minOf(preRelease.size, other.preRelease.size)
            for (i in 0 until maxIndex) {
                val c = preRelease[i].compareTo(other.preRelease[i])
                if (c != 0) return c
            }
            return preRelease.size.compareTo(other.preRelease.size)
        }

        fun normalizedName(): String =
            if (preRelease.isEmpty()) {
                "$major.$minor.$patch"
            } else {
                "$major.$minor.$patch-" + preRelease.joinToString(".") { it.raw }
            }
    }

    private sealed interface PreReleaseIdentifier : Comparable<PreReleaseIdentifier> {
        val raw: String
    }

    private data class NumericIdentifier(
        override val raw: String,
        val value: Long,
    ) : PreReleaseIdentifier {
        override fun compareTo(other: PreReleaseIdentifier): Int =
            when (other) {
                is NumericIdentifier -> value.compareTo(other.value)
                is AlphaIdentifier -> -1
            }
    }

    private data class AlphaIdentifier(
        override val raw: String,
    ) : PreReleaseIdentifier {
        override fun compareTo(other: PreReleaseIdentifier): Int =
            when (other) {
                is NumericIdentifier -> 1
                is AlphaIdentifier -> raw.compareTo(other.raw)
            }
    }

    private val semVerRegex =
        Regex("""(?i)\bv?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?\b""")

    private fun parseSemVerOrNull(text: String): SemVer? {
        val match = semVerRegex.find(text) ?: return null
        val major = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return null
        val minor = match.groupValues.getOrNull(2)?.toIntOrNull() ?: return null
        val patch = match.groupValues.getOrNull(3)?.toIntOrNull() ?: return null
        val preReleaseText = match.groupValues.getOrNull(4)?.takeIf { it.isNotBlank() }
        val preRelease =
            preReleaseText
                ?.split('.')
                ?.filter { it.isNotBlank() }
                ?.map { identifier ->
                    if (identifier.all { it.isDigit() }) {
                        NumericIdentifier(raw = identifier, value = identifier.toLong())
                    } else {
                        AlphaIdentifier(raw = identifier)
                    }
                }
                ?: emptyList()
        return SemVer(
            major = major,
            minor = minor,
            patch = patch,
            preRelease = preRelease,
        )
    }

    private fun parseReleaseSemVerOrNull(release: ReleaseInfo): SemVer? =
        parseSemVerOrNull(release.tagName) ?: parseSemVerOrNull(release.name)

    internal fun isSameVersion(a: String, b: String): Boolean {
        val aSemVer = parseSemVerOrNull(a)
        val bSemVer = parseSemVerOrNull(b)
        return if (aSemVer != null && bSemVer != null) {
            aSemVer.major == bSemVer.major &&
                    aSemVer.minor == bSemVer.minor &&
                    aSemVer.patch == bSemVer.patch &&
                    aSemVer.preRelease == bSemVer.preRelease
        } else {
            a.trim() == b.trim()
        }
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val latestSemVer = parseSemVerOrNull(latest)
        val currentSemVer = parseSemVerOrNull(current)
        return if (latestSemVer != null && currentSemVer != null) {
            latestSemVer > currentSemVer
        } else {
            latest.trim() != current.trim()
        }
    }

    internal fun findLatestRelease(releases: List<ReleaseInfo>): ReleaseInfo? {
        if (releases.isEmpty()) return null
        val parsed =
            releases.mapNotNull { release ->
                parseReleaseSemVerOrNull(release)?.let { version -> version to release }
            }

        if (parsed.isEmpty()) return releases.firstOrNull()

        val stable = parsed.filter { it.first.preRelease.isEmpty() }
        val candidates = stable.ifEmpty { parsed }
        return candidates.maxWithOrNull(compareBy({ it.first }, { it.second.publishedAt }))?.second
    }

    private fun preferredReleaseVersionNameOrNull(release: ReleaseInfo): String? =
        parseReleaseSemVerOrNull(release)?.normalizedName()

    private fun parseReleasesJson(json: String): List<ReleaseInfo> {
        val jsonArray = JSONArray(json)
        val releases = ArrayList<ReleaseInfo>(jsonArray.length())
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(i)
            releases.add(
                ReleaseInfo(
                    tagName = item.optString("tag_name", ""),
                    name = item.optString("name", ""),
                    body = if (item.has("body")) item.optString("body") else null,
                    publishedAt = item.optString("published_at", ""),
                    htmlUrl = item.optString("html_url", "")
                )
            )
        }
        return releases
    }

    private fun getTopReleaseFingerprint(releases: List<ReleaseInfo>): String {
        val latest = findLatestRelease(releases) ?: return ""
        return listOf(
            latest.tagName,
            latest.name,
            latest.publishedAt,
            latest.body.orEmpty(),
            latest.htmlUrl,
        ).joinToString("||")
    }

    private suspend fun fetchReleasesNetwork(
        perPage: Int,
        cachedEtag: String?,
    ): ReleasesNetworkResult = withContext(Dispatchers.IO) {
        val response: HttpResponse =
            client.get("https://api.github.com/repos/armory31/armoryProyect/releases?per_page=$perPage") {
                headers {
                    append("Accept", "application/vnd.github+json")
                    append("User-Agent", "ARMORY")
                    if (!cachedEtag.isNullOrBlank()) {
                        append("If-None-Match", cachedEtag)
                    }
                }
            }
        val etag = response.headers["ETag"]
        when (response.status) {
            HttpStatusCode.NotModified ->
                ReleasesNetworkResult(
                    status = response.status,
                    body = null,
                    etag = cachedEtag ?: etag,
                )
            else ->
                ReleasesNetworkResult(
                    status = response.status,
                    body = response.bodyAsText(),
                    etag = etag,
                )
        }
    }

    // ─── Canal helpers ─────────────────────────────────────────────────────────

    private suspend fun getCurrentUpdateChannel(): UpdateChannel {
        val channelName = App.instance.dataStore.getAsync(UpdateChannelKey) ?: UpdateChannel.STABLE.name
        return runCatching { UpdateChannel.valueOf(channelName) }.getOrDefault(UpdateChannel.STABLE)
    }

    private suspend fun fetchNightlyJson(): Result<NightlyInfo> = runCatchingCancellable {
        withContext(Dispatchers.IO) {
            val response = client.get(NIGHTLY_JSON_URL) {
                headers {
                    append("Accept", "application/json")
                    append("User-Agent", "ARMORY")
                }
            }.bodyAsText()
            val json = JSONObject(response)

            val versionName = json.optString("versionName", "").trim()
            if (versionName.isEmpty()) {
                throw IllegalStateException("Nightly version name is empty or missing")
            }

            val rawApkUrl = json.optString("apkUrl", "")

            val nightly = NightlyInfo(
                versionName = versionName,
                apkUrl = rawApkUrl.ifEmpty {
                    "https://pub-2218e6bbd5b948e1b5d882cf4d92086d.r2.dev/app-universal-release.apk"
                },
                changelog = json.optString("changelog", "").takeIf { it.isNotEmpty() },
                publishedAt = json.optString("publishedAt", "")
            )
            cachedNightlyInfo = nightly
            nightly
        }
    }

    // ─── Funciones públicas (compatibilidad obligatoria) ───────────────────────

    suspend fun getCachedReleases(): List<ReleaseInfo> {
        if (getCurrentUpdateChannel() == UpdateChannel.NIGHTLY) return emptyList()
        val cachedJson = App.instance.dataStore.getAsync(GitHubReleasesJsonKey)
        return cachedJson
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { parseReleasesJson(it) }.getOrNull() }
            ?: emptyList()
    }

    suspend fun getLatestVersionName(forceRefresh: Boolean = false): Result<String> = runCatchingCancellable {
        when (getCurrentUpdateChannel()) {
            UpdateChannel.STABLE -> {
                val latest = getLatestReleaseInfo(forceRefresh = forceRefresh).getOrThrow()
                preferredReleaseVersionNameOrNull(latest) ?: latest.name.ifBlank { latest.tagName }
            }
            UpdateChannel.NIGHTLY -> {
                fetchNightlyJson().getOrThrow().versionName
            }
        }
    }

    suspend fun getLatestReleaseNotes(): Result<String?> = runCatchingCancellable {
        when (getCurrentUpdateChannel()) {
            UpdateChannel.STABLE -> getLatestReleaseInfo().getOrThrow().body
            UpdateChannel.NIGHTLY -> fetchNightlyJson().getOrThrow().changelog
        }
    }

    suspend fun getLatestReleaseInfo(forceRefresh: Boolean = false): Result<ReleaseInfo> = runCatchingCancellable {
        when (getCurrentUpdateChannel()) {
            UpdateChannel.STABLE -> {
                val releases = getAllReleases(forceRefresh = forceRefresh).getOrThrow()
                val latest = findLatestRelease(releases)
                    ?: throw IllegalStateException("No releases found")
                lastCheckTime = System.currentTimeMillis()
                latest
            }
            UpdateChannel.NIGHTLY -> {
                val nightly = fetchNightlyJson().getOrThrow()
                ReleaseInfo(
                    tagName = nightly.versionName,
                    name = nightly.versionName,
                    body = nightly.changelog,
                    publishedAt = nightly.publishedAt,
                    htmlUrl = nightly.apkUrl
                )
            }
        }
    }

    // ─── Comprobación de actualización ─────────────────────────────────────────

    /**
     * Comprueba si hay una versión más reciente que [currentVersionName].
     *
     * - Detecta el canal activo automáticamente.
     * - STABLE: Reutiliza la caché existente (ETag / DataStore).
     * - NIGHTLY: Consulta el JSON remoto de Cloudflare R2.
     * - Devuelve `null` dentro del [Result] cuando ya se tiene la versión más
     *   reciente instalada.
     */
    suspend fun checkForUpdate(currentVersionName: String, forceRefresh: Boolean = false): Result<UpdateInfo?> =
        runCatchingCancellable {
            when (getCurrentUpdateChannel()) {
                UpdateChannel.STABLE -> checkForUpdateStable(currentVersionName, forceRefresh = forceRefresh)
                UpdateChannel.NIGHTLY -> checkForUpdateNightly(currentVersionName)
            }
        }

    private suspend fun checkForUpdateStable(currentVersionName: String, forceRefresh: Boolean = false): UpdateInfo? {
        val latest = getLatestReleaseInfo(forceRefresh = forceRefresh).getOrThrow()
        val latestVersionName =
            preferredReleaseVersionNameOrNull(latest)
                ?: latest.name.ifBlank { latest.tagName }

        if (!isNewerVersion(latestVersionName, currentVersionName)) return null

        val downloadUrl = resolveApkDownloadUrl(latest.tagName)

        return UpdateInfo(
            tagName        = latest.tagName,
            versionName    = latestVersionName,
            downloadUrl    = downloadUrl,
            releasePageUrl = latest.htmlUrl,
            releaseNotes   = latest.body,
            publishedAt    = latest.publishedAt,
        )
    }

    private suspend fun checkForUpdateNightly(currentVersionName: String): UpdateInfo? {
        val nightly = fetchNightlyJson().getOrThrow()
        return if (!isNewerVersion(nightly.versionName, currentVersionName)) {
            null
        } else {
            UpdateInfo(
                tagName        = nightly.versionName,
                versionName    = nightly.versionName,
                downloadUrl    = nightly.apkUrl,
                releasePageUrl = nightly.apkUrl,
                releaseNotes   = nightly.changelog,
                publishedAt    = nightly.publishedAt,
            )
        }
    }

    /**
     * Consulta los assets del release [tagName] y devuelve la URL de descarga
     * de `app-universal-release.apk`. Si la llamada falla o el asset no está listado,
     * usa la URL canónica de GitHub como fallback.
     */
    private suspend fun resolveApkDownloadUrl(tagName: String): String {
        val fallback =
            "https://github.com/armory31/armoryProyect/releases/download/$tagName/$APK_ASSET_NAME"

        return runCatchingCancellable {
            val response = client.get(
                "https://api.github.com/repos/armory31/armoryProyect/releases/tags/$tagName"
            ) {
                headers {
                    append("Accept", "application/vnd.github+json")
                    append("User-Agent", "ARMORY")
                }
            }.bodyAsText()

            val assets = JSONObject(response).optJSONArray("assets") ?: return@runCatchingCancellable fallback

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").equals(APK_ASSET_NAME, ignoreCase = true)) {
                    return@runCatchingCancellable asset.optString("browser_download_url", fallback)
                }
            }
            fallback
        }.getOrDefault(fallback)
    }

    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getCommitHistory(count: Int = 20): Result<List<GitCommit>> =
        runCatchingCancellable {
            val response =
                client.get("https://api.github.com/repos/armory31/armoryProyect/commits?per_page=$count") {
                    headers {
                        append("Accept", "application/vnd.github+json")
                        append("User-Agent", "ARMORY")
                    }
                }.bodyAsText()
            val jsonArray = JSONArray(response)
            val commits = mutableListOf<GitCommit>()
            for (i in 0 until jsonArray.length()) {
                val commitObj = jsonArray.getJSONObject(i)
                val commit = commitObj.getJSONObject("commit")
                val authorObj = commit.optJSONObject("author")
                commits.add(
                    GitCommit(
                        sha = commitObj.optString("sha", "").take(7),
                        message = commit.optString("message", "").lines().firstOrNull() ?: "",
                        author = authorObj?.optString("name", "Unknown") ?: "Unknown",
                        date = authorObj?.optString("date", "") ?: "",
                        url = commitObj.optString("html_url", "")
                    )
                )
            }
            commits
        }

    suspend fun getLatestDownloadUrl(): String {
        val channel = runCatchingCancellable { getCurrentUpdateChannel() }.getOrDefault(UpdateChannel.STABLE)
        return when (channel) {
            UpdateChannel.STABLE -> {
                val cachedReleases = getCachedReleases()
                val latest = findLatestRelease(cachedReleases)
                if (latest != null && latest.tagName.isNotBlank()) {
                    "https://github.com/armory31/armoryProyect/releases/download/${latest.tagName}/$APK_ASSET_NAME"
                } else {
                    "https://github.com/armory31/armoryProyect/releases/latest/download/$APK_ASSET_NAME"
                }
            }
            UpdateChannel.NIGHTLY -> {
                cachedNightlyInfo?.apkUrl
                    ?: "https://pub-2218e6bbd5b948e1b5d882cf4d92086d.r2.dev/app-universal-release.apk"
            }
        }
    }

    suspend fun getAllReleases(
        perPage: Int = 30,
        forceRefresh: Boolean = false,
    ): Result<List<ReleaseInfo>> =
        runCatchingCancellable {
            if (getCurrentUpdateChannel() == UpdateChannel.NIGHTLY) {
                return@runCatchingCancellable emptyList()
            }

            val now = System.currentTimeMillis()
            val cachedJson = App.instance.dataStore.getAsync(GitHubReleasesJsonKey)
            val cachedEtag = App.instance.dataStore.getAsync(GitHubReleasesEtagKey)
            val lastCheckedAt = App.instance.dataStore.getAsync(GitHubReleasesLastCheckedAtKey, 0L)
            val cachedFingerprint = App.instance.dataStore.getAsync(GitHubReleasesFingerprintKey)

            val cachedReleases =
                cachedJson
                    ?.takeIf { it.isNotBlank() }
                    ?.let { runCatchingCancellable { parseReleasesJson(it) }.getOrNull() }

            val shouldCheckNetwork =
                forceRefresh || cachedJson.isNullOrBlank() || (now - lastCheckedAt) >= RELEASE_CACHE_CHECK_INTERVAL_MS

            if (!shouldCheckNetwork) {
                lastCheckTime = now
                return@runCatchingCancellable cachedReleases ?: emptyList()
            }

            val networkResult = runCatchingCancellable {
                fetchReleasesNetwork(perPage = perPage, cachedEtag = if (cachedReleases != null) cachedEtag else null)
            }.getOrNull()

            if (networkResult == null) {
                if (cachedReleases != null) {
                    lastCheckTime = now
                    return@runCatchingCancellable cachedReleases
                }
                throw IllegalStateException("Failed to fetch releases")
            }

            when {
                networkResult.status == HttpStatusCode.NotModified -> {
                    App.instance.dataStore.edit { settings ->
                        settings[GitHubReleasesLastCheckedAtKey] = now
                        networkResult.etag?.let { settings[GitHubReleasesEtagKey] = it }
                    }
                    if (cachedReleases != null) {
                        lastCheckTime = now
                        return@runCatchingCancellable cachedReleases
                    }
                    throw IllegalStateException("Release cache is empty")
                }

                networkResult.status.value in 200..299 && !networkResult.body.isNullOrBlank() -> {
                    val networkBody = networkResult.body
                    val releases = parseReleasesJson(networkBody)
                    val newFingerprint = getTopReleaseFingerprint(releases)
                    val hasPayloadChanged = cachedJson != networkBody
                    val hasTopReleaseChanged = cachedFingerprint != newFingerprint

                    App.instance.dataStore.edit { settings ->
                        settings[GitHubReleasesLastCheckedAtKey] = now
                        networkResult.etag?.let { settings[GitHubReleasesEtagKey] = it }
                        if (hasPayloadChanged || hasTopReleaseChanged || cachedJson.isNullOrBlank()) {
                            settings[GitHubReleasesJsonKey] = networkBody
                            settings[GitHubReleasesFingerprintKey] = newFingerprint
                        }
                    }
                    lastCheckTime = now
                    releases
                }

                else -> {
                    if (cachedReleases != null) {
                        lastCheckTime = now
                        cachedReleases
                    } else {
                        throw IllegalStateException("Failed to fetch releases: HTTP ${networkResult.status.value}")
                    }
                }
            }
        }
}
