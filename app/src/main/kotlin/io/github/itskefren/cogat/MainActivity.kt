package io.github.itskefren.cogat

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newFixedThreadPool(3)

    // Consulta automática mientras la app está abierta (minutos).
    private val intervaloConsulta = 4L

    // Caché en memoria de portadas, para no descargarlas otra vez.
    private val cacheImagenes = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 8).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private lateinit var state: MonitorState
    private lateinit var ajustes: Ajustes
    private lateinit var reclamados: Reclamados
    private lateinit var historial: Historial

    private lateinit var estadoMonitor: TextView
    private lateinit var ultimaConsulta: TextView
    private lateinit var botonActualizar: TextView
    private lateinit var totalGratis: TextView
    private lateinit var totalProximas: TextView
    private lateinit var totalOfertas: TextView
    private lateinit var estadoEpic: TextView
    private lateinit var estadoSteam: TextView
    private lateinit var contenedor: LinearLayout
    private lateinit var filaFiltros: LinearLayout

    private lateinit var tabs: List<TextView>
    private lateinit var chips: List<TextView>

    // 0 = Gratis, 1 = Ofertas, 2 = Historial
    private var pestana = 0

    // 0 = Todos, 1 = Epic, 2 = Steam
    private var filtro = 0

    // Para redibujar las tarjetas solo cuando algo cambia.
    private var ultimaFirma: Int? = null

    // Momento en que se pidió una consulta manual (0 = ninguna).
    private var esperandoDesde = 0L

    private data class ItemGratis(
        val plataforma: String,
        val id: String,
        val nombre: String,
        val imagen: String,
        val url: String,
        val proxima: Boolean,
        val detalle: String,
        val precioOriginal: String
    ) {
        val clave: String
            get() = if (plataforma == "EPIC") {
                Reclamados.claveEpic(id)
            } else {
                Reclamados.claveSteam(id)
            }
    }

    private val consultaRunnable = object : Runnable {
        override fun run() {
            Programador.consultarEnPrimerPlano(applicationContext)
            handler.postDelayed(this, intervaloConsulta * 60 * 1000)
        }
    }

    private val actualizarRunnable = object : Runnable {
        override fun run() {
            actualizarDashboard()
            handler.postDelayed(this, 3000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Ui.prepararVentana(this)
        setContentView(R.layout.activity_main)
        Ui.ajustarEspacioDelSistema(this)

        state = MonitorState(applicationContext)
        ajustes = Ajustes(applicationContext)
        reclamados = Reclamados(applicationContext)
        historial = Historial(applicationContext)

        oscuroActual = ajustes.modoOscuro
        conectarVistas()
        agregarBuscador()
        Tema.botonArriba(this)
        Notificador.crearCanales(this)
        solicitarPermisoNotificaciones()

        actualizarDashboard()
    }

    private var oscuroActual = true

    private var busqueda = ""

    private fun coincide(nombre: String) = nombre.contains(busqueda, ignoreCase = true)

    /** Queda fuera de la lista para no perder el foco cuando esta se redibuja. */
    private fun agregarBuscador() {
        val campo = android.widget.EditText(this).apply {
            hint = "Buscar juego…"
            textSize = 15f
            isSingleLine = true
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#8A849C"))
            background = Ui.fondoRedondeado(Ui.SUPERFICIE, dp(14).toFloat())
            setPadding(dp(16), dp(12), dp(16), dp(12))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: android.text.Editable?) {
                    busqueda = s.toString().trim()
                    refrescar()
                }
            })
        }
        val padre = contenedor.parent as android.view.ViewGroup
        // Evita que el teclado se abra solo al entrar.
        padre.isFocusableInTouchMode = true
        padre.addView(campo, padre.indexOfChild(contenedor), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12); topMargin = dp(14) })
    }

    private fun conectarVistas() {
        estadoMonitor = findViewById(R.id.txt_estado_monitor)
        ultimaConsulta = findViewById(R.id.txt_ultima_consulta)
        botonActualizar = findViewById(R.id.btn_actualizar)
        totalGratis = findViewById(R.id.txt_total_promociones)
        totalProximas = findViewById(R.id.txt_total_epic)
        totalOfertas = findViewById(R.id.txt_total_steam)
        estadoEpic = findViewById(R.id.txt_estado_epic)
        estadoSteam = findViewById(R.id.txt_estado_steam)
        contenedor = findViewById(R.id.contenedor_historial)
        filaFiltros = findViewById(R.id.fila_filtros)

        tabs = listOf(
            findViewById(R.id.tab_gratis),
            findViewById(R.id.tab_ofertas),
            findViewById(R.id.tab_reclamados),
            findViewById(R.id.tab_historial)
        )

        chips = listOf(
            findViewById(R.id.chip_todos),
            findViewById(R.id.chip_epic),
            findViewById(R.id.chip_steam),
            findViewById(R.id.chip_gog),
            findViewById(R.id.chip_keys)
        )

        tabs.forEachIndexed { indice, vista ->
            vista.setOnClickListener {
                if (pestana != indice) {
                    pestana = indice
                    refrescar()
                }
            }
        }

        chips.forEachIndexed { indice, vista ->
            vista.setOnClickListener {
                if (filtro != indice) {
                    filtro = indice
                    refrescar()
                }
            }
        }

        findViewById<View>(R.id.btn_ajustes).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        botonActualizar.setOnClickListener {
            if (esperandoDesde == 0L) {
                esperandoDesde = System.currentTimeMillis()
                botonActualizar.text = "Consultando…"
                botonActualizar.alpha = 0.6f
                Programador.consultarManual(applicationContext)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (oscuroActual != ajustes.modoOscuro) recreate()

        // El trabajo periódico queda siempre programado.
        Programador.programarSegundoPlano(applicationContext)

        handler.removeCallbacks(consultaRunnable)
        handler.post(consultaRunnable)

        handler.removeCallbacks(actualizarRunnable)
        handler.post(actualizarRunnable)
    }

    override fun onPause() {
        super.onPause()

        handler.removeCallbacks(consultaRunnable)
        handler.removeCallbacks(actualizarRunnable)

        Programador.programarSegundoPlano(applicationContext)
    }

    // ---------------------------------------------------------------
    // Dashboard
    // ---------------------------------------------------------------

    private fun refrescar() {
        ultimaFirma = null
        actualizarDashboard()
    }

    private fun actualizarDashboard() {
        val epic = state.obtenerEpicGames()
        val steam = state.obtenerSteamGames() +
            state.obtenerExtras("GOG") + state.obtenerExtras("KEY").filter { key ->
                val base = tituloBase(key.name)
                epic.none { tituloBase(it.name) == base } &&
                    (state.obtenerSteamGames() + state.obtenerExtras("GOG"))
                        .none { tituloBase(it.name) == base }
            }
        val ofertas = state.obtenerOfertas()

        val minimo = ajustes.descuentoMinimo

        totalGratis.text = (epic.count { !it.upcoming } + steam.count { it.tienda != "KEY" }).toString()
        totalProximas.text = epic.count { it.upcoming }.toString()
        totalOfertas.text = ofertas.count { it.discount >= minimo }.toString()

        val estadoDeEpic = state.obtenerEpicEstado()
        val estadoDeSteam = state.obtenerSteamEstado()

        estadoEpic.text =
            "● Epic Games · $estadoDeEpic · ${epic.size} promociones"
        findViewById<TextView>(R.id.txt_estado_gog).text =
            "● GOG · ${state.obtenerExtras("GOG").size} promociones"

        estadoSteam.text =
            "● Steam · $estadoDeSteam · ${steam.count { it.tienda == "STEAM" }} promociones"
        estadoEpic.setTextColor(colorEstado(estadoDeEpic))
        estadoSteam.setTextColor(colorEstado(estadoDeSteam))

        estadoMonitor.text = when {
            estadoDeEpic == Estados.ERROR_FORMATO ||
                estadoDeSteam == Estados.ERROR_FORMATO ->
                "⚠ No se pudo leer una tienda: puede que haya cambiado su página. " +
                    "Busca una actualización de GameAlerts."

            estadoDeEpic == Estados.CONECTADO || estadoDeSteam == Estados.CONECTADO ->
                "Monitor activo · Últimas promociones detectadas"

            else -> "Esperando conexión y consulta de promociones"
        }

        val ultima = state.obtenerUltimaConsulta()
        ultimaConsulta.text = tiempoRelativo(ultima)

        // Fin de una consulta manual (o tiempo de espera agotado).
        if (
            esperandoDesde != 0L &&
            (ultima >= esperandoDesde ||
                System.currentTimeMillis() - esperandoDesde > 60_000)
        ) {
            esperandoDesde = 0L
            botonActualizar.text = getString(R.string.actualizar_ahora)
            botonActualizar.alpha = 1f
        }

        // Solo se reconstruyen las tarjetas si cambió algo.
        val firma = listOf(
            state.firma(),
            ajustes.firma(),
            reclamados.firma(),
            historial.firma(),
            pestana,
            filtro
        ).hashCode()

        if (firma != ultimaFirma) {
            ultimaFirma = firma
            renderizar(epic, steam, ofertas)
        }
        Tema.aplicar(this)
    }

    private fun colorEstado(estado: String): Int =
        if (Estados.esFallo(estado)) {
            Color.rgb(255, 138, 138)
        } else {
            Color.rgb(185, 165, 255)
        }

    private fun tiempoRelativo(momento: Long): String {
        if (momento == 0L) return getString(R.string.sin_consulta)

        val minutos = (System.currentTimeMillis() - momento) / 60_000

        return when {
            minutos < 1 -> "Última consulta: hace instantes"
            minutos < 60 -> "Última consulta: hace $minutos min"
            else -> "Última consulta: hace ${minutos / 60} h"
        }
    }

    // ---------------------------------------------------------------
    // Pestañas
    // ---------------------------------------------------------------

    private fun renderizar(
        epic: List<EpicGame>,
        steam: List<SteamGame>,
        ofertas: List<SteamDeal>
    ) {
        estilizarControles()

        contenedor.removeAllViews()

        // Al cambiar de sección, filtro o búsqueda se vuelve a las primeras 25.
        val vista = "$pestana/$filtro/$busqueda"
        if (vista != vistaActual) {
            vistaActual = vista
            limites.clear()
        }

        when (pestana) {
            0 -> mostrarGratis(epic, steam)
            1 -> mostrarOfertas(ofertas)
            2 -> mostrarReclamados(epic, steam)
            else -> mostrarHistorial()
        }
    }

    private var vistaActual = ""
    private val limites = mutableMapOf<String, Int>()

    /** Pinta las tarjetas de 25 en 25. */
    private fun <T> porPartes(clave: String, lista: List<T>, pintar: (T) -> Unit) {
        val limite = limites[clave] ?: 25
        lista.take(limite).forEach(pintar)
        if (lista.size <= limite) return

        contenedor.addView(
            texto("Ver ${minOf(25, lista.size - limite)} más  ·  faltan ${lista.size - limite}", "#B9A5FF", 14f, negrita = true)
                .apply {
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                    background = Ui.fondoRedondeado("#1D192B", dp(14).toFloat())
                    isClickable = true
                    setOnClickListener {
                        limites[clave] = limite + 25
                        refrescar()
                    }
                },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
        )
    }

    private fun estilizarControles() {
        tabs.forEachIndexed { i, vista ->
            estilizar(vista, i == pestana, 12, "#8B6CFF", "#1D192B")
        }

        chips.forEachIndexed { i, vista ->
            estilizar(vista, i == filtro, 17, "#5B3FD1", "#1D192B")
        }

        chips[4].visibility = if (pestana == 1) View.GONE else View.VISIBLE
        filaFiltros.visibility = View.VISIBLE
    }

    private fun estilizar(
        vista: TextView,
        activo: Boolean,
        radioDp: Int,
        colorActivo: String,
        colorInactivo: String
    ) {
        vista.background = Ui.fondoRedondeado(
            if (activo) colorActivo else colorInactivo,
            dp(radioDp).toFloat()
        )

        vista.setTextColor(
            if (activo) Color.WHITE else Color.rgb(170, 164, 186)
        )
    }

    // ---------------------------------------------------------------
    // Pestaña: Gratis
    // ---------------------------------------------------------------

    private fun mostrarGratis(epic: List<EpicGame>, steam: List<SteamGame>) {
        val actualesEpic = epic.filter { !it.upcoming }.map { game ->
            ItemGratis(
                plataforma = "EPIC",
                id = game.id,
                nombre = game.name,
                imagen = game.image,
                url = game.url,
                proxima = false,
                detalle = if (game.endDate.isNotBlank()) {
                    "Termina: ${formatearFecha(game.endDate)}"
                } else "",
                precioOriginal = game.originalPrice
            )
        }

        val delSteam = steam.map { game ->
            ItemGratis(
                plataforma = game.tienda,
                id = game.id,
                nombre = game.name,
                imagen = game.image,
                url = game.url,
                proxima = false,
                detalle = "",
                precioOriginal = ""
            )
        }

        val proximas = epic.filter { it.upcoming }.map { game ->
            ItemGratis(
                plataforma = "EPIC",
                id = game.id,
                nombre = game.name,
                imagen = game.image,
                url = game.url,
                proxima = true,
                detalle = if (game.startDate.isNotBlank()) {
                    "Disponible desde: ${formatearFecha(game.startDate)}"
                } else "",
                precioOriginal = game.originalPrice
            )
        }

        var lista = actualesEpic + delSteam + proximas

        lista = when (filtro) {
            1 -> lista.filter { it.plataforma == "EPIC" }
            2 -> lista.filter { it.plataforma == "STEAM" }
            3 -> lista.filter { it.plataforma == "GOG" }
            4 -> lista.filter { it.plataforma == "KEY" }
            else -> lista.filter { it.plataforma != "KEY" }
        }

        lista = lista.filter { coincide(it.nombre) }

        // Los reclamados van al final (o se ocultan).
        val (hechos, pendientes) = lista.partition {
            !it.proxima && reclamados.esReclamado(it.clave)
        }

        val ordenada = if (ajustes.ocultarReclamados) {
            pendientes
        } else {
            pendientes + hechos
        }

        if (ordenada.isEmpty()) {
            mostrarVacio(
                if (lista.isEmpty()) {
                    "No hay promociones disponibles aquí todavía.\nToca «Actualizar ahora» para consultar."
                } else {
                    "Ya reclamaste todo lo que hay.\nPuedes mostrar los reclamados en Ajustes."
                }
            )
            return
        }

        ordenada.groupBy { it.plataforma }
            .toSortedMap(compareBy { listOf("EPIC", "STEAM", "GOG", "KEY").indexOf(it) })
            .forEach { (tienda, juegos) ->
                encabezado(tienda, juegos.size)
                porPartes(tienda, juegos) { agregarTarjetaGratis(it) }
            }
    }

    private fun encabezado(tienda: String, total: Int) {
        contenedor.addView(
            texto("${nombreTienda(tienda).uppercase()}  ·  $total", "#B9A5FF", 14f, negrita = true)
                .apply { setPadding(dp(4), dp(10), 0, dp(10)) }
        )
    }

    private fun agregarTarjetaGratis(item: ItemGratis) {
        val reclamado = !item.proxima && reclamados.esReclamado(item.clave)

        val (tarjeta, cuerpo) = crearTarjeta(item.imagen, 170, item.url)

        if (reclamado) tarjeta.alpha = 0.6f

        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        fila.addView(
            pildora(
                nombreTienda(item.plataforma).uppercase(),
                "#B9A5FF",
                "#352C55"
            )
        )

        fila.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        val etiqueta = when {
            reclamado -> "✓ RECLAMADO"
            item.proxima -> "PRÓXIMAMENTE"
            item.plataforma == "EPIC" -> "GRATIS AHORA"
            else -> "PROMOCIÓN GRATUITA"
        }

        fila.addView(
            texto(
                etiqueta,
                if (item.proxima) "#FFD28A" else "#82E6AA",
                11f,
                negrita = true
            )
        )

        cuerpo.addView(fila)

        cuerpo.addView(
            texto(item.nombre, "#FFFFFF", 18f, negrita = true, arriba = 12)
        )

        if (item.precioOriginal.isNotBlank() && item.precioOriginal != "0") {
            cuerpo.addView(
                texto("Antes: ${item.precioOriginal}", "#716A83", 12f, arriba = 6)
                    .apply { paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG }
            )
        }

        if (item.detalle.isNotBlank()) {
            cuerpo.addView(
                texto(item.detalle, "#AAA4BA", 13f, arriba = 6)
            )
        }

        val pie = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, 0)
        }

        pie.addView(
            texto("VER EN LA TIENDA  →", "#BEA0FF", 12f, negrita = true)
        )

        pie.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        // Las promos próximas todavía no se pueden reclamar.
        if (!item.proxima) {
            val boton = pildora(
                if (reclamado) "✓ Reclamado" else "Marcar como reclamado",
                if (reclamado) "#82E6AA" else "#B9A5FF",
                if (reclamado) "#1F3B2D" else "#352C55"
            ).apply {
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    reclamados.alternar(
                        item.clave,
                        EntradaReclamado(
                            clave = item.clave,
                            plataforma = item.plataforma,
                            name = item.nombre,
                            image = item.imagen,
                            url = item.url,
                            fecha = System.currentTimeMillis()
                        )
                    )
                    refrescar()
                }
            }

            pie.addView(boton)
        }

        cuerpo.addView(pie)

        agregarAlContenedor(tarjeta)
    }

    // ---------------------------------------------------------------
    // Pestaña: Ofertas (Steam)
    // ---------------------------------------------------------------

    private fun mostrarOfertas(ofertas: List<SteamDeal>) {
        val minimo = ajustes.descuentoMinimo
        val tiendaElegida = listOf(null, "EPIC", "STEAM", "GOG").getOrNull(filtro)
        val visibles = ofertas
            .filter { coincide(it.name) && it.discount >= minimo && (tiendaElegida == null || it.tienda == tiendaElegida) }
            .sortedWith(compareBy<SteamDeal> { listOf("EPIC", "STEAM", "GOG").indexOf(it.tienda) }
                .thenByDescending { state.ofertaNueva(it.id) }
                .thenByDescending { it.discount })

        contenedor.addView(
            texto(
                "Juegos de Steam, GOG y Epic con $minimo% o más de descuento. " +
                    "Son ofertas de pago, aparte de los juegos gratis. " +
                    "Puedes cambiar el mínimo en Ajustes.",
                "#AAA4BA",
                13f
            ).apply { setPadding(0, 0, 0, dp(14)) }
        )

        if (visibles.isEmpty()) {
            mostrarVacio(
                when {
                    busqueda.isNotEmpty() -> "Sin resultados para «$busqueda»."

                    state.fallosDeFormato("ofertas") > 0 ->
                        "No se pudieron leer las ofertas de Steam.\nPuede que Steam haya cambiado su página: busca una actualización de GameAlerts."

                    state.obtenerUltimaConsultaOfertas() == 0L ->
                        "Todavía no se han consultado las ofertas.\nToca «Actualizar ahora»."

                    else ->
                        "No hay ofertas con $minimo% o más ahora mismo.\nPrueba con un descuento mínimo menor en Ajustes."
                }
            )
            return
        }

        visibles.groupBy { it.tienda }.forEach { (tienda, grupo) ->
        encabezado(tienda, grupo.size)
        porPartes(tienda, grupo) { oferta ->
            val (tarjeta, cuerpo) = crearTarjeta(oferta.image, 140, oferta.url)

            val fila = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            fila.addView(
                pildora("-${oferta.discount}%", "#82E6AA", "#1F3B2D")
                    .apply { textSize = 15f }
            )

            fila.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            if (state.ofertaNueva(oferta.id)) {
                fila.addView(texto("NUEVA  ·  ", "#82E6AA", 11f, negrita = true))
            }

            fila.addView(texto(nombreTienda(oferta.tienda).uppercase(), "#B9A5FF", 11f, negrita = true))

            cuerpo.addView(fila)

            cuerpo.addView(
                texto(oferta.name, "#FFFFFF", 17f, negrita = true, arriba = 12)
            )

            val precios = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, 0)
            }

            precios.addView(
                texto(oferta.originalPrice, "#716A83", 13f)
                    .apply { paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG }
            )

            precios.addView(
                texto(oferta.finalPrice, "#FFFFFF", 16f, negrita = true)
                    .apply { setPadding(dp(10), 0, 0, 0) }
            )

            cuerpo.addView(precios)

            agregarAlContenedor(tarjeta)
        }
        }
    }

    // ---------------------------------------------------------------
    // Pestaña: Historial
    // ---------------------------------------------------------------

    private fun mostrarHistorial() {
        val todas = historial.obtener()

        val porTienda = when (filtro) {
            1 -> todas.filter { it.plataforma == "EPIC" }
            2 -> todas.filter { it.plataforma == "STEAM" }
            3 -> todas.filter { it.plataforma == "GOG" }
            4 -> todas.filter { it.plataforma == "KEY" }
            else -> todas
        }
        val lista = porTienda.filter { coincide(it.name) }

        if (lista.isEmpty()) {
            mostrarVacio(
                "Aún no hay promociones registradas.\nAquí aparecerá cada juego gratis que detecte la app."
            )
            return
        }

        contenedor.addView(
            texto(
                "${lista.size} promociones gratuitas detectadas",
                "#AAA4BA",
                13f
            ).apply { setPadding(0, 0, 0, dp(12)) }
        )

        porPartes("lista", lista) { entrada ->
            val clave = if (entrada.plataforma == "EPIC") {
                Reclamados.claveEpic(entrada.id)
            } else {
                Reclamados.claveSteam(entrada.id)
            }

            val fila = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.argb(50, 255, 255, 255)),
                    Ui.fondoRedondeado("#1D192B", dp(14).toFloat()),
                    Ui.fondoRedondeado("#FFFFFF", dp(14).toFloat())
                )
                isClickable = true
                isFocusable = true
                setOnClickListener { abrirUrl(entrada.url) }
            }

            val miniatura = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(96), dp(54))
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = Ui.fondoRedondeado("#2A2440", dp(8).toFloat())
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setRoundRect(
                            0, 0, view.width, view.height, dp(8).toFloat()
                        )
                    }
                }
                clipToOutline = true
            }

            fila.addView(miniatura)
            cargarPortada(miniatura, entrada.image)

            val datos = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }

            datos.addView(texto(entrada.name, "#FFFFFF", 15f, negrita = true))

            datos.addView(
                texto(
                    nombreTienda(entrada.plataforma) +
                        " · detectado el ${formatearMillis(entrada.detectado)}",
                    "#AAA4BA",
                    12f,
                    arriba = 4
                )
            )

            if (reclamados.esReclamado(clave)) {
                datos.addView(
                    texto("✓ Reclamado", "#82E6AA", 12f, negrita = true, arriba = 4)
                )
            }

            fila.addView(
                datos,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )

            val parametros = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            parametros.bottomMargin = dp(10)

            contenedor.addView(fila, parametros)
        }
    }

    // ---------------------------------------------------------------
    // Piezas reutilizables
    // ---------------------------------------------------------------

    // ---------------------------------------------------------------
    // Pestaña: Reclamados
    // ---------------------------------------------------------------

    private fun mostrarReclamados(epic: List<EpicGame>, steam: List<SteamGame>) {
        val guardados = reclamados.obtenerDetalles()

        // Para los reclamados de versiones anteriores (que no guardaron datos)
        // se busca el juego en el historial y en las promociones actuales.
        val conocidos = mutableMapOf<String, EntradaReclamado>()

        historial.obtener().forEach { e ->
            val clave = if (e.plataforma == "EPIC") {
                Reclamados.claveEpic(e.id)
            } else {
                Reclamados.claveSteam(e.id)
            }

            conocidos.putIfAbsent(
                clave,
                EntradaReclamado(clave, e.plataforma, e.name, e.image, e.url, 0L)
            )
        }

        epic.forEach { g ->
            val clave = Reclamados.claveEpic(g.id)
            conocidos.putIfAbsent(
                clave,
                EntradaReclamado(clave, "EPIC", g.name, g.image, g.url, 0L)
            )
        }

        steam.forEach { g ->
            val clave = Reclamados.claveSteam(g.id)
            conocidos.putIfAbsent(
                clave,
                EntradaReclamado(clave, g.tienda, g.name, g.image, g.url, 0L)
            )
        }

        val lista = reclamados.claves().map { clave ->
            val encontrado = guardados[clave] ?: conocidos[clave]

            // Se guarda para que no se pierda cuando el historial se recorte.
            if (guardados[clave] == null && encontrado != null) {
                reclamados.guardarDetalle(encontrado)
            }

            encontrado ?: EntradaReclamado(
                clave = clave,
                plataforma = when {
                    clave.startsWith("epic_") -> "EPIC"
                    "gog-" in clave -> "GOG"
                    "key-" in clave -> "KEY"
                    else -> "STEAM"
                },
                name = "Juego reclamado",
                image = "",
                url = "",
                fecha = 0L
            )
        }
            .filter {
                when (filtro) {
                    1 -> it.plataforma == "EPIC"
                    2 -> it.plataforma == "STEAM"
                    3 -> it.plataforma == "GOG"
                    4 -> it.plataforma == "KEY"
                    else -> true
                }
            }
            .filter { coincide(it.name) }
            .sortedByDescending { it.fecha }

        if (lista.isEmpty()) {
            mostrarVacio(
                "Todavía no has reclamado nada.\nEn la pestaña Gratis toca «Marcar como reclamado» y el juego quedará guardado aquí, aunque la promoción termine."
            )
            return
        }

        contenedor.addView(
            texto(
                "${lista.size} juegos reclamados",
                "#AAA4BA",
                13f
            ).apply { setPadding(0, 0, 0, dp(12)) }
        )

        porPartes("lista", lista) { entrada ->
            val tienda = nombreTienda(entrada.plataforma)

            val cuando = if (entrada.fecha > 0L) {
                "reclamado el ${formatearMillis(entrada.fecha)}"
            } else {
                "reclamado"
            }

            agregarFila(
                imagen = entrada.image,
                nombre = entrada.name,
                subtitulo = "$tienda · $cuando",
                url = entrada.url,
                textoAccion = "Quitar"
            ) {
                // Como ya está reclamado, alternar lo quita de la lista.
                reclamados.alternar(entrada.clave, entrada)
                refrescar()
            }
        }
    }

    /** Fila compacta (miniatura, nombre y una línea de detalle) con un botón a la derecha. */
    private fun agregarFila(
        imagen: String,
        nombre: String,
        subtitulo: String,
        url: String,
        textoAccion: String,
        accion: () -> Unit
    ) {
        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(50, 255, 255, 255)),
                Ui.fondoRedondeado("#1D192B", dp(14).toFloat()),
                Ui.fondoRedondeado("#FFFFFF", dp(14).toFloat())
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { if (url.isNotBlank()) abrirUrl(url) }
        }

        val miniatura = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(96), dp(54))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = Ui.fondoRedondeado("#2A2440", dp(8).toFloat())
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(
                        0, 0, view.width, view.height, dp(8).toFloat()
                    )
                }
            }
            clipToOutline = true
        }

        fila.addView(miniatura)
        cargarPortada(miniatura, imagen)

        val datos = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
        }

        datos.addView(texto(nombre, "#FFFFFF", 15f, negrita = true))
        datos.addView(texto(subtitulo, "#82E6AA", 12f, arriba = 4))

        fila.addView(
            datos,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        fila.addView(
            pildora(textoAccion, "#B9A5FF", "#352C55").apply {
                isClickable = true
                isFocusable = true
                setOnClickListener { accion() }
            }
        )

        val parametros = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        parametros.bottomMargin = dp(10)

        contenedor.addView(fila, parametros)
    }

    private fun mostrarVacio(mensaje: String) {
        contenedor.addView(
            TextView(this).apply {
                text = mensaje
                setTextColor(Color.rgb(170, 164, 186))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(32), dp(16), dp(32))
                background = Ui.fondoRedondeado("#1D192B", dp(18).toFloat())
            }
        )
    }

    private fun agregarAlContenedor(tarjeta: View) {
        val parametros = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        parametros.bottomMargin = dp(14)

        contenedor.addView(tarjeta, parametros)
    }

    /** Tarjeta con portada arriba. Devuelve (tarjeta, cuerpo donde añadir texto). */
    private fun crearTarjeta(
        imagen: String,
        altoImagenDp: Int,
        url: String
    ): Pair<LinearLayout, LinearLayout> {
        val radio = dp(18).toFloat()

        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            // Ondas al tocar, con las esquinas redondeadas de la tarjeta.
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(50, 255, 255, 255)),
                Ui.fondoRedondeado("#1D192B", radio),
                Ui.fondoRedondeado("#FFFFFF", radio)
            )

            // Recorta la portada con las mismas esquinas.
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radio)
                }
            }
            clipToOutline = true

            isClickable = true
            isFocusable = true
            setOnClickListener { abrirUrl(url) }
        }

        val portada = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(altoImagenDp)
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(42, 36, 64))
        }

        tarjeta.addView(portada)
        cargarPortada(portada, imagen)

        val cuerpo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
        }

        tarjeta.addView(cuerpo)

        return Pair(tarjeta, cuerpo)
    }

    private fun texto(
        contenido: String,
        color: String,
        tamano: Float,
        negrita: Boolean = false,
        arriba: Int = 0
    ): TextView = TextView(this).apply {
        text = contenido
        setTextColor(Color.parseColor(color))
        textSize = tamano
        if (negrita) setTypeface(null, Typeface.BOLD)
        if (arriba > 0) setPadding(0, dp(arriba), 0, 0)
    }

    private fun pildora(
        contenido: String,
        colorTexto: String,
        colorFondo: String
    ): TextView = TextView(this).apply {
        text = contenido
        setTextColor(Color.parseColor(colorTexto))
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setPadding(dp(10), dp(5), dp(10), dp(5))
        background = Ui.fondoRedondeado(colorFondo, dp(10).toFloat())
    }

    private fun abrirUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            android.util.Log.e("GameAlerts", "No se pudo abrir $url", e)
        }
    }

    private fun cargarPortada(vista: ImageView, direccion: String) {
        if (direccion.isBlank()) return

        val enCache = cacheImagenes.get(direccion)
        if (enCache != null) {
            vista.setImageBitmap(enCache)
            return
        }

        executor.execute {
            try {
                val conexion = URL(direccion).openConnection()
                conexion.connectTimeout = 10000
                conexion.readTimeout = 10000

                val bytes = conexion.inputStream.use { it.readBytes() }

                // Se reduce la imagen al decodificarla para ahorrar memoria.
                val medidas = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, medidas)

                var muestra = 1
                while (medidas.outWidth / (muestra * 2) >= 720) muestra *= 2

                val opciones = BitmapFactory.Options().apply {
                    inSampleSize = muestra
                }

                val bitmap = BitmapFactory.decodeByteArray(
                    bytes, 0, bytes.size, opciones
                )

                if (bitmap != null) {
                    cacheImagenes.put(direccion, bitmap)

                    runOnUiThread {
                        if (!isDestroyed) vista.setImageBitmap(bitmap)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "GameAlerts",
                    "Error cargando portada",
                    e
                )
            }
        }
    }

    // ---------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------

    private fun dp(valor: Int): Int = Ui.dp(this, valor)

    private val localeEs: Locale = Locale.forLanguageTag("es-CO")

    private fun formatearFecha(fecha: String): String {
        if (fecha.isBlank()) return "No disponible"

        return try {
            Instant.parse(fecha)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM, h:mm a", localeEs))
        } catch (e: Exception) {
            fecha.substringBefore("T")
        }
    }

    private fun formatearMillis(milis: Long): String =
        Instant.ofEpochMilli(milis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", localeEs))

    private fun solicitarPermisoNotificaciones() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                100
            )
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(consultaRunnable)
        handler.removeCallbacks(actualizarRunnable)
        executor.shutdown()
        super.onDestroy()
    }
}
