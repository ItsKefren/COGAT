package io.github.itskefren.cogat

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class EntradaHistorial(
    val clave: String,
    val plataforma: String,   // "EPIC" o "STEAM"
    val id: String,
    val name: String,
    val image: String,
    val url: String,
    val detectado: Long,      // momento en que la app la vio por primera vez
    val fin: String           // fecha de fin (solo Epic), puede estar vacía
)

/** Registro de todas las promociones gratuitas que la app ha detectado. */
class Historial(context: Context) {

    private val prefs = context.getSharedPreferences(
        "historial",
        Context.MODE_PRIVATE
    )

    private val maximo = 300

    fun registrarEpic(games: List<EpicGame>) {
        registrar(
            games.filter { !it.upcoming }.map {
                EntradaHistorial(
                    clave = "epic_${it.id}_${it.startDate}",
                    plataforma = "EPIC",
                    id = it.id,
                    name = it.name,
                    image = it.image,
                    url = it.url,
                    detectado = System.currentTimeMillis(),
                    fin = it.endDate
                )
            }
        )
    }

    fun registrarSteam(games: List<SteamGame>) {
        registrar(
            games.map {
                EntradaHistorial(
                    clave = "steam_${it.id}",
                    plataforma = it.tienda,
                    id = it.id,
                    name = it.name,
                    image = it.image,
                    url = it.url,
                    detectado = System.currentTimeMillis(),
                    fin = ""
                )
            }
        )
    }

    fun registrarGog(games: List<GogGame>) {
        registrar(
            games.map {
                EntradaHistorial(
                    clave = "gog_${it.id}",
                    plataforma = "GOG",
                    id = it.id,
                    name = it.name,
                    image = it.image,
                    url = it.url,
                    detectado = System.currentTimeMillis(),
                    fin = ""
                )
            }
        )
    }

    private fun registrar(nuevas: List<EntradaHistorial>) {
        if (nuevas.isEmpty()) return

        val actuales = obtener().toMutableList()
        val claves = actuales.map { it.clave }.toHashSet()

        val agregar = nuevas.filter { claves.add(it.clave) }
        if (agregar.isEmpty()) return

        // Las más recientes primero.
        val todas = (agregar + actuales).take(maximo)

        val array = JSONArray()
        todas.forEach { e ->
            array.put(
                JSONObject()
                    .put("clave", e.clave)
                    .put("plataforma", e.plataforma)
                    .put("id", e.id)
                    .put("name", e.name)
                    .put("image", e.image)
                    .put("url", e.url)
                    .put("detectado", e.detectado)
                    .put("fin", e.fin)
            )
        }

        prefs.edit().putString("entradas", array.toString()).apply()
    }

    fun obtener(): List<EntradaHistorial> {
        val json = prefs.getString("entradas", null) ?: return emptyList()

        return try {
            val array = JSONArray(json)
            val lista = mutableListOf<EntradaHistorial>()

            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)

                lista.add(
                    EntradaHistorial(
                        clave = o.optString("clave"),
                        plataforma = o.optString("plataforma"),
                        id = o.optString("id"),
                        name = o.optString("name"),
                        image = o.optString("image"),
                        url = o.optString("url"),
                        detectado = o.optLong("detectado"),
                        fin = o.optString("fin")
                    )
                )
            }

            lista
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun firma(): Int = (prefs.getString("entradas", "") ?: "").hashCode()
}
