package io.github.caneca4.ygara

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View

/** Visual moderno do Ygara desenhado em código: barra branca lisa, abas e endereço em pílula. */
object Visual {
    const val AZUL = 0xFF0A77FB.toInt()
    const val AMARELO = 0xFFFECE01.toInt()
    const val CINZA = 0xFFF1F3F6.toInt()
    const val TEXTO = 0xFF1F2329.toInt()

    fun dp(ctx: Context, v: Number) = (v.toFloat() * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun redondo(cor: Int, raio: Float) = GradientDrawable().apply { setColor(cor); cornerRadius = raio }

    /** Barra de ferramentas: branca e lisa. */
    fun barra(ctx: Context): Drawable = GradientDrawable().apply { setColor(Color.WHITE) }

    /** Faixa das abas: cinza bem claro. */
    fun faixaAbas(): Drawable = GradientDrawable().apply { setColor(CINZA) }

    /** Aba escolhida: pílula branca. */
    fun abaAtiva(ctx: Context): Drawable = redondo(Color.WHITE, dp(ctx, 16).toFloat())

    /** Aba de fundo: sem caixa (só o texto, mais claro). */
    fun abaInativa(ctx: Context): Drawable = redondo(Color.TRANSPARENT, dp(ctx, 16).toFloat())

    /** Barra de endereço: pílula cinza clara; em foco, branca com contorno azul. */
    fun endereco(ctx: Context, foco: Boolean): Drawable = redondo(if (foco) Color.WHITE else CINZA, dp(ctx, 20).toFloat())
        .apply { if (foco) setStroke(dp(ctx, 2), AZUL) }
}

/** Botão redondo plano: desenho azul (voltar/avançar) ou cinza-escuro (recarregar, início, nova aba). */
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
        // botão plano: só o desenho; ao tocar, um círculo cinza claro atrás
        if (isPressed && !apagado) {
            p.style = Paint.Style.FILL; p.shader = null; p.color = 0xFFE3E7EC.toInt()
            c.drawCircle(cx, cy, r, p)
        }
        traco.color = if (azul) Visual.AZUL else 0xFF3C434B.toInt()
        traco.alpha = if (apagado) 90 else 255
        traco.strokeWidth = r * .16f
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
