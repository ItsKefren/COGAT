package com.gamealerts.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SteamGame(
    val id: String,
    val packageId: String,
    val name: String,
    val image: String,
    val url: String
)

data class SteamDeal(
    val id: String,
    val name: String,
    val image: String,
    val url: String,
    val discount: Int,
    val originalPrice: String,
    val finalPrice: String
)

class SteamApi {

    private val searchUrl =
        "https://store.steampowered.com/search/results/" +
        "?specials=1&maxprice=free&json=1&count=100&cc=CO"

    private val dealsUrl =
        "https://store.steampowered.com/search/results/" +
        "?specials=1&json=1&count=100&cc=CO&l=spanish" +
        "&category1=998&infinite=1"

    fun getFreeGames(): List<SteamGame> {

        val result = mutableListOf<SteamGame>()

        val searchJson = requestJson(searchUrl)
        val html = searchJson.optString("results_html")

        val ids = Regex(
            """/app/(\d+)/"""
        ).findAll(html)
            .map { it.groupValues[1] }
            .distinct()
            .take(30)
            .toList()

        for (id in ids) {
            try {
                val game = getGameDetails(id)
                if (game != null) {
                    result.add(game)
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "GameAlerts",
                    "Error consultando Steam $id",
                    e
                )
            }
        }

        return result
    }
    /**
     * Juegos con descuento (no gratuitos) tomados de la búsqueda de ofertas
     * de Steam. Una sola petición: se lee todo del HTML de resultados.
     */
    fun getDeals(minDiscount: Int): List<SteamDeal> {

        val json = requestJson(dealsUrl)
        val html = json.optString("results_html")

        val titleRegex = Regex("<span class=\"title\">(.*?)</span>")
        val discountRegex = Regex("data-discount=\"(\\d+)\"")
        val originalRegex = Regex("discount_original_price\">(.*?)</div>")
        val finalRegex = Regex("discount_final_price\">(.*?)</div>")

        val deals = mutableListOf<SteamDeal>()

        // Cada resultado empieza en data-ds-appid="ID".
        val rows = html.split("data-ds-appid=\"").drop(1)

        for (row in rows) {
            val id = row.substringBefore("\"")

            // Los paquetes/bundles traen varios ids separados por coma.
            if (id.isEmpty() || !id.all { it.isDigit() }) continue

            val name = titleRegex.find(row)?.groupValues?.get(1)
                ?.let { limpiarHtml(it) }
                ?: continue

            val discount = discountRegex.find(row)
                ?.groupValues?.get(1)?.toIntOrNull()
                ?: continue

            // El 100 % ya lo cubre la sección de juegos gratis.
            if (discount < minDiscount || discount >= 100) continue

            val original = originalRegex.find(row)?.groupValues?.get(1)
                ?.let { limpiarHtml(it) } ?: ""

            val final = finalRegex.find(row)?.groupValues?.get(1)
                ?.let { limpiarHtml(it) } ?: ""

            deals.add(
                SteamDeal(
                    id = id,
                    name = name,
                    image = "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg",
                    url = "https://store.steampowered.com/app/$id/",
                    discount = discount,
                    originalPrice = original,
                    finalPrice = final
                )
            )
        }

        return deals
            .distinctBy { it.id }
            .sortedByDescending { it.discount }
            .take(60)
    }

    private fun limpiarHtml(texto: String): String =
        android.text.Html.fromHtml(
            texto,
            android.text.Html.FROM_HTML_MODE_LEGACY
        ).toString().trim()

        private fun getGameDetails(id: String): SteamGame? {

        val address =
            "https://store.steampowered.com/api/appdetails/" +
            "?appids=$id&cc=CO&l=spanish"

        val response = requestJson(address)
        val app = response.optJSONObject(id) ?: return null

        if (!app.optBoolean("success")) return null

        val data = app.optJSONObject("data") ?: return null

        if (data.optString("type") != "game") return null

        val price = data.optJSONObject("price_overview")
            ?: return null

        val discount = price.optInt("discount_percent", 0)
        val finalPrice = price.optInt("final", -1)

        // Solo promociones con descuento del 100%.
        if (discount != 100 || finalPrice != 0) return null

        return SteamGame(
            id = id,
            packageId = id,
            name = data.optString("name"),
            image = data.optString("header_image"),
            url = "https://store.steampowered.com/app/$id/"
        )
    }
        private fun requestJson(address: String): JSONObject {

        val connection =
            URL(address).openConnection() as HttpURLConnection

        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000

        connection.setRequestProperty(
            "User-Agent",
            "GameAlerts Android"
        )

        connection.setRequestProperty(
            "Accept",
            "application/json"
        )

        try {
            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            return JSONObject(response)

        } finally {
            connection.disconnect()
        }
    }
}