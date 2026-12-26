package io.github.itskefren.cogat

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView

/** La interfaz se diseñó oscura; en modo claro se convierten sus colores. */
object Tema {
    fun aplicar(activity: Activity) {
        if (Ajustes(activity).modoOscuro) return
        recorrer(activity.findViewById(android.R.id.content), false)
    }

    private fun recorrer(v: View, sobreColor: Boolean) {
        var encima = sobreColor
        // Las tarjetas usan RippleDrawable: el color está en su primera capa.
        val original = v.background
        val fondo = if (original is android.graphics.drawable.LayerDrawable && original.numberOfLayers > 0)
            original.getDrawable(0) else original
        if (v.tag != "flotante") {
            if (fondo is ColorDrawable) {
                if (esOscuro(fondo.color)) v.setBackgroundColor(claro(fondo.color))
            } else if (fondo is GradientDrawable) {
                val c = fondo.color?.defaultColor
                // Degradados y botones morados conservan su texto claro.
                if (c == null || esAcento(c)) encima = true
                else if (esOscuro(c)) (fondo.mutate() as GradientDrawable).setColor(claro(c))
            }
        }
        if (v is TextView && !encima && v.tag != "flotante") {
            val c = v.currentTextColor
            if (Color.luminance(c) > 0.3f) {
                val hsv = FloatArray(3)
                Color.colorToHSV(c, hsv)
                hsv[1] = minOf(1f, hsv[1] * 1.4f)
                hsv[2] = if (hsv[1] < 0.1f) 0.12f else hsv[2] * 0.5f
                v.setTextColor(Color.HSVToColor(hsv))
            }
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) recorrer(v.getChildAt(i), encima)
    }

    private fun hsv(c: Int) = FloatArray(3).also { Color.colorToHSV(c, it) }
    private fun esOscuro(c: Int) = Color.alpha(c) > 0 && hsv(c)[2] < 0.45f
    private fun esAcento(c: Int) = hsv(c).let { it[1] > 0.35f && it[2] > 0.6f }

    private fun claro(c: Int): Int = when (c) {
        Color.parseColor(Ui.FONDO) -> Color.parseColor("#F4F2FA")
        Color.parseColor(Ui.SUPERFICIE) -> Color.WHITE
        else -> hsv(c).let { Color.HSVToColor(floatArrayOf(it[0], 0.1f, 0.94f)) }
    }

    /** Botón flotante para volver arriba; aparece al bajar. */
    fun botonArriba(activity: Activity) {
        val contenido = activity.findViewById<ViewGroup>(android.R.id.content)
        val scroll = contenido.getChildAt(0) as? ScrollView ?: return
        val boton = TextView(activity).apply {
            tag = "flotante"
            text = "↑"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = Ui.fondoRedondeado(Ui.MORADO, Ui.dp(activity, 28).toFloat())
            elevation = Ui.dp(activity, 6).toFloat()
            contentDescription = "Volver arriba"
            visibility = View.GONE
            setOnClickListener { scroll.smoothScrollTo(0, 0) }
        }
        val lado = Ui.dp(activity, 52)
        val margen = Ui.dp(activity, 18)
        activity.addContentView(boton, FrameLayout.LayoutParams(lado, lado, Gravity.BOTTOM or Gravity.END)
            .apply { setMargins(margen, margen, margen, margen) })
        scroll.viewTreeObserver.addOnScrollChangedListener {
            boton.visibility = if (scroll.scrollY > Ui.dp(activity, 400)) View.VISIBLE else View.GONE
        }
    }
}
