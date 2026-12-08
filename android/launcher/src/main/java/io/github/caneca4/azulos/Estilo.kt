package io.github.caneca4.azulos

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.TextView

/** Visual 2010 desenhado em código: prata escovada, vidro e azul #0A77FB. Sem animações. */
object Estilo {
    const val AZUL = 0xFF0A77FB.toInt()
    const val AMARELO = 0xFFFECE01.toInt()

    fun dp(ctx: Context, v: Number): Int = (v.toFloat() * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun grad(vararg cores: Int, raio: Float = 0f) =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cores).apply { cornerRadius = raio }

    /** Barra prateada (barra superior do launcher e das janelas). */
    fun barraPrata(ctx: Context): Drawable {
        val fundo = grad(0xFFF6F6F6.toInt(), 0xFFE2E2E2.toInt(), 0xFFCBCBCB.toInt())
        val borda = GradientDrawable().apply { setColor(0xFF8E8E8E.toInt()) }
        val brilho = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()) }
        return LayerDrawable(arrayOf(borda, fundo, brilho)).apply {
            setLayerInset(1, 0, 0, 0, dp(ctx, 1))                 // linha escura embaixo
            setLayerInset(2, 0, 0, 0, 0); setLayerHeight(2, dp(ctx, 1)) // filete claro em cima
        }
    }

    /** Prateleira de vidro do dock (translúcida, com reflexo e borda clara). */
    fun dockVidro(ctx: Context): Drawable {
        val r = dp(ctx, 14).toFloat()
        val corpo = grad(0x88FFFFFF.toInt(), 0x55DDE8F5.toInt(), 0x66A9BCD6.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xCCFFFFFF.toInt())
        }
        val reflexo = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x66FFFFFF, 0x10FFFFFF)).apply {
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
        val sombra = GradientDrawable().apply { cornerRadius = r; setColor(0x33000000) }
        return LayerDrawable(arrayOf(sombra, corpo, reflexo)).apply {
            setLayerInset(0, 0, dp(ctx, 2), 0, 0)
            setLayerInset(1, 0, 0, 0, dp(ctx, 2))
            setLayerInset(2, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), dp(ctx, 30))
        }
    }

    /** Fundo de ícone ao tocar: realce de vidro azul (sem animação, só troca de estado). */
    fun realceToque(ctx: Context): Drawable {
        val toque = grad(0x663D9BFF, 0x330A77FB, raio = dp(ctx, 10).toFloat()).apply {
            setStroke(dp(ctx, 1), 0x99FFFFFF.toInt())
        }
        return StateListDrawable().apply {
            setExitFadeDuration(0); setEnterFadeDuration(0)
            addState(intArrayOf(android.R.attr.state_pressed), toque)
            addState(intArrayOf(android.R.attr.state_focused), toque)
            addState(intArrayOf(), GradientDrawable().apply { setColor(Color.TRANSPARENT) })
        }
    }

    /** Botão prateado de vidro (diálogos). */
    fun botaoPrata(ctx: Context): Drawable {
        val r = dp(ctx, 6).toFloat()
        val normal = grad(0xFFFFFFFF.toInt(), 0xFFE6E6E6.toInt(), 0xFFC9C9C9.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xFF8A8A8A.toInt())
        }
        val apertado = grad(0xFFBFD9FF.toInt(), 0xFF6FB0FF.toInt(), 0xFF0A77FB.toInt(), raio = r).apply {
            setStroke(dp(ctx, 1), 0xFF04449A.toInt())
        }
        return StateListDrawable().apply {
            setExitFadeDuration(0); setEnterFadeDuration(0)
            addState(intArrayOf(android.R.attr.state_pressed), apertado)
            addState(intArrayOf(), normal)
        }
    }

    /** Rótulo branco com sombra, legível sobre o papel de parede. */
    fun rotulo(tv: TextView) {
        tv.setTextColor(Color.WHITE)
        tv.setShadowLayer(3f, 0f, 1.5f, 0xE0000000.toInt())
    }
}
