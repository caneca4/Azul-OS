package io.github.caneca4.ygara

import android.app.Activity
import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.URLUtil
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebResponse

/** Um único motor Gecko por processo. */
class YgaraApp : Application() {
    val runtime: GeckoRuntime by lazy {
        GeckoRuntime.create(this, GeckoRuntimeSettings.Builder()
            .aboutConfigEnabled(false)   // como no PC: about:config fechado
            .remoteDebuggingEnabled(false)
            .consoleOutput(false)
            .build())
    }
}

/** Ygara para Android: abas, barra de endereço, voltar/avançar azuis e tema prata 2010. */
class MainActivity : Activity() {
    companion object {
        const val INICIO = "https://caneca4.github.io/gov.cs/"
        const val BUSCA = "https://duckduckgo.com/?q="
    }

    /** Limite de abas: 12, ou 4 em celulares com até ~3 GB de RAM (cada aba do Gecko pesa na memória). */
    private val maxAbas by lazy {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        if (am.isLowRamDevice || mi.totalMem < 3_300_000_000L) 4 else 12
    }

    inner class Aba(val sessao: GeckoSession) {
        var titulo = "Nova aba"
        var url = ""
        var bloqueada: String? = null
        var podeVoltar = false
        var podeAvancar = false
        var progresso = 100
        var carregando = false
    }

    private val abas = mutableListOf<Aba>()
    private var atual: Aba? = null

    private lateinit var bloqueio: Bloqueio
    private lateinit var geckoView: GeckoView
    private lateinit var faixa: LinearLayout
    private lateinit var endereco: EditText
    private lateinit var voltar: BotaoRedondo
    private lateinit var avancar: BotaoRedondo
    private lateinit var recarregar: BotaoRedondo
    private lateinit var progresso: BarraProgresso
    private lateinit var aviso: View
    private lateinit var avisoEndereco: TextView

