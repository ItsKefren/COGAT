package io.github.itskefren.cogat

import org.json.JSONArray

fun nombreTienda(t: String) = when (t) {
    "EPIC" -> "Epic Games"
    "GOG" -> "GOG"
    "KEY" -> "Key gratis"
    else -> "Steam"
}

/** Título sin la tienda ni «Giveaway», para reconocer el mismo juego. */
fun tituloBase(nombre: String) = nombre
    .replace(Regex("\\(.*?\\)"), "")
    .replace(Regex("(?i)\\b(key|giveaway)\\b"), "")
    .lowercase()
    .filter { it.isLetterOrDigit() }

/** Keys, DLC y regalos para PC. Datos de GamerPower.com. */
object KeysApi {
    fun getGiveaways(): List<SteamGame> {
        val text = Http.leerTexto("https://www.gamerpower.com/api/giveaways?platform=pc").trim()
        // Sin regalos activos, la API responde con un objeto en vez de una lista.
        if (!text.startsWith("[")) return emptyList()
        val array = JSONArray(text)

        return (0 until array.length()).map { i ->
            val g = array.getJSONObject(i)
            val id = "key-" + g.getString("id")
            SteamGame(id, id, g.getString("title"), g.optString("image"),
                g.optString("open_giveaway_url"), "KEY")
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
                val array = JSONArray(Http.leerTexto(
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
                if (array.length() < 60 || menor < 90) break
            }
        }
        return result.distinctBy { it.id }.sortedByDescending { it.discount }
    }
}
