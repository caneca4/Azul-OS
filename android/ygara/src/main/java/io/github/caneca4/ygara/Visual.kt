package io.github.caneca4.ygara

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View

/** Tema "prata 2010" do Ygara desenhado em código (nenhuma arte de terceiros). Sem animações. */
object Visual {
    const val AZUL = 0xFF0A77FB.toInt()
    const val AMARELO = 0xFFFECE01.toInt()

    fun dp(ctx: Context, v: Number) = (v.toFloat() * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun grad(vararg c: Int) = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, c)

    /** Barra de ferramentas prateada com filete claro em cima e borda escura embaixo. */
    fun barra(ctx: Context): Drawable {
        val borda = GradientDrawable().apply { setColor(0xFF8C8C8C.toInt()) }
        val fundo = grad(0xFFF7F7F7.toInt(), 0xFFE4E4E4.toInt(), 0xFFCDCDCD.toInt())
        val filete = GradientDrawable().apply { setColor(Color.WHITE) }
        return LayerDrawable(arrayOf(borda, fundo, filete)).apply {
            setLayerInset(1, 0, 0, 0, dp(ctx, 1))
            setLayerHeight(2, dp(ctx, 1))
        }
    }

    /** Faixa das abas: prata mais escura (abas inativas ficam nela). */
    fun faixaAbas(): Drawable = grad(0xFFCFCFCF.toInt(), 0xFFB9B9B9.toInt())

    /** Aba ativa: clara, borda fina e relevo; linha amarela embaixo. */
    fun abaAtiva(ctx: Context): Drawable {
        val r = dp(ctx, 6).toFloat()
        val corpo = grad(0xFFFFFFFF.toInt(), 0xFFF0F0F0.toInt(), 0xFFE4E4E4.toInt()).apply {
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f); setStroke(dp(ctx, 1), 0xFF8E8E8E.toInt())
        }
        val linha = GradientDrawable().apply { setColor(AMARELO) }
        return LayerDrawable(arrayOf(corpo, linha)).apply {
            setLayerInset(1, dp(ctx, 1), 0, dp(ctx, 1), 0)
            setLayerGravity(1, android.view.Gravity.BOTTOM or android.view.Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, dp(ctx, 2))
        }
    }

    /** Aba inativa: mais escura. */
    fun abaInativa(ctx: Context): Drawable {
        val r = dp(ctx, 6).toFloat()
        return grad(0xFFDADADA.toInt(), 0xFFC4C4C4.toInt(), 0xFFB4B4B4.toInt()).apply {
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f); setStroke(dp(ctx, 1), 0xFF9A9A9A.toInt())
        }
    }

    /** Barra de endereço: branca, cantos arredondados, sombra interna; borda azul quando em foco. */
    fun endereco(ctx: Context, foco: Boolean): Drawable {
        val r = dp(ctx, 15).toFloat()
        val borda = GradientDrawable().apply {
            cornerRadius = r; setColor(if (foco) AZUL else 0xFF9A9A9A.toInt())
        }
        val sombra = GradientDrawable().apply { cornerRadius = r; setColor(0xFFD2D2D2.toInt()) }
        val branco = grad(0xFFF4F4F4.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()).apply { cornerRadius = r }
        val b = if (foco) dp(ctx, 2) else dp(ctx, 1)
        return LayerDrawable(arrayOf(borda, sombra, branco)).apply {
            setLayerInset(1, b, b, b, b)
            setLayerInset(2, b, b + dp(ctx, 1), b, b) // 1dp de sombra interna em cima
        }
    }
}

/** Botão redondo de vidro: azul (voltar/avançar) ou prata (recarregar, início, nova aba). */
class BotaoRedondo(ctx: Context, private val glifo: Glifo, private val azul: Boolean) : View(ctx) {
    enum class Glifo { VOLTAR, AVANCAR, RECARREGAR, PARAR, INICIO, MAIS, FECHAR }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    var glifoAtual = glifo
        set(v) { field = v; invalidate() }

    init { isClickable = true; isFocusable = true }

