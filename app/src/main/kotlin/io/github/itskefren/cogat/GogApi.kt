package io.github.itskefren.cogat

import org.json.JSONException
import org.json.JSONObject

data class GogGame(
    val id: String,
    val name: String,
    val image: String,
    val url: String,
    val originalPrice: String,
    val finalPrice: String
)

class GogApi {

    /**
     * Juegos de GOG que ahora mismo cuestan 0 (sin demos).
     *
     * @throws ConexionException si no hay red o GOG no responde.
     * @throws FormatoInesperadoException si la respuesta no se puede leer.
     */
    fun getFreeGames(): List<GogGame> =
        parsear(Http.leerTexto(URL_GRATIS))

    companion object {

        // Catálogo público de GOG filtrado por precio 0.
        const val URL_GRATIS =
            "https://catalog.gog.com/v1/catalog?price=between:0,0" +
                "&discounted=eq:true&order=desc:trending&productType=in:game" +
                "&countryCode=CO&locale=es-CO&currencyCode=COP"

        /**
         * Lee el JSON del catálogo y se queda con los productos de precio 0.
         * Las demos (tag "demo") se descartan.
         */
        fun parsear(respuesta: String): List<GogGame> {
            val productos = try {
                JSONObject(respuesta).getJSONArray("products")
            } catch (e: JSONException) {
                throw FormatoInesperadoException(
                    "GOG: la respuesta no trae products (${e.message})"
                )
            }

            var conPrecio = 0
            val juegos = mutableListOf<GogGame>()

            for (i in 0 until productos.length()) {
                val producto = productos.optJSONObject(i) ?: continue
                val precio = producto.optJSONObject("price") ?: continue
                conPrecio++

                val montoFinal = precio.optJSONObject("finalMoney")
                    ?.optString("amount")?.toDoubleOrNull() ?: continue
                if (montoFinal != 0.0) continue
                if (esDemo(producto)) continue

                val id = producto.optString("id")
                val nombre = producto.optString("title")
                if (id.isBlank() || nombre.isBlank()) continue

                val montoBase = precio.optJSONObject("baseMoney")
                    ?.optString("amount")?.toDoubleOrNull() ?: 0.0

                val imagen = producto.optString("coverHorizontal")
                    .ifBlank { producto.optString("coverVertical") }

                val enlace = producto.optString("storeLink")
                    .ifBlank { "https://www.gog.com/game/${producto.optString("slug")}" }

                juegos.add(
                    GogGame(
                        id = id,
                        name = nombre,
                        image = imagen,
                        url = enlace,
                        originalPrice = if (montoBase > 0) precio.optString("base") else "",
                        finalPrice = precio.optString("final")
                    )
                )
            }

            // Hay productos pero ninguno trae precio: GOG cambió el formato.
            if (productos.length() > 0 && conPrecio == 0) {
                throw FormatoInesperadoException(
                    "GOG: hay productos pero ninguno trae precio"
                )
            }

            return juegos.distinctBy { it.id }.take(30)
        }

        private fun esDemo(producto: JSONObject): Boolean {
            val etiquetas = producto.optJSONArray("tags") ?: return false

            for (i in 0 until etiquetas.length()) {
                val etiqueta = etiquetas.optJSONObject(i) ?: continue
                if (etiqueta.optString("slug") == "demo") return true
            }

            return false
        }
    }
}
