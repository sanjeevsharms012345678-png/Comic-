package com.example.data.remote

import com.example.data.model.Comic
import com.example.data.model.ComicCategory
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Fetches legal, free public-domain comics directly from Internet Archive's open JSON API
 * and resolves direct PDF download URLs for real resumable HTTP downloads.
 */
class ArchiveOrgApi(
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {
    suspend fun searchPublicDomainComics(query: String = ""): List<Comic> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val archiveQuery = if (cleanQuery.isEmpty()) {
            "collection:(comicbooks OR golden-age-comics) AND mediatype:texts AND format:PDF"
        } else {
            val encodedTerm = cleanQuery.replace("\"", "")
            "collection:(comicbooks OR golden-age-comics) AND mediatype:texts AND format:PDF AND ($encodedTerm)"
        }
        val url = "https://archive.org/advancedsearch.php?q=" +
            URLEncoder.encode(archiveQuery, "UTF-8") +
            "&fl[]=identifier,title,creator,description,date,subject,language&rows=20&page=1&output=json"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ComicWorldAndroid/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Archive.org returned HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            parseSearchResults(body)
        }
    }

    suspend fun resolveDirectPdfUrl(identifier: String): Pair<String, Long>? = withContext(Dispatchers.IO) {
        val metaUrl = "https://archive.org/metadata/$identifier"
        val request = Request.Builder()
            .url(metaUrl)
            .header("User-Agent", "ComicWorldAndroid/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string().orEmpty()
            val root = JSONObject(body)
            val files = root.optJSONArray("files") ?: return@withContext null
            var bestName: String? = null
            var bestSize = 0L
            for (i in 0 until files.length()) {
                val file = files.optJSONObject(i) ?: continue
                val name = file.optString("name")
                val format = file.optString("format")
                if (name.endsWith(".pdf", ignoreCase = true) || format.contains("PDF", ignoreCase = true)) {
                    val size = file.optString("size").toLongOrNull() ?: 0L
                    // Prefer reasonably sized readable PDF over huge raw archive dumps
                    if (bestName == null || (size in 1..120_000_000L && (bestSize == 0L || size < bestSize))) {
                        bestName = name
                        bestSize = size
                    }
                }
            }
            bestName?.let { fileName ->
                val encoded = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
                "https://archive.org/download/$identifier/$encoded" to bestSize
            }
        }
    }

    private fun parseSearchResults(json: String): List<Comic> {
        val root = JSONObject(json)
        val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<Comic>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
            val title = doc.optString("title").ifBlank { id }
            val creator = when (val c = doc.opt("creator")) {
                is String -> c
                is org.json.JSONArray -> (0 until c.length()).joinToString(", ") { c.optString(it) }
                else -> "Public Domain Archive"
            }.ifBlank { "Public Domain Archive" }
            val descRaw = when (val d = doc.opt("description")) {
                is String -> d
                is org.json.JSONArray -> (0 until d.length()).joinToString(" ") { d.optString(it) }
                else -> "Free classic comic book archived on Internet Archive."
            }
            val desc = descRaw.replace(Regex("<[^>]*>"), "").trim().ifBlank {
                "Free classic comic book archived on Internet Archive."
            }
            val year = doc.optString("date").take(4).ifBlank { "Archive" }
            val subjectText = doc.opt("subject")?.toString().orEmpty().lowercase()
            val category = when {
                subjectText.contains("super") || title.contains("Captain", true) || title.contains("Hero", true) -> ComicCategory.SUPERHERO
                subjectText.contains("mystery") || subjectText.contains("crime") || subjectText.contains("noir") -> ComicCategory.MYSTERY
                subjectText.contains("humor") || subjectText.contains("funny") || subjectText.contains("comedy") -> ComicCategory.COMEDY
                subjectText.contains("fantasy") || subjectText.contains("magic") || subjectText.contains("horror") -> ComicCategory.FANTASY
                else -> ComicCategory.ADVENTURE
            }
            val langRaw = doc.opt("language")?.toString().orEmpty().lowercase()
            val langCode = when {
                langRaw.contains("hin") -> "hi"
                langRaw.contains("jpn") || langRaw.contains("japan") -> "ja"
                langRaw.contains("kor") -> "ko"
                langRaw.contains("chi") || langRaw.contains("zho") -> "zh"
                langRaw.contains("ben") -> "bn"
                langRaw.contains("tam") -> "ta"
                langRaw.contains("tel") -> "te"
                langRaw.contains("mar") -> "mr"
                langRaw.contains("spa") -> "es"
                langRaw.contains("fre") || langRaw.contains("fra") -> "fr"
                langRaw.contains("ara") -> "ar"
                else -> "en"
            }
            val comicId = "archive_$id"
            val chapter = ComicChapter(
                id = "${comicId}_pdf",
                comicId = comicId,
                number = 1,
                title = "Full Issue (PDF)",
                pageCount = 0,
                estimatedBytes = 0L,
                format = ComicFormat.PDF,
                remoteUrl = "archive://$id"
            )
            val palette = listOf(0xFFFFB830L, 0xFF2ED3C6L, 0xFFFF5D5DL, 0xFF818CF8L, 0xFF34D399L)
            list.add(
                Comic(
                    id = comicId,
                    title = title,
                    author = creator,
                    description = desc,
                    category = category,
                    languageCode = langCode,
                    licenseLabel = "Internet Archive · Free",
                    sourceType = ComicSourceType.ARCHIVE_ORG,
                    coverUrl = "https://archive.org/services/img/$id",
                    accentColorHex = palette[i % palette.size],
                    secondaryColorHex = 0xFF0F172AL,
                    issueTag = "PDF",
                    chapters = listOf(chapter),
                    year = year
                )
            )
        }
        return list
    }
}
