package com.gamealerts.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Red {
    fun leer(address: String): String {
        val c = URL(address).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "LootRadar/4.0 (Android)")
        try {
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}

fun nombreTienda(t: String) = when (t) {
    "EPIC" -> "Epic Games"
    "GOG" -> "GOG"
    "KEY" -> "Key gratis"
    else -> "Steam"
}

/** Juegos de pago que GOG está regalando (100 % de descuento). */
object GogApi {
    fun getFreeGames(): List<SteamGame> {
        val products = JSONObject(Red.leer(
            "https://catalog.gog.com/v1/catalog?limit=48&price=between:0,0&discounted=eq:true" +
                "&productType=in:game,pack&countryCode=CO&locale=en-US&currencyCode=USD"
        )).getJSONArray("products")

        return (0 until products.length()).map { i ->
            val p = products.getJSONObject(i)
            val id = "gog-" + p.getString("id")
            SteamGame(
                id, id, p.getString("title"), p.optString("coverHorizontal"),
                p.optString("storeLink", "https://www.gog.com/en/game/" + p.optString("slug")),
                "GOG"
            )
        }
    }
}

/** Keys, DLC y regalos para PC. Datos de GamerPower.com. */
object KeysApi {
    fun getGiveaways(): List<SteamGame> {
        val text = Red.leer("https://www.gamerpower.com/api/giveaways?platform=pc").trim()
        // Sin regalos activos, la API responde con un objeto en vez de una lista.
        if (!text.startsWith("[")) return emptyList()
        val array = JSONArray(text)

        return (0 until array.length()).map { i ->
            val g = array.getJSONObject(i)
            val id = "key-" + g.getString("id")
            SteamGame(
                id, id, g.getString("title"), g.optString("image"),
                g.optString("open_giveaway_url"), "KEY"
            )
        }
    }
}

/** Ofertas de Steam, GOG y Epic según CheapShark (precios en USD). */
object DealsApi {
    private val tiendas = mapOf(1 to "STEAM", 7 to "GOG", 25 to "EPIC")

    fun getDeals(): List<SteamDeal> {
        val result = mutableListOf<SteamDeal>()

        for ((storeId, tienda) in tiendas) {
            for (page in 0..2) {
                val array = JSONArray(Red.leer(
                    "https://www.cheapshark.com/api/1.0/deals?storeID=$storeId" +
                        "&sortBy=Savings&onSale=1&pageSize=60&pageNumber=$page"
                ))
                var menor = 100.0

                for (i in 0 until array.length()) {
                    val d = array.getJSONObject(i)
                    val savings = d.getDouble("savings")
                    menor = minOf(menor, savings)
                    if (savings < 50 || savings >= 99.99) continue

                    val app = d.optString("steamAppID")
                    result.add(SteamDeal(
                        id = "$tienda-" + d.getString("gameID"),
                        name = d.getString("title"),
                        image = if (app.isNotBlank() && app != "null")
                            "https://cdn.akamai.steamstatic.com/steam/apps/$app/header.jpg"
                        else d.optString("thumb"),
                        url = "https://www.cheapshark.com/redirect?dealID=" + d.getString("dealID"),
                        discount = savings.toInt(),
                        originalPrice = "US$" + d.getString("normalPrice"),
                        finalPrice = "US$" + d.getString("salePrice"),
                        tienda = tienda
                    ))
                }
                // Ya no quedan descuentos del 90 % en las páginas siguientes.
                if (array.length() < 60 || menor < 90) break
            }
        }
        return result.distinctBy { it.id }.sortedByDescending { it.discount }
    }
}
