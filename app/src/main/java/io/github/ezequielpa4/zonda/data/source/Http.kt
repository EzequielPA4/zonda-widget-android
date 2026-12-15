package io.github.ezequielpa4.zonda.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.zip.GZIPInputStream
import javax.net.ssl.HttpsURLConnection

data class HttpResponse(val code: Int, val body: String, val headers: Map<String, String>)

/** Lo mínimo que necesitan las fuentes del clima. Se reemplaza por uno falso en las pruebas. */
fun interface HttpClient {
    suspend fun get(url: String, headers: Map<String, String>): HttpResponse
}

/** Errores de red explicables en palabras simples en el diagnóstico. */
class FetchException(val kind: FetchError, cause: Throwable? = null) : IOException(kind.name, cause)

enum class FetchError { NO_CONNECTION, TIMEOUT, SERVER_ERROR, RATE_LIMITED, BAD_DATA, BLOCKED }

/** Cliente con HttpsURLConnection: solo HTTPS, con tiempos de espera cortos y gzip. */
class UrlConnectionClient(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 15_000,
) : HttpClient {
    override suspend fun get(url: String, headers: Map<String, String>): HttpResponse = withContext(Dispatchers.IO) {
        require(url.startsWith("https://")) { "Solo HTTPS" }
        val conn = URL(url).openConnection() as HttpsURLConnection
        try {
            conn.connectTimeout = connectTimeoutMs
            conn.readTimeout = readTimeoutMs
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Accept-Encoding", "gzip")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            val raw = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val stream = if (conn.contentEncoding.equals("gzip", ignoreCase = true)) GZIPInputStream(raw) else raw
            val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val h = conn.headerFields.filterKeys { it != null }.mapValues { it.value.firstOrNull().orEmpty() }
                .mapKeys { it.key.lowercase() }
            HttpResponse(code, body, h)
        } catch (e: SocketTimeoutException) {
            throw FetchException(FetchError.TIMEOUT, e)
        } catch (e: IOException) {
            if (e is FetchException) throw e
            throw FetchException(FetchError.NO_CONNECTION, e)
        } finally {
            conn.disconnect()
        }
    }
}

internal fun HttpResponse.requireOk(): HttpResponse = when {
    code == HttpURLConnection.HTTP_OK || code == HttpURLConnection.HTTP_NOT_MODIFIED -> this
    code == 429 -> throw FetchException(FetchError.RATE_LIMITED)
    code == 403 -> throw FetchException(FetchError.BLOCKED)
    else -> throw FetchException(FetchError.SERVER_ERROR)
}
