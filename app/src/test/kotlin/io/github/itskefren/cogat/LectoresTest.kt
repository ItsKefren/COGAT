package io.github.itskefren.cogat

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de los lectores de Epic y Steam.
 *
 * Los ejemplos son versiones reducidas de lo que devuelven las tiendas, con los
 * mismos campos que usa la app. Cada prueba recuerda un fallo real que ya ocurrió:
 * si vuelve a pasar, estas pruebas lo detectan al compilar.
 */
class LectoresTest {

    // ---------------------------------------------------------------
    // Epic
    // ---------------------------------------------------------------

    private val epicJson = """
{"data":{"Catalog":{"searchStore":{"elements":[
 {"title":"Skull and Bones Deluxe Edition","id":"skull1","offerType":"OTHERS",
  "productSlug":"skull-and-bones--deluxe-edition","catalogNs":{"mappings":[]},
  "keyImages":[{"type":"Thumbnail","url":"https://x/thumb.jpg"},{"type":"OfferImageWide","url":"https://x/wide.jpg"}],
  "price":{"totalPrice":{"fmtPrice":{"originalPrice":"COL${'$'} 100.000","discountPrice":"0"}}},
  "promotions":{"promotionalOffers":[{"promotionalOffers":[{"startDate":"2026-12-10T16:00:00.000Z","endDate":"2026-12-17T16:00:00.000Z","discountSetting":{"discountType":"PERCENTAGE","discountPercentage":0}}]}],"upcomingPromotionalOffers":[]}},
 {"title":"Con descuento","id":"desc1","offerType":"BASE_GAME","productSlug":"con-descuento",
  "promotions":{"promotionalOffers":[{"promotionalOffers":[{"startDate":"a","endDate":"b","discountSetting":{"discountPercentage":20}}]}],"upcomingPromotionalOffers":[]}},
 {"title":"Mystery Game 2","id":"mist1","offerType":"OTHERS","productSlug":"[]","keyImages":[],
  "promotions":{"promotionalOffers":[],"upcomingPromotionalOffers":[{"promotionalOffers":[{"startDate":"2026-12-17T16:00:00.000Z","endDate":"2026-12-18T16:00:00.000Z","discountSetting":{"discountPercentage":0}}]}]}},
 {"title":"Sin promos","id":"nada","promotions":null},
 {"title":"Juego normal gratis","id":"base1","offerType":"BASE_GAME","productSlug":"ignorado/home",
  "catalogNs":{"mappings":[{"pageSlug":"juego-normal/home"}]},
  "promotions":{"promotionalOffers":[{"promotionalOffers":[{"startDate":"s","endDate":"e","discountSetting":{"discountPercentage":0}}]}],"upcomingPromotionalOffers":[]}}
]}}}}
    """.trimIndent()

    @Test
    fun epic_detectaSoloLosJuegosRealmenteGratis() {
        val juegos = EpicApi.parsear(epicJson)

        assertEquals(
            listOf("Skull and Bones Deluxe Edition", "Mystery Game 2", "Juego normal gratis"),
            juegos.map { it.name }
        )
    }

    @Test
    fun epic_detectaRegalosDeTemporadaDeTipoOthers() {
        // Fallo real: "Skull and Bones" llega como OTHERS y se descartaba.
        val skull = EpicApi.parsear(epicJson).first { it.id == "skull1" }

        assertFalse(skull.upcoming)
        assertEquals("2026-12-17T16:00:00.000Z", skull.endDate)
        assertEquals("https://x/wide.jpg", skull.image)
        assertEquals(
            "https://store.epicgames.com/es-CO/p/skull-and-bones--deluxe-edition",
            skull.url
        )
        assertEquals("0", skull.finalPrice)
    }

    @Test
    fun epic_juegoMisteriosoAbreLaPaginaDeGratis() {
        // Fallo real: el identificador "[]" producía un enlace roto.
        val misterioso = EpicApi.parsear(epicJson).first { it.id == "mist1" }

        assertTrue(misterioso.upcoming)
        assertEquals("https://store.epicgames.com/es-CO/free-games", misterioso.url)
    }

    @Test
    fun epic_quitaElSufijoHomeDelEnlace() {
        val juego = EpicApi.parsear(epicJson).first { it.id == "base1" }

        assertEquals("https://store.epicgames.com/es-CO/p/juego-normal", juego.url)
    }

    @Test
    fun epic_respuestaSinFormatoEsperadoLanzaError() {
        assertTrue(lanzaFormatoInesperado { EpicApi.parsear("{}") })
        assertTrue(lanzaFormatoInesperado { EpicApi.parsear("esto no es json") })
    }

