package com.andsi.airlyrics.lyrics.providers

import android.os.SystemClock
import com.andsi.airlyrics.BuildConfig
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Asks one public lyrics service. The app always says its own name, as these services require, and leaves them
 * alone for as long as they ask when there have been too many requests.
 */
internal class LyricsWebClient(
    private val providerId: String,
    private val providerName: String,
    private val headers: Map<String, String> = emptyMap(),
    private val uptimeMillis: () -> Long = SystemClock::elapsedRealtime,
    private val open: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    @Volatile private var restUntilMs = 0L

    /** The body of the answer, or null if the service does not have it. */
    fun get(address: String, token: LyricsLookupCancellationToken?): String? {
        token?.throwIfCancellationRequested()
        if (uptimeMillis() < restUntilMs) throw failure(LyricsLookupErrorType.RateLimited, "$providerName asked to wait")
        try {
            val connection = open(URL(address))
            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach(connection::setRequestProperty)
                return when (val status = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val bytes = connection.inputStream.use { it.readUpTo(MAX_BYTES) }
                        token?.throwIfCancellationRequested()
                        bytes.toString(Charsets.UTF_8)
                    }
                    // Without a key of its own, the app only gets what these services give to everybody.
                    HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_NOT_FOUND, HTTP_UNPROCESSABLE -> null
                    HTTP_TOO_MANY_REQUESTS -> {
                        rest(connection.getHeaderField("Retry-After"))
                        throw failure(LyricsLookupErrorType.RateLimited, "$providerName answered $status")
                    }
                    else -> throw failure(LyricsLookupErrorType.HttpError, "$providerName answered $status")
                }
            } finally {
                connection.disconnect()
            }
        } catch (error: IOException) {
            token?.throwIfCancellationRequested()
            throw failure(LyricsLookupErrorType.NetworkError, "$providerName is unreachable", error)
        }
    }

    fun failure(type: LyricsLookupErrorType, message: String, cause: Throwable? = null) =
        LyricsLookupException(providerId, providerName, type, message, cause)

    private fun rest(retryAfter: String?) {
        val seconds = retryAfter?.trim()?.toLongOrNull()?.coerceIn(MIN_REST_S, MAX_REST_S) ?: DEFAULT_REST_S
        restUntilMs = uptimeMillis() + seconds * 1_000L
    }

    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = read(buffer)
            if (count < 0) return output.toByteArray()
            if (output.size() + count > limit) throw IOException("Response is too large")
            output.write(buffer, 0, count)
        }
    }

    companion object {
        const val USER_AGENT = "AirLyrics-Plus/${BuildConfig.VERSION_NAME} " +
            "(https://github.com/synakuno/AirLyrics-Plus; contact: https://github.com/synakuno/AirLyrics-Plus/issues)"
        private const val HTTP_UNPROCESSABLE = 422
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 12_000
        private const val MAX_BYTES = 4 * 1024 * 1024
        private const val DEFAULT_REST_S = 60L
        private const val MIN_REST_S = 5L
        private const val MAX_REST_S = 3_600L

        fun query(vararg parameters: Pair<String, String>): String = parameters
            .filter { it.second.isNotBlank() }
            .joinToString("&") { (name, value) -> "$name=${URLEncoder.encode(value.trim(), "UTF-8")}" }
    }
}
