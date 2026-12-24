package com.gamealerts.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SteamGame(
    val id: String,
    val packageId: String,
    val name: String,
    val image: String,
    val url: String,
    val tienda: String = "STEAM"
)

data class SteamDeal(
    val id: String,
    val name: String,
    val image: String,
    val url: String,
    val discount: Int,
    val originalPrice: String,
    val finalPrice: String,
    val tienda: String = "STEAM"
)

class SteamApi {
    fun getFreeGames(): List<SteamGame> {
        // infinite=1 es lo que hace que Steam devuelva results_html.
        val html = JSONObject(Red.leer(
            "https://store.steampowered.com/search/results/?specials=1&maxprice=free&infinite=1&count=100&cc=CO"
        )).getString("results_html")

        return html.split("data-ds-appid=\"").drop(1).mapNotNull { row ->
            val id = row.substringBefore("\"")
            val name = Regex("<span class=\"title\">(.*?)</span>").find(row)?.groupValues?.get(1)
            if (name == null || !id.all { it.isDigit() } || !row.contains("data-discount=\"100\"")) null
            else SteamGame(
                id, id, android.text.Html.fromHtml(name, 0).toString(),
                "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg",
                "https://store.steampowered.com/app/$id/"
            )
        }.distinctBy { it.id }
    }
}
