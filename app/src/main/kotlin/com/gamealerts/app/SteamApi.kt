package com.gamealerts.app

import org.json.JSONException
import org.json.JSONObject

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
<<<<<<< HEAD

    /**
     * Juegos que ahora mismo están al 100 % de descuento.
     *
     * @throws ConexionException si no hay red o Steam no responde.
     * @throws FormatoInesperadoException si la respuesta no se puede leer.
     */
    fun getFreeGames(): List<SteamGame> =
        juegosGratis(leerFilas(Http.leerTexto(URL_GRATIS)))

    /** Juegos con descuento (no gratuitos) de [minDiscount] % o más. */
    fun getDeals(minDiscount: Int): List<SteamDeal> =
        ofertas(leerFilas(Http.leerTexto(URL_OFERTAS)), minDiscount)

    companion object {
=======
    fun getFreeGames(): List<SteamGame> {
        // infinite=1 es lo que hace que Steam devuelva results_html.
        val html = JSONObject(Red.leer(
            "https://store.steampowered.com/search/results/?specials=1&maxprice=free&infinite=1&count=100&cc=CO"
        )).getString("results_html")
>>>>>>> branch 'main' of https://github.com/ItsKefren/GameAlerts

<<<<<<< HEAD
        // Juegos (category1=998) con descuento. Hace falta infinite=1: sin eso
        // Steam responde con otro formato, sin results_html, y la lista sale vacía.
        private const val BASE =
            "https://store.steampowered.com/search/results/" +
                "?specials=1&json=1&count=100&cc=CO&l=spanish&category1=998&infinite=1"

        const val URL_GRATIS = "$BASE&maxprice=free"
        const val URL_OFERTAS = BASE

        private val TITULO = Regex("<span class=\"title\">(.*?)</span>")
        private val DESCUENTO = Regex("data-discount=\"(\\d+)\"")
        private val PRECIO_ORIGINAL = Regex("discount_original_price\">(.*?)</div>")
        private val PRECIO_FINAL = Regex("discount_final_price\">(.*?)</div>")

        private const val MARCA_DE_FILA = "data-ds-appid=\""

        fun juegosGratis(filas: List<SteamDeal>): List<SteamGame> =
            filas
                .filter { it.discount >= 100 }
                .distinctBy { it.id }
                .take(30)
                .map {
                    SteamGame(
                        id = it.id,
                        packageId = it.id,
                        name = it.name,
                        image = it.image,
                        url = it.url
                    )
                }

        fun ofertas(filas: List<SteamDeal>, descuentoMinimo: Int): List<SteamDeal> =
            filas
                // El 100 % ya lo cubre la sección de juegos gratis.
                .filter { it.discount in descuentoMinimo..99 }
                .distinctBy { it.id }
                .sortedByDescending { it.discount }
                .take(60)

        /**
         * Lee la respuesta JSON de la búsqueda de Steam y devuelve todas las
         * filas con descuento.
         */
        fun leerFilas(respuesta: String): List<SteamDeal> {

            val html = try {
                val json = JSONObject(respuesta)

                if (!json.has("results_html")) {
                    throw FormatoInesperadoException(
                        "Steam: la respuesta no trae results_html"
                    )
                }

                json.getString("results_html")
            } catch (e: JSONException) {
                throw FormatoInesperadoException(
                    "Steam: la respuesta no es JSON válido (${e.message})"
                )
            }

            val filas = parsearHtml(html)

            // Hay resultados en la página pero ninguno se pudo leer: Steam
            // cambió el HTML. Sin esto la app mostraría "0 promociones".
            if (filas.isEmpty() && html.contains(MARCA_DE_FILA)) {
                throw FormatoInesperadoException(
                    "Steam: hay resultados pero no se pudo leer ninguno"
                )
            }

            return filas
        }

        /** Lee cada resultado del HTML (id, nombre, descuento y precios). */
        fun parsearHtml(html: String): List<SteamDeal> {
            val filas = mutableListOf<SteamDeal>()

            // Cada resultado empieza en data-ds-appid="ID".
            for (trozo in html.split(MARCA_DE_FILA).drop(1)) {
                val id = trozo.substringBefore("\"")

                // Los paquetes (bundles) traen varios ids separados por coma.
                if (id.isEmpty() || !id.all { it.isDigit() }) continue

                val nombre = TITULO.find(trozo)?.groupValues?.get(1)
                    ?.let { Texto.limpiarHtml(it) }
                    ?.takeIf { it.isNotBlank() }
                    ?: continue

                val descuento = DESCUENTO.find(trozo)
                    ?.groupValues?.get(1)?.toIntOrNull()
                    ?: continue

                filas.add(
                    SteamDeal(
                        id = id,
                        name = nombre,
                        image = "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg",
                        url = "https://store.steampowered.com/app/$id/",
                        discount = descuento,
                        originalPrice = PRECIO_ORIGINAL.find(trozo)
                            ?.groupValues?.get(1)?.let { Texto.limpiarHtml(it) } ?: "",
                        finalPrice = PRECIO_FINAL.find(trozo)
                            ?.groupValues?.get(1)?.let { Texto.limpiarHtml(it) } ?: ""
                    )
                )
            }

            return filas
        }
=======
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
>>>>>>> branch 'main' of https://github.com/ItsKefren/GameAlerts
    }
}
