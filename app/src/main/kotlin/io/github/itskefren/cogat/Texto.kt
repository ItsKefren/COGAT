package io.github.itskefren.cogat

/** Utilidades de texto sin dependencias de Android (se pueden probar solas). */
object Texto {

    private val etiquetas = Regex("<[^>]*>")
    private val entidad = Regex("&(#x[0-9a-fA-F]+|#\\d+|[a-zA-Z]+);")

    private val nombradas = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "trade" to "™",
        "reg" to "®",
        "copy" to "©",
        "ndash" to "–",
        "mdash" to "—",
        "hellip" to "…"
    )

    /** Quita etiquetas HTML, convierte entidades (&amp;, &#39;…) y recorta espacios. */
    fun limpiarHtml(texto: String): String {
        val sinEtiquetas = etiquetas.replace(texto, "")

        return entidad.replace(sinEtiquetas) { coincidencia ->
            val codigo = coincidencia.groupValues[1]

            when {
                codigo.startsWith("#x") || codigo.startsWith("#X") ->
                    caracter(codigo.substring(2).toIntOrNull(16))

                codigo.startsWith("#") ->
                    caracter(codigo.substring(1).toIntOrNull())

                else -> nombradas[codigo] ?: coincidencia.value
            } ?: coincidencia.value
        }.trim()
    }

    private fun caracter(punto: Int?): String? =
        if (punto != null && punto in 1..0x10FFFF) {
            String(Character.toChars(punto))
        } else {
            null
        }
}
