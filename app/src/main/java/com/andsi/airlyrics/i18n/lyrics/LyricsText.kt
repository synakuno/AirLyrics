package com.andsi.airlyrics.i18n.lyrics

import android.content.Context
import androidx.annotation.StringRes
import com.andsi.airlyrics.R
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupException
import com.andsi.airlyrics.lyrics.LyricsSearchReport
import com.andsi.airlyrics.lyrics.LyricsSources
import com.andsi.airlyrics.lyrics.storage.LyricsStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CHINESE_SERVICES = setOf("netease", "kugou", "qq")

internal fun Context.localizedLyricsProviderName(plainProviderIdOrName: String): String {
    // Lyrics saved by older versions also name the translation into Chinese, which is not shown.
    val sources = LyricsSources.decode(plainProviderIdOrName).let { found ->
        if (found.translation in CHINESE_SERVICES && resources.configuration.locales[0].language != "zh") found.copy(translation = null) else found
    }
    if (sources.isCombined) {
        return listOf(
            R.string.ui_lyrics to sources.words, R.string.ui_card_romaji to sources.romaji, R.string.ui_card_translation to sources.translation,
        ).mapNotNull { (part, source) -> source?.let { "${getString(part)}: ${localizedLyricsProviderName(it)}" } }.joinToString(" · ")
    }
    // LiriQo gathers lyrics from other services, which are named after it.
    val upstream = plainProviderIdOrName.trim().substringAfter("liriqo:", "")
    if (upstream.isNotBlank()) return "${getString(R.string.provider_liriqo)} · $upstream"
    val providerRes = when (plainProviderIdOrName.trim().lowercase(Locale.ROOT)) {
        "local", "local lyrics" -> R.string.provider_local_plain_lyrics
        "netease", "netease lyrics", "netease cloud music", "\u7f51\u6613\u4e91\u6b4c\u8bcd", "\u7f51\u6613\u4e91\u97f3\u4e50" -> R.string.provider_netease_plain_lyrics
        "kugou" -> R.string.provider_kugou
        "qq", "qq music", "qqmusic" -> R.string.provider_qq_music
        "musixmatch" -> R.string.provider_musixmatch
        "apple" -> R.string.provider_apple
        "lrclib" -> R.string.provider_lrclib
        "spicy" -> R.string.provider_spicy
        "unison" -> R.string.provider_unison
        "amll" -> R.string.provider_amll
        "lrcred" -> R.string.provider_lrc_red
        "betterlyrics" -> R.string.provider_better_lyrics
        "liriqo" -> R.string.provider_liriqo
        "github-archive" -> R.string.provider_archive
        "auto" -> R.string.provider_automatic
        else -> null
    }
    return providerRes?.let { getString(it) }
        ?: plainProviderIdOrName.ifBlank { getString(R.string.provider_local_plain_lyrics) }
}

internal fun Context.localizedLyricsProvenance(provenance: String, providerId: String): String {
    if (provenance == LyricsStorage.PROVENANCE_DOWNLOADED || provenance == LyricsStorage.PROVENANCE_PROVIDER_CACHE) {
        val providerName = localizedLyricsProviderName(providerId)
        return if (providerId.isBlank() || providerId.trim().equals("local", ignoreCase = true)) {
            getString(R.string.ui_cache)
        } else {
            getString(R.string.local_source_cache_provider, providerName)
        }
    }

    val sourceRes = when (provenance) {
        LyricsStorage.PROVENANCE_MANUAL_IMPORT -> R.string.ui_import
        LyricsStorage.PROVENANCE_WORD_BY_WORD_FALLBACK -> R.string.ui_generated_from_word_by_word_lyrics
        else -> R.string.ui_local
    }
    return getString(sourceRes)
}

internal fun Context.localizedLyricsProvenance(info: LyricsStorage.StoredLyricsTextInfo): String {
    return localizedLyricsProvenance(info.provenance, info.providerId)
}

internal fun Context.localizedLocalLyricsSubtitle(item: LyricsStorage.LocalLyricsItem): String {
    val artistPart = item.artist.ifBlank { getString(R.string.ui_unknown_artist) }
    return artistPart + " · " + localizedLyricsProvenance(item.provenance, item.providerId)
}