    // ---------------------------------------------------------------
    // Steam
    // ---------------------------------------------------------------

    private val steamHtml = """
<a href="https://store.steampowered.com/app/204450/Call_of_Juarez_Gunslinger/" data-ds-appid="204450" class="search_result_row"><span class="title">Call of Juarez&reg;: Gunslinger</span><div class="discount_block" data-price-final="0" data-discount="100"><div class="discount_pct">-100%</div><div class="discount_prices"><div class="discount_original_price">COL${'$'} 39.900,00</div><div class="discount_final_price">Gratis</div></div></div></a>
<a href="https://store.steampowered.com/bundle/1/" data-ds-appid="111,222,333" class="search_result_row"><span class="title">Un paquete</span><div data-discount="50"></div></a>
<a href="https://store.steampowered.com/app/999/" data-ds-appid="999" class="search_result_row"><span class="title">Juego &amp; Amigos</span><div class="discount_block" data-price-final="2500000" data-discount="75"><div class="discount_original_price">COL${'$'} 100.000,00</div><div class="discount_final_price">COL${'$'} 25.000,00</div></div></a>
    """.trimIndent()

    private fun respuestaSteam(html: String): String =
        JSONObject().put("results_html", html).toString()

    @Test
    fun steam_leeNombreDescuentoYPrecios() {
        val filas = SteamApi.parsearHtml(steamHtml)

        // El paquete (varios ids) se ignora.
        assertEquals(listOf("204450", "999"), filas.map { it.id })

        assertEquals("Call of Juarez®: Gunslinger", filas[0].name)
        assertEquals(100, filas[0].discount)
        assertEquals("Gratis", filas[0].finalPrice)

        assertEquals("Juego & Amigos", filas[1].name)
        assertEquals(75, filas[1].discount)
        assertEquals("COL$ 100.000,00", filas[1].originalPrice)
        assertEquals("COL$ 25.000,00", filas[1].finalPrice)
        assertEquals("https://store.steampowered.com/app/999/", filas[1].url)
    }

    @Test
    fun steam_juegosGratisSonLosDeCienPorCiento() {
        val gratis = SteamApi.juegosGratis(SteamApi.parsearHtml(steamHtml))

        assertEquals(listOf("204450"), gratis.map { it.id })
    }

    @Test
    fun steam_ofertasExcluyenGratisYRespetanElMinimo() {
        val filas = SteamApi.parsearHtml(steamHtml)

        assertEquals(listOf("999"), SteamApi.ofertas(filas, 50).map { it.id })
        assertTrue(SteamApi.ofertas(filas, 80).isEmpty())
    }

    @Test
    fun steam_respuestaSinResultsHtmlLanzaError() {
        // Fallo real: sin infinite=1, Steam respondía con "items" y no con
        // results_html, y la app mostraba "0 promociones" sin avisar.
        val formatoViejo = """{"desc":"","items":[{"name":"Algo","logo":"x"}]}"""

        assertTrue(lanzaFormatoInesperado { SteamApi.leerFilas(formatoViejo) })
        assertTrue(lanzaFormatoInesperado { SteamApi.leerFilas("no es json") })
    }

    @Test
    fun steam_resultadosIlegiblesLanzanError() {
        // Hay filas en la página pero ninguna se puede leer: cambió el HTML.
        val html = """<a data-ds-appid="5" class="fila_nueva">sin el formato de antes</a>"""

        assertTrue(lanzaFormatoInesperado { SteamApi.leerFilas(respuestaSteam(html)) })
    }

    @Test
    fun steam_sinResultadosNoEsUnError() {
        assertTrue(SteamApi.leerFilas(respuestaSteam("")).isEmpty())
    }

    // ---------------------------------------------------------------
    // Texto
    // ---------------------------------------------------------------

    @Test
    fun texto_convierteEntidadesYQuitaEtiquetas() {
        assertEquals("A & B 'x' A", Texto.limpiarHtml("A &amp; B &#39;x&#39; &#x41;"))
        assertEquals("Hola mundo", Texto.limpiarHtml("  <b>Hola</b> mundo "))
        assertEquals("&desconocida;", Texto.limpiarHtml("&desconocida;"))
    }

    private fun lanzaFormatoInesperado(bloque: () -> Unit): Boolean =
        try {
            bloque()
            false
        } catch (e: FormatoInesperadoException) {
            true
        }
}
