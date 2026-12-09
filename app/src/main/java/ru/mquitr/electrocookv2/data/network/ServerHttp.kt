package ru.mquitr.electrocookv2.data.network

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL

/** Единая политика сетевого доступа для всех трёх клиентов API. */
internal object ServerHttp {
    fun open(
        baseUrl: String,
        endpoint: String,
        connectTimeout: Int,
        readTimeout: Int,
        accept: String
    ): HttpURLConnection {
        val address = ServerAddress.normalize(baseUrl)
        val url = URL(address + endpoint)
        // Локальный HTTP направляем прямо на указанный IP, без прокси.
        val connection = if (url.protocol == "http") {
            url.openConnection(Proxy.NO_PROXY)
        } else {
            url.openConnection()
        } as HttpURLConnection
        return connection.apply {
            requestMethod = "GET"
            this.connectTimeout = connectTimeout
            this.readTimeout = readTimeout
            instanceFollowRedirects = false
            useCaches = false
            setRequestProperty("Accept", accept)
        }
    }

    suspend fun readJson(connection: HttpURLConnection, maxBytes: Int): String {
        if (connection.contentLengthLong > maxBytes.toLong()) {
            throw IOException("Ответ сервера слишком большой")
        }
        return connection.inputStream.use { readLimited(it, maxBytes) }
    }

    suspend fun readLimited(input: InputStream, maxBytes: Int): String {
        require(maxBytes > 0)
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count == -1) break
            if (count > maxBytes - output.size()) {
                throw IOException("Ответ сервера слишком большой")
            }
            output.write(buffer, 0, count)
        }
        return output.toString("UTF-8")
    }
}
