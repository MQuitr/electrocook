
package ru.mquitr.electrocookv2.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object PackageArchiveClient {

    private const val MAX_DOWNLOAD_BYTES = 40L * 1024 * 1024

    suspend fun download(
        baseUrl: String,
        packageId: String,
        destination: File
    ) = withContext(Dispatchers.IO) {

        require(packageId.matches(Regex("[a-z0-9_-]{1,64}"))) {
            "Некорректный идентификатор пакета"
        }

        val connection = ServerHttp.open(
            baseUrl = baseUrl,
            endpoint = "/api/packages/$packageId/download",
            connectTimeout = 10000,
            readTimeout = 30000,
            accept = "application/zip"
        )

        try {
            if (connection.responseCode != 200) {
                throw IOException(
                    "Ошибка скачивания: HTTP ${connection.responseCode}"
                )
            }

            val declaredSize = connection.contentLengthLong

            if (declaredSize > MAX_DOWNLOAD_BYTES) {
                throw IOException("Архив слишком большой")
            }

            connection.inputStream.use { input ->
                destination.outputStream().buffered().use { output ->

                    val buffer = ByteArray(8192)
                    var downloaded = 0L

                    while (true) {
                        currentCoroutineContext().ensureActive()

                        val count = input.read(buffer)

                        if (count == -1) break

                        downloaded += count

                        if (downloaded > MAX_DOWNLOAD_BYTES) {
                            throw IOException("Превышен размер архива")
                        }

                        output.write(buffer, 0, count)
                    }
                }
            }

            if (destination.length() == 0L) {
                throw IOException("Сервер вернул пустой архив")
            }

        } finally {
            connection.disconnect()
        }
    }
}
