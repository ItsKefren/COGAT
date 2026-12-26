package io.github.itskefren.cogat

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class MonitorState(context: Context) {

    private val prefs = context.getSharedPreferences(
        "monitor_state",
        Context.MODE_PRIVATE
    )

    fun guardarEpic(total: Int, estado: String) {
        prefs.edit()
            .putInt("epic_total", total)
            .putString("epic_estado", estado)
            .apply()
    }

    fun guardarSteam(total: Int, estado: String) {
        prefs.edit()
            .putInt("steam_total", total)
            .putString("steam_estado", estado)
            .apply()
    }

    fun guardarGog(total: Int, estado: String) {
        prefs.edit()
            .putInt("gog_total", total)
            .putString("gog_estado", estado)
            .apply()
    }

    fun guardarGogGames(games: List<GogGame>) {
        val array = JSONArray()

        games.forEach { game ->
            val item = JSONObject()

            item.put("id", game.id)
            item.put("name", game.name)
            item.put("image", game.image)
            item.put("url", game.url)
            item.put("originalPrice", game.originalPrice)
            item.put("finalPrice", game.finalPrice)

            array.put(item)
        }

        prefs.edit()
            .putString("gog_games", array.toString())
            .apply()
    }

    fun obtenerGogGames(): List<GogGame> {
        val json = prefs.getString("gog_games", null)
            ?: return emptyList()

        val array = JSONArray(json)
        val games = mutableListOf<GogGame>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            games.add(
                GogGame(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    image = item.optString("image"),
                    url = item.optString("url"),
                    originalPrice = item.optString("originalPrice"),
                    finalPrice = item.optString("finalPrice")
                )
            )
        }

        return games
    }

    fun obtenerGogTotal(): Int =
        prefs.getInt("gog_total", 0)

    fun obtenerGogEstado(): String =
        prefs.getString(
            "gog_estado",
            "Esperando consulta"
        )!!

    fun guardarEpicGames(games: List<EpicGame>) {
        val array = JSONArray()

        games.forEach { game ->
            val item = JSONObject()

            item.put("id", game.id)
            item.put("name", game.name)
            item.put("image", game.image)
            item.put("url", game.url)
            item.put("startDate", game.startDate)
            item.put("endDate", game.endDate)
            item.put("upcoming", game.upcoming)
            item.put("description", game.description)
            item.put("originalPrice", game.originalPrice)
            item.put("finalPrice", game.finalPrice)

            array.put(item)
        }

        prefs.edit()
            .putString("epic_games", array.toString())
            .apply()
    }
        fun guardarSteamGames(games: List<SteamGame>) {
        val array = JSONArray()

        games.forEach { game ->
            val item = JSONObject()

            item.put("id", game.id)
            item.put("packageId", game.packageId)
            item.put("name", game.name)
            item.put("image", game.image)
            item.put("url", game.url)

            array.put(item)
        }

        prefs.edit()
            .putString("steam_games", array.toString())
            .apply()
    }

    fun obtenerEpicGames(): List<EpicGame> {
        val json = prefs.getString("epic_games", null)
            ?: return emptyList()

        val array = JSONArray(json)
        val games = mutableListOf<EpicGame>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            games.add(
                EpicGame(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    image = item.optString("image"),
                    url = item.optString("url"),
                    startDate = item.optString("startDate"),
                    endDate = item.optString("endDate"),
                    upcoming = item.optBoolean("upcoming"),
                    description = item.optString("description"),
                    originalPrice = item.optString("originalPrice"),
                    finalPrice = item.optString("finalPrice")
                )
            )
        }

        return games
    }
        fun obtenerSteamGames(): List<SteamGame> {
        val json = prefs.getString("steam_games", null)
            ?: return emptyList()

        val array = JSONArray(json)
        val games = mutableListOf<SteamGame>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            games.add(
                SteamGame(
                    id = item.optString("id"),
                    packageId = item.optString("packageId"),
                    name = item.optString("name"),
                    image = item.optString("image"),
                    url = item.optString("url")
                )
            )
        }

        return games
    }

    fun obtenerEpicTotal(): Int =
        prefs.getInt("epic_total", 0)

    fun obtenerSteamTotal(): Int =
        prefs.getInt("steam_total", 0)

    fun obtenerEpicEstado(): String =
        prefs.getString(
            "epic_estado",
            "Esperando consulta"
        )!!

    fun obtenerSteamEstado(): String =
        prefs.getString(
            "steam_estado",
            "Esperando consulta"
        )!!

    /** Veces seguidas que una tienda ("epic" o "steam") respondió con un formato ilegible. */
    fun fallosDeFormato(tienda: String): Int =
        prefs.getInt("fallos_formato_$tienda", 0)

    fun registrarFalloDeFormato(tienda: String): Int {
        val total = fallosDeFormato(tienda) + 1

        prefs.edit().putInt("fallos_formato_$tienda", total).apply()

        return total
    }

    fun limpiarFallosDeFormato(tienda: String) {
        prefs.edit().remove("fallos_formato_$tienda").apply()
    }

    fun marcarConsulta() {
        prefs.edit()
            .putLong("ultima_consulta", System.currentTimeMillis())
            .apply()
    }

    fun obtenerUltimaConsulta(): Long =
        prefs.getLong("ultima_consulta", 0L)

    /** Juegos de GOG y keys, para mostrarlos junto a los de Steam. */
    fun guardarExtras(tienda: String, games: List<SteamGame>) {
        val array = org.json.JSONArray()
        games.forEach {
            array.put(org.json.JSONArray(listOf(it.id, it.name, it.image, it.url)))
        }
        prefs.edit().putString("extras_$tienda", array.toString()).apply()
    }

    fun obtenerExtras(tienda: String): List<SteamGame> {
        val array = org.json.JSONArray(prefs.getString("extras_$tienda", null) ?: "[]")
        return (0 until array.length()).map { i ->
            val g = array.getJSONArray(i)
            SteamGame(g.getString(0), g.getString(0), g.getString(1), g.getString(2), g.getString(3), tienda)
        }
    }

    /** Momento en que se vio por primera vez cada oferta (0 = ya estaba al empezar). */
    fun ofertaNueva(id: String): Boolean =
        System.currentTimeMillis() - prefs.getLong("visto_$id", 0L) < 48 * 3600_000L

    fun guardarOfertas(deals: List<SteamDeal>) {
        val primera = !prefs.getBoolean("fechas_listas", false)
        val editor = prefs.edit().putBoolean("fechas_listas", true)
        deals.filter { !prefs.contains("visto_${it.id}") }.forEach {
            editor.putLong("visto_${it.id}", if (primera) 0L else System.currentTimeMillis())
        }
        editor.apply()

        val array = JSONArray()

        deals.forEach { deal ->
            val item = JSONObject()

            item.put("id", deal.id)
            item.put("name", deal.name)
            item.put("image", deal.image)
            item.put("url", deal.url)
            item.put("discount", deal.discount)
            item.put("originalPrice", deal.originalPrice)
            item.put("finalPrice", deal.finalPrice)
            item.put("tienda", deal.tienda)

            array.put(item)
        }

        prefs.edit()
            .putString("steam_deals", array.toString())
            .putLong("ofertas_consulta", System.currentTimeMillis())
            .apply()
    }

    fun obtenerOfertas(): List<SteamDeal> {
        val json = prefs.getString("steam_deals", null)
            ?: return emptyList()

        val array = JSONArray(json)
        val deals = mutableListOf<SteamDeal>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            deals.add(
                SteamDeal(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    image = item.optString("image"),
                    url = item.optString("url"),
                    discount = item.optInt("discount"),
                    originalPrice = item.optString("originalPrice"),
                    finalPrice = item.optString("finalPrice"),
                    tienda = item.optString("tienda", "STEAM")
                )
            )
        }

        return deals
    }

    fun obtenerUltimaConsultaOfertas(): Long =
        prefs.getLong("ofertas_consulta", 0L)

    /** Cambia cada vez que se guardan datos, para saber si hay que redibujar. */
    fun firma(): String =
        (prefs.getString("epic_games", "") ?: "") +
        (prefs.getString("steam_games", "") ?: "") +
        (prefs.getString("steam_deals", "") ?: "") +
        (prefs.getString("gog_games", "") ?: "") +
        obtenerEpicEstado() +
        obtenerSteamEstado() +
        obtenerGogEstado()
}