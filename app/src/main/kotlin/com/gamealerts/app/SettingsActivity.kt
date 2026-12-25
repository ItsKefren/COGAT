package com.gamealerts.app

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class SettingsActivity : Activity() {

    private lateinit var ajustes: Ajustes

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Ui.prepararVentana(this)

        ajustes = Ajustes(applicationContext)

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor(Ui.FONDO))
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            addView(raiz)
        }

        setContentView(scroll)
        Ui.ajustarEspacioDelSistema(this)

        construirPantalla(raiz)
        Tema.botonArriba(this)
        Tema.aplicar(this)
    }

    private fun construirPantalla(raiz: LinearLayout) {
        // Encabezado
        val cabecera = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        cabecera.addView(
            TextView(this).apply {
                text = "←"
                textSize = 26f
                setTextColor(Color.parseColor(Ui.ACENTO))
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener { finish() }
            },
            LinearLayout.LayoutParams(dp(44), dp(44))
        )

        cabecera.addView(
            texto("Ajustes", "#FFFFFF", 24f, negrita = true).apply {
                setPadding(dp(8), 0, 0, 0)
            }
        )

        raiz.addView(cabecera)

        seccion(raiz, "APARIENCIA") { tarjeta ->
            interruptor(tarjeta, "Modo oscuro", "Apágalo para usar el modo claro.", ajustes.modoOscuro) {
                ajustes.modoOscuro = it
                recreate()
            }
        }

        seccion(raiz, "NOTIFICACIONES") { tarjeta ->
            interruptor(tarjeta, "Silencio nocturno", "De 10 p. m. a 8 a. m. los avisos llegan sin sonido.",
                ajustes.silencioNocturno) { ajustes.silencioNocturno = it }
            separador(tarjeta)
            accion(tarjeta, "Enviar notificación de prueba") {
                Notificador.enviar(this, Notificador.CANAL_GRATIS, 1, "LootRadar", "Las notificaciones funcionan.", null)
            }
            separador(tarjeta)
            accion(tarjeta, "Sonidos y permisos") {
                startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
            }
            separador(tarjeta)
            accion(tarjeta, "Optimización de batería") {
                startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }

        // Avisos de juegos gratis
        seccion(raiz, "AVISOS DE JUEGOS GRATIS") { tarjeta ->
            interruptor(
                tarjeta,
                "Epic Games",
                "Avisar de nuevos juegos gratis en Epic.",
                ajustes.avisarEpic
            ) { ajustes.avisarEpic = it }

            separador(tarjeta)

            interruptor(
                tarjeta,
                "Steam",
                "Avisar de promociones gratuitas en Steam.",
                ajustes.avisarSteam
            ) { ajustes.avisarSteam = it }

            separador(tarjeta)

            interruptor(
                tarjeta,
                "GOG",
                "Avisar de juegos gratis en GOG.",
                ajustes.avisarGog
            ) { ajustes.avisarGog = it }
            separador(tarjeta)
            interruptor(tarjeta, "Keys gratis", "Keys, DLC y regalos para PC (vía GamerPower.com).", ajustes.avisarKeys) { ajustes.avisarKeys = it }

            separador(tarjeta)

            interruptor(
                tarjeta,
                "Promo próxima activada",
                "Avisar cuando un juego de «Próximamente» de Epic ya está gratis.",
                ajustes.avisarActivacion
            ) { ajustes.avisarActivacion = it }
        }

        // Recordatorios
        seccion(raiz, "RECORDATORIOS") { tarjeta ->
            interruptor(
                tarjeta,
                "Aviso antes de que termine",
                "Te recuerda reclamar un juego de Epic antes de que se acabe la promoción.",
                ajustes.recordarFin
            ) { ajustes.recordarFin = it }

            separador(tarjeta)

            val horas = listOf(3, 6, 12, 24)

            opciones(
                tarjeta,
                "Cuánto antes",
                horas.map { "$it horas antes" },
                horas.indexOf(ajustes.horasAntes).coerceAtLeast(0)
            ) { ajustes.horasAntes = horas[it] }
        }

        // Ofertas
        seccion(raiz, "OFERTAS CON DESCUENTO") { tarjeta ->
            interruptor(
                tarjeta,
                "Avisar de ofertas",
                "Notificaciones de juegos de Steam, GOG y Epic con gran descuento (datos de CheapShark).",
                ajustes.avisarOfertas
            ) { ajustes.avisarOfertas = it }

            separador(tarjeta)

            val porcentajes = listOf(50, 70, 80, 90, 95)

            opciones(
                tarjeta,
                "Descuento mínimo",
                porcentajes.map { "$it % o más" },
                porcentajes.indexOf(ajustes.descuentoMinimo).coerceAtLeast(0)
            ) { ajustes.descuentoMinimo = porcentajes[it] }
        }

        // General
        seccion(raiz, "GENERAL") { tarjeta ->
            val frecuencias = listOf(15, 30, 60)

            opciones(
                tarjeta,
                "Consulta en segundo plano",
                frecuencias.map { "Cada $it minutos" },
                frecuencias.indexOf(ajustes.frecuenciaMinutos).coerceAtLeast(0)
            ) { ajustes.frecuenciaMinutos = frecuencias[it] }

            separador(tarjeta)

            interruptor(
                tarjeta,
                "Ocultar reclamados",
                "Esconde de la lista los juegos que marcaste como reclamados.",
                ajustes.ocultarReclamados
            ) { ajustes.ocultarReclamados = it }
        }

        raiz.addView(
            texto(
                "Android puede retrasar las consultas en segundo plano para ahorrar batería. " +
                    "Si no te llegan avisos, desactiva la optimización de batería para LootRadar.",
                "#716A83",
                12f
            ).apply { setPadding(dp(4), dp(20), dp(4), 0) }
        )
    }

    override fun onPause() {
        super.onPause()

        // Aplica la frecuencia nueva si el usuario sale de la app desde aquí.
        Programador.programarSegundoPlano(applicationContext)
    }

    // ---------------------------------------------------------------
    // Piezas de la pantalla
    // ---------------------------------------------------------------

    private fun seccion(
        raiz: LinearLayout,
        titulo: String,
        contenido: (LinearLayout) -> Unit
    ) {
        raiz.addView(
            texto(titulo, Ui.ACENTO, 12f, negrita = true).apply {
                letterSpacing = 0.1f
                setPadding(dp(4), dp(26), 0, dp(10))
            }
        )

        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.fondoRedondeado(Ui.SUPERFICIE, dp(18).toFloat())
        }

        contenido(tarjeta)

        raiz.addView(
            tarjeta,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun accion(tarjeta: LinearLayout, titulo: String, alTocar: () -> Unit) {
        tarjeta.addView(texto("$titulo  ›", "#FFFFFF", 16f, negrita = true).apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            setOnClickListener { alTocar() }
        })
    }

    private fun separador(tarjeta: LinearLayout) {
        tarjeta.addView(
            View(this).apply { setBackgroundColor(Color.parseColor("#2F2846")) },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                marginStart = dp(16)
                marginEnd = dp(16)
            }
        )
    }

    private fun interruptor(
        tarjeta: LinearLayout,
        titulo: String,
        descripcion: String,
        valorInicial: Boolean,
        alCambiar: (Boolean) -> Unit
    ) {
        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val textos = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        textos.addView(texto(titulo, "#FFFFFF", 16f, negrita = true))
        textos.addView(
            texto(descripcion, "#AAA4BA", 13f).apply {
                setPadding(0, dp(3), 0, 0)
            }
        )

        fila.addView(
            textos,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val interruptor = Switch(this).apply {
            isChecked = valorInicial

            val estados = arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            )

            thumbTintList = ColorStateList(
                estados,
                intArrayOf(Color.parseColor(Ui.ACENTO), Color.parseColor("#9A93AD"))
            )

            trackTintList = ColorStateList(
                estados,
                intArrayOf(Color.parseColor("#5B3FD1"), Color.parseColor("#3A3452"))
            )

            setOnCheckedChangeListener { _, marcado -> alCambiar(marcado) }
        }

        fila.addView(
            interruptor,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(12) }
        )

        // Tocar en cualquier parte de la fila también cambia el interruptor.
        fila.isClickable = true
        fila.setOnClickListener { interruptor.toggle() }

        tarjeta.addView(fila)
    }

    private fun opciones(
        tarjeta: LinearLayout,
        titulo: String,
        etiquetas: List<String>,
        indiceInicial: Int,
        alElegir: (Int) -> Unit
    ) {
        var indice = indiceInicial

        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            isFocusable = true
        }

        fila.addView(
            texto(titulo, "#FFFFFF", 16f, negrita = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val valor = texto("${etiquetas[indice]}  ›", Ui.ACENTO, 14f, negrita = true)

        fila.addView(valor)

        fila.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(titulo)
                .setSingleChoiceItems(
                    etiquetas.toTypedArray(),
                    indice
                ) { dialogo, elegido ->
                    indice = elegido
                    valor.text = "${etiquetas[indice]}  ›"
                    alElegir(elegido)
                    dialogo.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        tarjeta.addView(fila)
    }

    private fun texto(
        contenido: String,
        color: String,
        tamano: Float,
        negrita: Boolean = false
    ): TextView = TextView(this).apply {
        text = contenido
        setTextColor(Color.parseColor(color))
        textSize = tamano
        if (negrita) setTypeface(null, Typeface.BOLD)
    }

    private fun dp(valor: Int): Int = Ui.dp(this, valor)
}