internal fun Context.localizedLocalLyricsType(item: LyricsStorage.LocalLyricsItem): String {
    return getString(localLyricsTypeRes(item))
}

@StringRes
internal fun localLyricsTypeRes(item: LyricsStorage.LocalLyricsItem): Int = when {
    item.isUntimed -> R.string.ui_untimed_lyrics
    // Lyrics that time whole lines also save them there to carry the romaji.
    item.hasWordByWordLyrics && !LyricsSources.decode(item.providerId).isByLine -> R.string.ui_word_by_word
    item.hasLyricsText -> R.string.ui_plain
    else -> R.string.ui_unknown_type
}

internal fun Context.localizedLocalLyricsMeta(item: LyricsStorage.LocalLyricsItem): String {
    val dateText = if (item.modifiedTimeMillis > 0L) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(item.modifiedTimeMillis))
    } else {
        getString(R.string.ui_unknown_time)
    }

    val sizeText = when {
        item.sizeBytes >= 1024 * 1024 -> "%.1f MB".format(item.sizeBytes / 1024f / 1024f)
        item.sizeBytes >= 1024 -> "%.1f KB".format(item.sizeBytes / 1024f)
        item.sizeBytes > 0 -> "${item.sizeBytes} B"
        else -> getString(R.string.ui_unknown_size)
    }

    return "$dateText · $sizeText"
}

internal fun Context.localizedLyricsLookupMessage(error: LyricsLookupException): String {
    val providerName = localizedLyricsProviderName(error.providerId.ifBlank { error.providerName })
    val messageRes = when (error.errorType) {
        LyricsLookupErrorType.NotFound -> R.string.lyrics_lookup_not_found
        LyricsLookupErrorType.NeedCredential -> R.string.lyrics_lookup_need_credentials
        LyricsLookupErrorType.RateLimited -> R.string.lyrics_lookup_rate_limited
        LyricsLookupErrorType.RestrictedLyrics -> R.string.lyrics_lookup_restricted
        LyricsLookupErrorType.HttpError -> R.string.lyrics_lookup_http_failed
        LyricsLookupErrorType.NetworkError -> R.string.lyrics_lookup_network_failed
        LyricsLookupErrorType.ParseError -> R.string.lyrics_lookup_parse_failed
        LyricsLookupErrorType.NativeError -> R.string.lyrics_lookup_native_error
        LyricsLookupErrorType.Unknown -> R.string.lyrics_lookup_failed
    }
    return getString(messageRes, providerName)
}

/** What each source answered the last time that better lyrics were looked for. */
internal fun Context.localizedLastSearch(): String {
    val report = LyricsSearchReport.last ?: return getString(R.string.ui_last_search_none)
    val song = listOf(report.song.title, report.song.artist).filter { it.isNotBlank() }.joinToString(" · ") +
        report.otherTitles.distinct().joinToString("") { "\n\u2248 $it" }
    if (report.isProtected) return "$song\n\n${getString(R.string.ui_last_search_protected)}"
    fun describe(answer: LyricsSearchReport.Answer): String {
        val error = answer.error
        val found = when {
            error != null && error.errorType != LyricsLookupErrorType.NotFound -> localizedLyricsLookupMessage(error)
            !answer.hasLyrics -> getString(R.string.ui_source_no_lyrics) + answer.similar.let { if (it.isEmpty()) "" else " (\u2248 $it)" }
            else -> listOfNotNull(
                if (answer.hasWords) R.string.ui_word_by_word else R.string.ui_plain,
                R.string.ui_separate_voices.takeIf { answer.hasVoices },
                R.string.ui_card_romaji.takeIf { answer.hasRomaji },
                R.string.ui_card_translation.takeIf { answer.hasTranslation },
            ).joinToString(" · ") { getString(it) }
        }
        return found
    }
    val answers = report.answers.map { "${localizedLyricsProviderName(it.source.key)}: ${describe(it)}" } +
        report.english.map { "${localizedLyricsProviderName(it.source.key)} (${getString(R.string.ui_english)}): ${describe(it)}" }
    val chosen = report.chosen?.let { if (report.isSaved) localizedLyricsProviderName(it) else getString(R.string.ui_last_search_kept) }
    return listOfNotNull(song, answers.joinToString("\n"), chosen?.let { "→ $it" }).joinToString("\n\n")
}
