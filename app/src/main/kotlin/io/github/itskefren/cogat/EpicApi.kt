package io.github.itskefren.cogat

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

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

    /**
     * @throws ConexionException si no hay red o Epic no responde.
     * @throws FormatoInesperadoException si la respuesta no tiene la forma esperada.
     */
    fun getFreeGames(): List<EpicGame> = parsear(Http.leerTexto(API_URL))

    companion object {

        const val API_URL =
            "https://store-site-backend-static.ak.epicgames.com/freeGamesPromotions" +
                "?locale=es-CO&country=CO&allowCountries=CO"

        private const val PAGINA_GRATIS = "https://store.epicgames.com/es-CO/free-games"

        // Orden de preferencia de las imágenes: primero las horizontales.
        private val TIPOS_DE_IMAGEN = listOf(
            "OfferImageWide",
            "DieselStoreFrontWide",
            "Thumbnail",
            "DieselGameBoxTall"
        )

        /**
         * Convierte la respuesta de Epic en la lista de juegos con promoción
         * gratuita (activa o próxima).
         *
         * No se filtra por tipo de oferta: los regalos de temporada, como
         * "Skull and Bones" en las fiestas, llegan como "OTHERS" y no como
         * "BASE_GAME". Lo que decide si es gratis es la promoción con 0 %
         * de precio, que solo tienen los regalos reales.
         */
        fun parsear(respuesta: String): List<EpicGame> {

            val elementos = try {
                JSONObject(respuesta)
                    .getJSONObject("data")
                    .getJSONObject("Catalog")
                    .getJSONObject("searchStore")
                    .getJSONArray("elements")
            } catch (e: JSONException) {
                throw FormatoInesperadoException(
                    "Epic: la respuesta no trae la lista de juegos (${e.message})"
                )
            }

            val resultado = mutableListOf<EpicGame>()

            for (i in 0 until elementos.length()) {
                val juego = elementos.optJSONObject(i) ?: continue

                val promociones = juego.optJSONObject("promotions") ?: continue

                val activa = buscarOfertaGratis(promociones, "promotionalOffers")
                val proxima = buscarOfertaGratis(promociones, "upcomingPromotionalOffers")

                val oferta = activa ?: proxima ?: continue

                val precios = juego.optJSONObject("price")
                    ?.optJSONObject("totalPrice")
                    ?.optJSONObject("fmtPrice")

                resultado.add(
                    EpicGame(
                        id = juego.optString("id"),
                        name = juego.optString("title"),
                        image = elegirImagen(juego.optJSONArray("keyImages")),
                        url = direccionTienda(juego),
                        startDate = oferta.optString("startDate"),
                        endDate = oferta.optString("endDate"),
                        upcoming = activa == null,
                        description = juego.optString("description"),
                        originalPrice = precios?.optString("originalPrice", "") ?: "",
                        finalPrice = precios?.optString("discountPrice", "") ?: ""
                    )
                )
            }

            return resultado
        }

        private fun direccionTienda(juego: JSONObject): String {
            val mapeos = juego.optJSONObject("catalogNs")?.optJSONArray("mappings")

            val identificador = (
                mapeos?.optJSONObject(0)
                    ?.optString("pageSlug")
                    ?.takeIf { it.isNotBlank() }
                    ?: juego.optString("productSlug")
                ).removeSuffix("/home")

            // Los "juegos misteriosos" traen "[]" como identificador: en ese
            // caso se abre la página general de juegos gratis.
            return if (identificador.isBlank() || identificador.startsWith("[")) {
                PAGINA_GRATIS
            } else {
                "https://store.epicgames.com/es-CO/p/$identificador"
            }
        }

        private fun elegirImagen(imagenes: JSONArray?): String {
            if (imagenes == null) return ""

            for (tipo in TIPOS_DE_IMAGEN) {
                for (i in 0 until imagenes.length()) {
                    val imagen = imagenes.optJSONObject(i) ?: continue

                    if (imagen.optString("type") == tipo) {
                        val direccion = imagen.optString("url")
                        if (direccion.isNotBlank()) return direccion
                    }
                }
            }

            return ""
        }

        /** Busca una oferta con descuento del 100 % (porcentaje de precio = 0). */
        private fun buscarOfertaGratis(
            promociones: JSONObject,
            clave: String
        ): JSONObject? {

            val grupos = promociones.optJSONArray(clave) ?: return null

            for (i in 0 until grupos.length()) {
                val ofertas = grupos.optJSONObject(i)
                    ?.optJSONArray("promotionalOffers")
                    ?: continue

                for (j in 0 until ofertas.length()) {
                    val oferta = ofertas.optJSONObject(j) ?: continue

                    val porcentaje = oferta
                        .optJSONObject("discountSetting")
                        ?.optInt("discountPercentage", -1)

                    if (porcentaje == 0) return oferta
                }
            }

            return null
        }
    }
}
