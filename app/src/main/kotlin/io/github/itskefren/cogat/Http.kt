package io.github.itskefren.cogat

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** No se pudo conectar: sin red, tiempo agotado o error del servidor. */
class ConexionException(mensaje: String, causa: Throwable? = null) :
    IOException(mensaje, causa)

/**
 * La tienda respondió, pero con un formato que la app no entiende.
 * Suele significar que Epic o Steam cambiaron su página o su API.
 */
class FormatoInesperadoException(mensaje: String) : Exception(mensaje)

/** Acceso a la red, compartido por todas las tiendas. */
object Http {

    private const val AGENTE = "GameAlerts Android"
    private const val TIEMPO_MAXIMO_MS = 15_000

    /**
     * Descarga una dirección como texto. Si falla por la red, reintenta
     * [reintentos] veces con una pausa creciente antes de rendirse.
     */
    fun leerTexto(direccion: String, reintentos: Int = 2): String {
        var ultimoError: IOException? = null

        for (intento in 0..reintentos) {
            try {
                return pedir(direccion)
            } catch (e: IOException) {
                ultimoError = e

                if (intento < reintentos) {
                    Thread.sleep(1500L * (intento + 1))
                }
            }
        }

        throw ConexionException("No se pudo leer $direccion", ultimoError)
    }

    private fun pedir(direccion: String): String {
        val conexion = URL(direccion).openConnection() as HttpURLConnection

        try {
            conexion.requestMethod = "GET"
            conexion.connectTimeout = TIEMPO_MAXIMO_MS
            conexion.readTimeout = TIEMPO_MAXIMO_MS
            conexion.setRequestProperty("User-Agent", AGENTE)
            conexion.setRequestProperty("Accept-Language", "es-CO,es;q=0.9")

            val codigo = conexion.responseCode

            if (codigo !in 200..299) {
                throw IOException("Respuesta HTTP $codigo")
            }

            return conexion.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conexion.disconnect()
        }
    }
}
