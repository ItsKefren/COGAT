package com.gamealerts.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class EpicGame(
    val id: String,
    val name: String,
    val image: String,
    val url: String,
    val startDate: String,
    val endDate: String,
    val upcoming: Boolean,
    val description: String = "",
    val originalPrice: String = "",
    val finalPrice: String = ""
)

class EpicApi {

    private val apiUrl =
        "https://store-site-backend-static.ak.epicgames.com/freeGamesPromotions?locale=es-CO&country=CO&allowCountries=CO"

    fun getFreeGames(): List<EpicGame> {
        val connection =
            URL(apiUrl).openConnection() as HttpURLConnection

        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000

        connection.setRequestProperty(
            "User-Agent",
            "GameAlerts Android"
        )

        try {
            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            return parseGames(JSONObject(response))

        } finally {
            connection.disconnect()
        }
    }
        private fun parseGames(json: JSONObject): List<EpicGame> {

        val result = mutableListOf<EpicGame>()

        val elements = json.getJSONObject("data")
            .getJSONObject("Catalog")
            .getJSONObject("searchStore")
            .getJSONArray("elements")

        for (i in 0 until elements.length()) {

            val game = elements.getJSONObject(i)

            if (game.optString("offerType") != "BASE_GAME") {
                continue
            }

            val promotions = game.optJSONObject("promotions")
                ?: continue

            val current = findFreeOffer(
                promotions,
                "promotionalOffers"
            )

            val upcoming = findFreeOffer(
                promotions,
                "upcomingPromotionalOffers"
            )

            val offer = current ?: upcoming ?: continue

            val mappings = game.optJSONObject("catalogNs")
                ?.optJSONArray("mappings")

            val slug = mappings
                ?.optJSONObject(0)
                ?.optString("pageSlug")
                ?.takeIf { it.isNotBlank() }
                ?: game.optString("productSlug")

            val image = pickImage(game.optJSONArray("keyImages"))

            val fmtPrice = game.optJSONObject("price")
                ?.optJSONObject("totalPrice")
                ?.optJSONObject("fmtPrice")

            val originalPrice = fmtPrice
                ?.optString("originalPrice", "")
                ?: ""

            val finalPrice = fmtPrice
                ?.optString("discountPrice", "")
                ?: ""

            result.add(
                EpicGame(
                    id = game.optString("id"),
                    name = game.optString("title"),
                    image = image,
                    url = "https://store.epicgames.com/es-CO/p/$slug",
                    startDate = offer.optString("startDate"),
                    endDate = offer.optString("endDate"),
                    upcoming = current == null,
                    description = game.optString("description"),
                    originalPrice = originalPrice,
                    finalPrice = finalPrice
                )
            )
        }

        return result
    }

    private fun pickImage(images: org.json.JSONArray?): String {
        if (images == null) return ""

        val preferred = listOf(
            "OfferImageWide",
            "DieselStoreFrontWide",
            "Thumbnail",
            "DieselGameBoxTall"
        )

        for (type in preferred) {
            for (i in 0 until images.length()) {
                val item = images.optJSONObject(i) ?: continue

                if (item.optString("type") == type) {
                    val url = item.optString("url")
                    if (url.isNotBlank()) return url
                }
            }
        }

        return ""
    }

    private fun findFreeOffer(
        promotions: JSONObject,
        key: String
    ): JSONObject? {

        val groups = promotions.optJSONArray(key)
            ?: return null

        for (i in 0 until groups.length()) {

            val offers = groups.getJSONObject(i)
                .optJSONArray("promotionalOffers")
                ?: continue

            for (j in 0 until offers.length()) {

                val offer = offers.getJSONObject(j)

                val discount = offer
                    .optJSONObject("discountSetting")
                    ?.optInt("discountPercentage", -1)

                if (discount == 0) {
                    return offer
                }
            }
        }

        return null
    }
}