    private val runtime get() = (application as YgaraApp).runtime
    private fun dp(v: Number) = Visual.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bloqueio = Bloqueio(this)

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(0xFFCDCDCD.toInt())
        }

        // ---- faixa das abas
        faixa = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            setPadding(dp(4), dp(4), dp(4), 0)
        }
        val faixaFundo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Visual.faixaAbas()
            addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(faixa)
            }, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
            addView(BotaoRedondo(context, BotaoRedondo.Glifo.MAIS, false).apply {
                contentDescription = "Nova aba"
                setOnClickListener { novaAba(INICIO) }
            }, LinearLayout.LayoutParams(dp(28), dp(28)).apply { setMargins(dp(4), 0, dp(6), 0) })
        }
        raiz.addView(faixaFundo, LinearLayout.LayoutParams(MATCH_PARENT, dp(40)))

        // ---- barra de ferramentas
        val barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Visual.barra(context)
            setPadding(dp(6), dp(5), dp(6), dp(6))
        }
        voltar = BotaoRedondo(this, BotaoRedondo.Glifo.VOLTAR, true).apply {
            contentDescription = "Voltar"; setOnClickListener { atual?.sessao?.goBack() }
        }
        avancar = BotaoRedondo(this, BotaoRedondo.Glifo.AVANCAR, true).apply {
            contentDescription = "Avançar"; setOnClickListener { atual?.sessao?.goForward() }
        }
        recarregar = BotaoRedondo(this, BotaoRedondo.Glifo.RECARREGAR, false).apply {
            contentDescription = "Recarregar"
            setOnClickListener { atual?.let { if (it.carregando) it.sessao.stop() else it.sessao.reload() } }
        }
        val inicio = BotaoRedondo(this, BotaoRedondo.Glifo.INICIO, false).apply {
            contentDescription = "Página inicial"; setOnClickListener { atual?.let { carregar(it, INICIO) } }
        }
        barra.addView(voltar, LinearLayout.LayoutParams(dp(38), dp(38)))
        barra.addView(avancar, LinearLayout.LayoutParams(dp(32), dp(32)).apply { setMargins(dp(2), 0, dp(4), 0) })
        barra.addView(recarregar, LinearLayout.LayoutParams(dp(30), dp(30)).apply { setMargins(0, 0, dp(4), 0) })
        barra.addView(inicio, LinearLayout.LayoutParams(dp(30), dp(30)).apply { setMargins(0, 0, dp(6), 0) })

        endereco = EditText(this).apply {
            isSingleLine = true
            textSize = 15f
            setTextColor(0xFF1E1E1E.toInt())
            setHintTextColor(0xFF8A8A8A.toInt())
            hint = "Digite um endereço ou pesquise"
            inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setSelectAllOnFocus(true)
            background = Visual.endereco(context, false)
            setPadding(dp(14), 0, dp(14), 0)
            setOnFocusChangeListener { v, foco ->
                v.background = Visual.endereco(context, foco)
                setPadding(dp(14), 0, dp(14), 0)
                if (!foco) mostrarEndereco()
            }
            setOnEditorActionListener { _, acao, ev ->
                if (acao == EditorInfo.IME_ACTION_GO || ev?.keyCode == KeyEvent.KEYCODE_ENTER) {
                    navegarPara(text.toString()); true
                } else false
            }
        }
        barra.addView(endereco, LinearLayout.LayoutParams(0, dp(34), 1f))
        raiz.addView(barra, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        progresso = BarraProgresso(this)
        raiz.addView(progresso, LinearLayout.LayoutParams(MATCH_PARENT, dp(3)))

        geckoView = GeckoView(this)
        aviso = avisoBloqueio()
        raiz.addView(android.widget.FrameLayout(this).apply {
            addView(geckoView, android.widget.FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(aviso, android.widget.FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        setContentView(raiz)

        // a página fica com o foco ao abrir (sem teclado em cima da página inicial)
        geckoView.isFocusableInTouchMode = true
        geckoView.requestFocus()

        val pedido = enderecoDoIntent(intent)
        novaAba(pedido ?: INICIO)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        enderecoDoIntent(intent)?.let { novaAba(it) }
    }

    private fun enderecoDoIntent(i: Intent?): String? =
        if (i?.action == Intent.ACTION_VIEW) i.dataString?.takeIf { it.startsWith("http") } else null

    // ------------------------------------------------------------------ abas
    private fun novaAba(url: String) {
        if (abas.size >= maxAbas) {
            Toast.makeText(this, "Feche uma aba para abrir outra.", Toast.LENGTH_SHORT).show()
            return
        }
        val s = GeckoSession(GeckoSessionSettings.Builder().usePrivateMode(false).build())
        val aba = Aba(s)
        configurar(aba)
        s.open(runtime)
        abas.add(aba)
        selecionar(aba)
        carregar(aba, url)
    }

    private fun selecionar(aba: Aba) {
        if (atual === aba) return
        geckoView.releaseSession()
        // aba em segundo plano fica parada (sem desenhar nem rodar animações da página)
        atual?.sessao?.setActive(false)
        atual = aba
        geckoView.setSession(aba.sessao)
        aba.sessao.setActive(true)
        atualizar()
    }

    private fun fechar(aba: Aba) {
        val i = abas.indexOf(aba)
        abas.remove(aba)
        if (atual === aba) {
            geckoView.releaseSession()
            atual = null
        }
        aba.sessao.close()
        if (abas.isEmpty()) novaAba(INICIO)
        else if (atual == null) selecionar(abas[minOf(i, abas.size - 1)])
        else atualizar()
    }

    private fun carregar(aba: Aba, url: String) {
        aba.bloqueada = null
        aba.sessao.loadUri(url)
    }

    private fun navegarPara(texto: String) {
        val t = texto.trim()
        if (t.isEmpty()) return
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            !t.contains(' ') && t.contains('.') -> "https://$t"
            else -> BUSCA + Uri.encode(t)
        }
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(endereco.windowToken, 0)
        endereco.clearFocus()
        geckoView.requestFocus()
        atual?.let { carregar(it, url) }
    }

    private fun mostrarEndereco() {
        val a = atual ?: return
        if (!endereco.hasFocus()) endereco.setText(a.bloqueada ?: a.url.takeUnless { it.startsWith("data:") || it == "about:blank" } ?: "")
    }

    private fun atualizar() {
        val a = atual
        voltar.isEnabled = a?.podeVoltar == true
        avancar.isEnabled = a?.podeAvancar == true
        recarregar.glifoAtual = if (a?.carregando == true) BotaoRedondo.Glifo.PARAR else BotaoRedondo.Glifo.RECARREGAR
        progresso.valor = if (a?.carregando == true && a.bloqueada == null) a.progresso else 100
        aviso.visibility = if (a?.bloqueada != null) View.VISIBLE else View.GONE
        avisoEndereco.text = a?.bloqueada ?: ""
        mostrarEndereco()
        desenharAbas()
    }

    private fun desenharAbas() {
        faixa.removeAllViews()
        for (aba in abas) {
            val ativa = aba === atual
            val v = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = if (ativa) Visual.abaAtiva(context) else Visual.abaInativa(context)
                setPadding(dp(8), 0, dp(4), 0)
                contentDescription = aba.titulo
                setOnClickListener { selecionar(aba) }
                addView(ImageView(context).apply { setImageResource(R.drawable.ygara_globo) },
                    LinearLayout.LayoutParams(dp(16), dp(16)))
                addView(TextView(context).apply {
                    text = aba.titulo
                    textSize = 13f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    maxWidth = dp(130)
                    setTextColor(if (ativa) 0xFF1E1E1E.toInt() else 0xFF4A4A4A.toInt())
                    if (ativa) typeface = Typeface.DEFAULT_BOLD
                    setShadowLayer(1f, 0f, 1f, Color.WHITE)
                    setPadding(dp(6), 0, dp(4), 0)
                })
                addView(BotaoRedondo(context, BotaoRedondo.Glifo.FECHAR, false).apply {
                    contentDescription = "Fechar aba"
                    setOnClickListener { fechar(aba) }
                }, LinearLayout.LayoutParams(dp(20), dp(20)))
            }
            faixa.addView(v, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (ativa) 34 else 31)).apply {
                setMargins(0, 0, dp(2), 0)
            })
        }
    }

    // ------------------------------------------------------------------ Gecko
    /** Aviso de página bloqueada, desenhado pelo próprio Ygara (prata 2010, faixa da bandeira). */
    private fun avisoBloqueio(): View {
        val cartao = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(22))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFECECEC.toInt())).apply {
                cornerRadius = dp(10).toFloat(); setStroke(dp(1), 0xFF9A9A9A.toInt())
            }
            elevation = dp(3).toFloat()
        }
        val faixa = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            listOf(Visual.AZUL, Color.WHITE, Visual.AMARELO).forEach { cor ->
                addView(View(context).apply { setBackgroundColor(cor) }, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
            }
            background = android.graphics.drawable.GradientDrawable().apply { setStroke(dp(1), 0xFFB5B5B5.toInt()) }
            setPadding(dp(1), dp(1), dp(1), dp(1))
        }
        cartao.addView(faixa, LinearLayout.LayoutParams(MATCH_PARENT, dp(6)).apply { bottomMargin = dp(16) })
        cartao.addView(TextView(this).apply {
            text = "O Ygara bloqueou esta página"
            textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF0A5FC8.toInt()); setShadowLayer(1f, 0f, 1f, Color.WHITE)
        })
        cartao.addView(TextView(this).apply {
            text = "Este endereço não é permitido no Azul OS: outros navegadores e arquivos de instalação são bloqueados."
            textSize = 15f; setTextColor(0xFF2B3138.toInt()); setPadding(0, dp(10), 0, dp(8))
        })
        avisoEndereco = TextView(this).apply {
            textSize = 13f; setTextColor(0xFF555555.toInt()); typeface = Typeface.MONOSPACE
        }
        cartao.addView(avisoEndereco)
        cartao.addView(TextView(this).apply {
            text = "Ir para a página inicial"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(1f, 0f, -1f, 0xFF04449A.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(10))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF6FB2FF.toInt(), Visual.AZUL, 0xFF0656C4.toInt())).apply {
                cornerRadius = dp(18).toFloat(); setStroke(dp(1), 0xFF04449A.toInt())
            }
            isClickable = true
            setOnClickListener { atual?.let { carregar(it, INICIO) } }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        return android.widget.FrameLayout(this).apply {
            isClickable = true
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFF4F4F4.toInt(), 0xFFD9D9D9.toInt()))
            addView(cartao, android.widget.FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                setMargins(dp(18), dp(40), dp(18), 0)
            })
            visibility = View.GONE
        }
    }

    private fun bloquear(aba: Aba, url: String) {
        aba.bloqueada = url
        aba.titulo = "Página bloqueada"
        if (aba === atual) atualizar()
    }

    private fun decidir(aba: Aba?, uri: String): GeckoResult<AllowOrDeny> =
        if (permitido(aba, uri)) GeckoResult.allow() else GeckoResult.deny()

    /** Decide se a navegação pode seguir. */
    private fun permitido(aba: Aba?, uri: String): Boolean {
        val esquema = uri.substringBefore(':').lowercase()
        when (esquema) {
            "http", "https" -> if (bloqueio.bloqueado(uri)) {
                aba?.let { a -> geckoView.post { bloquear(a, uri) } }
                return false
            }
            "about" -> if (uri != "about:blank") return false
            "data", "blob", "javascript" -> {}
            "tel", "mailto", "sms", "smsto", "geo" -> {
                geckoView.post {
                    try {
                        val acao = if (esquema == "tel") Intent.ACTION_DIAL else if (esquema == "geo") Intent.ACTION_VIEW else Intent.ACTION_SENDTO
                        startActivity(Intent(acao, Uri.parse(uri)))
                    } catch (e: Exception) { }
                }
                return false
            }
            else -> return false // intent://, market://, file://, chrome:// ...
        }
        return true
    }

    private fun configurar(aba: Aba) {
        val s = aba.sessao
        s.navigationDelegate = object : NavigationDelegate {
            override fun onLocationChange(session: GeckoSession, url: String?,
                                          perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                                          hasUserGesture: Boolean) {
                val u = url ?: ""
                if (u.startsWith("http")) { aba.url = u; aba.bloqueada = null }
                if (aba === atual) atualizar()
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                aba.podeVoltar = canGoBack; if (aba === atual) atualizar()
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                aba.podeAvancar = canGoForward; if (aba === atual) atualizar()
            }

            override fun onLoadRequest(session: GeckoSession, request: NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? =
                decidir(aba, request.uri)

            override fun onSubframeLoadRequest(session: GeckoSession, request: NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? =
                decidir(null, request.uri)

            // links "abrir em nova janela": viram uma aba nova do Ygara
            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                geckoView.post { if (permitido(null, uri)) novaAba(uri) }
                return null
            }
        }
        s.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                aba.carregando = true; aba.progresso = 5; if (aba === atual) atualizar()
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                aba.carregando = false; aba.progresso = 100; if (aba === atual) atualizar()
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                aba.progresso = progress; if (aba === atual) progresso.valor = progress
            }
        }
        s.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                aba.titulo = if (title.isNullOrBlank()) aba.url else title
                desenharAbas()
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                baixar(response)
            }
        }
    }

    private fun baixar(r: WebResponse) {
        val disp = r.headers["Content-Disposition"] ?: r.headers["content-disposition"]
        val tipo = r.headers["Content-Type"] ?: r.headers["content-type"]
        val nome = URLUtil.guessFileName(r.uri, disp, tipo)
        try { r.body?.close() } catch (e: Exception) { }
        if (bloqueio.bloqueado(r.uri) || bloqueio.arquivoBloqueado(nome) ||
            tipo?.contains("android.package-archive") == true) {
            Toast.makeText(this, "Download bloqueado pelo Azul OS: $nome", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(DownloadManager.Request(Uri.parse(r.uri))
                .setTitle(nome)
                .setMimeType(tipo)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nome))
            Toast.makeText(this, "Baixando $nome", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Não foi possível baixar $nome", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val a = atual
        when {
            endereco.hasFocus() -> { endereco.clearFocus(); geckoView.requestFocus() }
            a?.bloqueada != null -> { a.bloqueada = null; a.titulo = a.url; atualizar() }
            a?.podeVoltar == true -> a.sessao.goBack()
            abas.size > 1 && a != null -> fechar(a)
            else -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    override fun onDestroy() {
        geckoView.releaseSession()
        abas.forEach { it.sessao.close() }
        abas.clear()
        super.onDestroy()
    }
}

/** Barra de progresso fina e azul, sem animação. */
class BarraProgresso(ctx: Context) : View(ctx) {
    private val p = Paint().apply { color = Visual.AZUL }
    private val fundo = Paint().apply { color = 0xFFB0B0B0.toInt() }
    var valor = 100
        set(v) { field = v; visibility = if (v in 0..99) VISIBLE else INVISIBLE; invalidate() }

    override fun onDraw(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fundo)
        c.drawRect(0f, 0f, width * valor / 100f, height.toFloat(), p)
    }
}
