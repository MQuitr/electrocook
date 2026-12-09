
package ru.mquitr.electrocookv2.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException

object ServerHealthClient {

    suspend fun checkConnection(
        baseUrl: String
    ): String = withContext(Dispatchers.IO) {

        val connection = ServerHttp.open(
            baseUrl = baseUrl,
            endpoint = "/api/health",
            connectTimeout = 5000,
            readTimeout = 5000,
            accept = "application/json"
        )

        try {
            if (connection.responseCode != 200) {
                throw IOException(
                    "Сервер вернул HTTP ${connection.responseCode}"
                )
            }

            val response = ServerHttp.readJson(connection, 64 * 1024)

            val json = JSONObject(response)

            if (json.optString("status") != "ok") {
                throw IOException(
                    "Сервер вернул неожиданный статус"
                )
            }

            val service = json.optString(
                "service",
                "ElectroCookServer"
            )

            val apiVersion = json.optString(
                "apiVersion",
                "v1"
            )

            "$service, API $apiVersion"

        } finally {
            connection.disconnect()
        }
    }
}
