
package ru.mquitr.electrocookv2.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import ru.mquitr.electrocookv2.domain.model.RecipePackage
import java.io.IOException

object PackagesApiClient {

    suspend fun getPackages(
        baseUrl: String
    ): List<RecipePackage> = withContext(Dispatchers.IO) {

        val connection = ServerHttp.open(
            baseUrl = baseUrl,
            endpoint = "/api/packages",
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

            val response = ServerHttp.readJson(connection, 1024 * 1024)

            val jsonArray = JSONArray(response)

            if (jsonArray.length() > 200) {
                throw IOException("Слишком много пакетов в каталоге")
            }
            val packageIds = mutableSetOf<String>()

            buildList {

                for (index in 0 until jsonArray.length()) {

                    val item = jsonArray.getJSONObject(index)
                    val id = item.getString("id")
                    val count = item.getInt("recipeCount")
                    val version = item.getInt("version")
                    if (!id.matches(Regex("[a-z0-9_-]{1,64}")) ||
                        !packageIds.add(id) || count < 0 || version <= 0
                    ) {
                        throw IOException("Некорректный пакет в каталоге")
                    }

                    add(
                        RecipePackage(
                            id = id,
                            title = item.getString("title"),
                            description = item.getString("description"),
                            recipeCount = count,
                            version = version,
                            sizeBytes = null
                        )
                    )
                }
            }

        } finally {
            connection.disconnect()
        }
    }
}
