package com.prism.companion.live

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CloudFace(
    val id: String,
    val name: String,
    val category: String,
    val palette: Int,
    val opacity: Float,
    val subtitle: String
)

/**
 * PRISM-hosted cloud recipe catalogue. Recipes are downloaded from the repository
 * and rendered locally into the validated WA37V1 CA3 template before transfer.
 */
object CloudFaceRepository {
    private const val CATALOG_URL =
        "https://raw.githubusercontent.com/scrolltrapsboy-commits/PRISM/main/cloud-faces/catalog.json"

    suspend fun load(): List<CloudFace> = withContext(Dispatchers.IO) {
        val connection = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            require(connection.responseCode in 200..299) {
                "Cloud gallery returned HTTP ${connection.responseCode}"
            }
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val faces = root.optJSONArray("faces") ?: error("Cloud gallery has no faces list")
            buildList {
                for (index in 0 until faces.length()) {
                    val item = faces.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name")
                    val palette = item.optInt("palette", -1)
                    val opacity = item.optDouble("opacity", 0.5).toFloat()
                    if (id.isBlank() || name.isBlank() || palette !in 0..15 || opacity !in 0.05f..0.85f) continue
                    add(CloudFace(
                        id, name, item.optString("category", "Cloud"),
                        palette, opacity, item.optString("subtitle", "PRISM cloud design")
                    ))
                }
            }.also { require(it.isNotEmpty()) { "Cloud gallery is empty or invalid" } }
        } finally {
            connection.disconnect()
        }
    }
}
