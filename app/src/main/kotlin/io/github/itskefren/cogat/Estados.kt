package io.github.itskefren.cogat

/** Estados posibles de la conexión con una tienda. */
object Estados {
    const val CONECTADO = "Conectado"
    const val ERROR_CONEXION = "Error de conexión"
    const val ERROR_FORMATO = "Formato no reconocido"
    const val ERROR_INTERNO = "Error interno"

    fun esFallo(estado: String): Boolean =
        estado == ERROR_CONEXION ||
            estado == ERROR_FORMATO ||
            estado == ERROR_INTERNO
}