    override fun drawableStateChanged() { super.drawableStateChanged(); invalidate() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val r = minOf(w, h) / 2f - 1f
        val cx = w / 2f; val cy = h / 2f
        val apagado = !isEnabled
        val apertado = isPressed
        val (topo, meio, base, borda) = when {
            azul && !apagado && apertado -> listOf(0xFF3D8CE8, 0xFF0A5FC8, 0xFF04449A, 0xFF03316F)
            azul && !apagado -> listOf(0xFF8CCBFF, 0xFF2D8EF0, 0xFF0A62D0, 0xFF04449A)
            apertado -> listOf(0xFFBDBDBD, 0xFFA8A8A8, 0xFF959595, 0xFF6A6A6A)
            else -> listOf(0xFFFFFFFF, 0xFFE8E8E8, 0xFFC6C6C6, 0xFF8A8A8A)
        }.map { it.toInt() }
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, cy - r, 0f, cy + r, intArrayOf(topo, meio, base), floatArrayOf(0f, .5f, 1f),
            Shader.TileMode.CLAMP)
        p.alpha = if (apagado) 110 else 255
        c.drawCircle(cx, cy, r, p)
        p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = borda; p.alpha = if (apagado) 110 else 255
        c.drawCircle(cx, cy, r, p)
        // brilho de vidro na metade de cima
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, cy - r, 0f, cy, Color.argb(if (azul) 170 else 200, 255, 255, 255),
            Color.argb(10, 255, 255, 255), Shader.TileMode.CLAMP)
        c.drawOval(RectF(cx - r * .78f, cy - r * .92f, cx + r * .78f, cy + r * .05f), p)
        p.shader = null

        traco.color = if (azul) Color.WHITE else 0xFF3A3F45.toInt()
        traco.alpha = if (apagado) 120 else 255
        traco.strokeWidth = r * .2f
        val s = r * .42f
        val path = Path()
        when (glifoAtual) {
            Glifo.VOLTAR -> { path.moveTo(cx + s * .9f, cy); path.lineTo(cx - s, cy)
                path.moveTo(cx - s * .1f, cy - s * .9f); path.lineTo(cx - s, cy); path.lineTo(cx - s * .1f, cy + s * .9f) }
            Glifo.AVANCAR -> { path.moveTo(cx - s * .9f, cy); path.lineTo(cx + s, cy)
                path.moveTo(cx + s * .1f, cy - s * .9f); path.lineTo(cx + s, cy); path.lineTo(cx + s * .1f, cy + s * .9f) }
            Glifo.RECARREGAR -> {
                path.addArc(RectF(cx - s, cy - s, cx + s, cy + s), -60f, 290f)
                val a = Math.toRadians(-60.0)
                val px = cx + s * Math.cos(a).toFloat(); val py = cy + s * Math.sin(a).toFloat()
                path.moveTo(px - s * .55f, py - s * .15f); path.lineTo(px, py); path.lineTo(px + s * .05f, py + s * .55f)
            }
            Glifo.PARAR, Glifo.FECHAR -> { path.moveTo(cx - s * .7f, cy - s * .7f); path.lineTo(cx + s * .7f, cy + s * .7f)
                path.moveTo(cx + s * .7f, cy - s * .7f); path.lineTo(cx - s * .7f, cy + s * .7f) }
            Glifo.INICIO -> { path.moveTo(cx - s, cy - s * .05f); path.lineTo(cx, cy - s); path.lineTo(cx + s, cy - s * .05f)
                path.moveTo(cx - s * .65f, cy - s * .3f); path.lineTo(cx - s * .65f, cy + s * .85f)
                path.lineTo(cx + s * .65f, cy + s * .85f); path.lineTo(cx + s * .65f, cy - s * .3f) }
            Glifo.MAIS -> { path.moveTo(cx - s, cy); path.lineTo(cx + s, cy); path.moveTo(cx, cy - s); path.lineTo(cx, cy + s) }
        }
        c.drawPath(path, traco)
    }
}
