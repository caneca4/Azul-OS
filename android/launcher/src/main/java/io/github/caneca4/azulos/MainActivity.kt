package io.github.caneca4.azulos

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.view.MotionEvent
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast

/**
 * Tela inicial do Azul OS Mobile: papel de parede colorido sob a barra de status, logo e nome no
 * canto superior esquerdo, pesquisa, relógio grande com a data, grade de ladrilhos e dock de vidro.
 */
class MainActivity : Activity() {
    private companion object { const val POR_PAGINA = 8 }
    private lateinit var paginas: Paginas
    private lateinit var pontos: TextView
    private lateinit var dock: LinearLayout
    private lateinit var aviso: TextView
    private lateinit var estado: TextView
    private lateinit var hora: TextClock
    private lateinit var clima: TextView
    private lateinit var busca: EditText
    private lateinit var raiz: FrameLayout
    private var politicasAplicadas = false

    private fun dp(v: Number) = Estilo.dp(this, v)
    private val compacta get() = resources.displayMetrics.let { it.heightPixels / it.density < 700 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Estilo.telaCheia(this)
        raiz = FrameLayout(this).apply { isFocusableInTouchMode = true }
        raiz.addView(ImageView(this).apply {
            setImageResource(R.drawable.papel_de_parede)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        val coluna = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        raiz.addView(coluna, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        coluna.addView(barraSuperior(), LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
        coluna.addView(barraBusca(), LinearLayout.LayoutParams(MATCH_PARENT, dp(44)).apply {
            setMargins(dp(14), dp(4), dp(14), 0)
        })
        coluna.addView(relogio(), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dp(if (compacta) 6 else 18)
        })

        aviso = TextView(this).apply {
            setPadding(dp(14), dp(8), dp(14), dp(8))
            textSize = 13f
            setTextColor(0xFF20252B.toInt())
            background = Estilo.painelClaro(this@MainActivity)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            visibility = View.GONE
        }
        coluna.addView(aviso, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(dp(12), dp(8), dp(12), 0)
        })

        // grade em páginas de 2 fileiras (deslizar para o lado)
        paginas = Paginas()
        coluna.addView(FrameLayout(this).apply {
            addView(paginas, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        // pontinhos de página
        pontos = TextView(this).apply { textSize = 8f; gravity = Gravity.CENTER; letterSpacing = 0.6f }
        coluna.addView(pontos, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(6) })
        paginas.aoMudar = { marcarPagina() }

        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = Estilo.vidroEscuro(this@MainActivity, dp(28).toFloat())
            setPadding(dp(6), dp(10), dp(6), dp(10))
        }
        coluna.addView(dock, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(dp(10), 0, dp(10), dp(10))
        })

        setContentView(raiz)
        InstaladorYgara.aoMudar = { montar() }
    }

    private fun barraSuperior(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), 0, dp(14), 0)
        // logo do Azul OS: só aqui, no canto superior esquerdo
        addView(ImageView(context).apply {
            setImageResource(R.drawable.logo_azul)
            contentDescription = "Azul OS"
        }, LinearLayout.LayoutParams(dp(28), dp(28)))
        addView(TextView(context).apply {
            // Liberation Sans: fonte livre com as mesmas medidas da Arial
            text = "Azul OS"
            textSize = 19f
            typeface = resources.getFont(R.font.liberation_sans_bold)
            Estilo.rotulo(this)
            setPadding(dp(8), 0, 0, 0)
        })
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        estado = TextView(context).apply { textSize = 12f; Estilo.rotulo(this) }
        addView(estado)
    }

    private fun barraBusca(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = Estilo.barraBusca(this@MainActivity)
        setPadding(dp(16), 0, dp(10), 0)
        addView(Lupa(context), LinearLayout.LayoutParams(dp(20), dp(20)))
        busca = EditText(context).apply {
            hint = "Pesquisar na internet"
            setHintTextColor(0xD9FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 16f
            background = null
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            contentDescription = "Pesquisar na internet"
            setPadding(dp(10), 0, 0, 0)
            setOnEditorActionListener { v, _, _ -> pesquisar(v.text.toString()); true }
        }
        addView(busca, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
    }

    /** Lupa desenhada em código (círculo + cabo). */
    private class Lupa(ctx: android.content.Context) : View(ctx) {
        private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE; color = Color.WHITE; strokeCap = android.graphics.Paint.Cap.ROUND
        }
        override fun onDraw(c: android.graphics.Canvas) {
            val s = width.toFloat()
            p.strokeWidth = s * 0.13f
            c.drawCircle(s * 0.42f, s * 0.42f, s * 0.28f, p)
            c.drawLine(s * 0.63f, s * 0.63f, s * 0.9f, s * 0.9f, p)
        }
    }

    private fun pesquisar(t: String) {
        val texto = t.trim()
        if (texto.isEmpty()) return
        busca.setText("")
        esconderTeclado()
        if (!Politicas.ygaraInstalado(this) && Politicas.ehDono(this)) {
            Toast.makeText(this, InstaladorYgara.situacao ?: "O Ygara ainda está sendo instalado.", Toast.LENGTH_LONG).show()
            return
        }
        val endereco = if (Regex("^[\\w-]+(\\.[\\w-]+)+(/.*)?$").matches(texto) && ' ' !in texto) "https://$texto"
            else "https://duckduckgo.com/?kp=1&q=" + Uri.encode(texto)
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(endereco)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Politicas.ygaraInstalado(this)) i.component = ComponentName(Apps.YGARA, Apps.YGARA_ATIVIDADE)
        try { startActivity(i) } catch (e: Exception) {
            Toast.makeText(this, "Nenhum navegador disponível.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun esconderTeclado() {
        busca.clearFocus()
        raiz.requestFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(busca.windowToken, 0)
    }

    /** Relógio grande e fino com a data por extenso (toque abre o Relógio). */
    private fun relogio(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        isClickable = true
        contentDescription = "Relógio e data"
        setOnClickListener { abrir(Apps.relogio) }
        hora = TextClock(context).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"
            gravity = Gravity.CENTER
            textSize = if (compacta) 60f else 76f
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setShadowLayer(10f, 0f, 2f, 0x99000000.toInt())
        }
        addView(hora)
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(TextClock(context).apply {
                format24Hour = "EEEE, d 'de' MMMM"; format12Hour = format24Hour
                textSize = 16f
                Estilo.rotulo(this)
            })
            // temperatura de agora (Open-Meteo), atualizada a cada 30 min
            clima = TextView(context).apply {
                textSize = 16f
                Estilo.rotulo(this)
                text = Clima.texto(this@MainActivity) ?: ""
            }
            addView(clima)
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    override fun onResume() {
        super.onResume()
        if (!politicasAplicadas) { Politicas.aplicar(this); politicasAplicadas = true }
        else Politicas.esconderNavegadores(this)
        Politicas.entrarNoModoTravado(this)
        InstaladorYgara.iniciar(this)
        Atualizador.agendar(this)
        Atualizador.naTelaInicial(this)
        Despertador.agendarTodos(this)
        Clima.atualizar(this) { t -> clima.text = t ?: "" }
        esconderTeclado()
        paginas.pagina = 0 // ao voltar para a tela inicial, começa na primeira página
        montar()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { esconderTeclado() /* a tela inicial não fecha */ }

    private fun montar() {
        estado.text = when {
            !Politicas.ehDono(this) -> ""
            Politicas.travado(this) -> "Modo travado"
            else -> "Modo administrador"
        }
        val s = InstaladorYgara.situacao
        aviso.text = s ?: ""
        aviso.visibility = if (s == null || Politicas.ygaraInstalado(this)) View.GONE else View.VISIBLE

        // Tamanhos pela tela: em telas baixas (ex.: 1080x1920 a 480 dpi = 360x640 dp) ícones menores
        val dm = resources.displayMetrics
        val largura = dm.widthPixels - dp(12)
        val iconeGrade = dp(if (compacta) 52 else 60)
        val vaga = (dm.widthPixels - dp(20) - dp(12)) / Apps.dock.size
        val iconeDock = minOf(dp(if (compacta) 52 else 58), vaga - dp(10))
        val tira = paginas.tira
        tira.removeAllViews()
        Apps.grade.filter { disponivel(it) }.chunked(POR_PAGINA).forEach { apps ->
            val grade = GridLayout(this).apply { columnCount = 4; setPadding(dp(6), 0, dp(6), dp(4)) }
            for (app in apps) {
                grade.addView(icone(app, iconeGrade, comRotulo = true), GridLayout.LayoutParams().apply {
                    width = largura / 4; height = WRAP_CONTENT
                    setMargins(0, dp(if (compacta) 2 else 6), 0, dp(if (compacta) 4 else 8))
                })
            }
            tira.addView(grade, LinearLayout.LayoutParams(dm.widthPixels, WRAP_CONTENT).apply { gravity = Gravity.TOP })
        }
        paginas.pagina = paginas.pagina.coerceIn(0, maxOf(0, tira.childCount - 1))
        paginas.post { paginas.scrollTo(paginas.pagina * paginas.width, 0) }
        marcarPagina()
        dock.removeAllViews()
        for (app in Apps.dock) {
            dock.addView(icone(app, iconeDock, comRotulo = false), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
    }

    private fun marcarPagina() {
        val n = paginas.tira.childCount
        pontos.visibility = if (n > 1) View.VISIBLE else View.INVISIBLE
        val t = android.text.SpannableStringBuilder()
        for (i in 0 until n) {
            val ini = t.length
            t.append("●")
            t.setSpan(android.text.style.ForegroundColorSpan(if (i == paginas.pagina) 0xF2FFFFFF.toInt() else 0x66FFFFFF),
                ini, t.length, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        pontos.text = t
    }

    /** Rolagem lateral que para sempre numa página inteira (sem bibliotecas: um HorizontalScrollView com encaixe). */
    private inner class Paginas : HorizontalScrollView(this@MainActivity) {
        val tira = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        var pagina = 0
        var aoMudar: () -> Unit = {}
        private var inicioX = 0f

        init {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(tira, LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }

        override fun fling(velocityX: Int) { /* o encaixe abaixo decide a página */ }

        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) inicioX = e.x
            val r = super.dispatchTouchEvent(e)
            if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
                val arrasto = inicioX - e.x
                val limite = width * 0.15f
                val nova = when {
                    arrasto > limite -> pagina + 1
                    arrasto < -limite -> pagina - 1
                    else -> pagina
                }.coerceIn(0, maxOf(0, tira.childCount - 1))
                smoothScrollTo(nova * width, 0)
                if (nova != pagina) { pagina = nova; aoMudar() }
            }
            return r
        }
    }

    private fun disponivel(app: Apps.App) =
        app.especial != Apps.Especial.NENHUM || app === Apps.ygara || Apps.pacote(this, app) != null

    private fun icone(app: Apps.App, tamanho: Int, comRotulo: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(2), dp(4), dp(2), dp(4))
        background = Estilo.realceToque(this@MainActivity)
        isClickable = true
        contentDescription = app.rotulo
        addView(FrameLayout(context).apply {
            addView(ImageView(context).apply {
                // app que já veio no celular (ex.: TikTok): usa o ícone do próprio app
                val proprio = Apps.instalado(context, app.deFabrica)?.let {
                    try { context.packageManager.getApplicationIcon(it) } catch (e: Exception) { null }
                }
                if (proprio != null) setImageDrawable(proprio) else setImageResource(app.icone)
            }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            // a Agenda mostra o dia de hoje
            if (app === Apps.agenda) addView(TextView(context).apply {
                text = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH).toString()
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, tamanho * 0.24f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(0xFFFFFFFF.toInt())
                gravity = Gravity.CENTER
                includeFontPadding = false
            }, FrameLayout.LayoutParams(MATCH_PARENT, (tamanho * 0.32f).toInt(), Gravity.BOTTOM).apply {
                bottomMargin = (tamanho * 0.255f).toInt()
            })
        }, LinearLayout.LayoutParams(tamanho, tamanho))
        if (comRotulo) addView(TextView(context).apply {
            text = app.rotulo
            textSize = 12.5f
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            Estilo.rotulo(this)
            setPadding(0, dp(4), 0, 0)
        })
        if (app === Apps.ygara && !Politicas.ygaraInstalado(this@MainActivity)) alpha = 0.45f
        setOnClickListener { abrir(app) }
    }

    /** Diálogo no tema atual do próprio Android (Material / One UI). */
    @Suppress("DEPRECATION")
    private fun dialogo() = AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)

    private fun abrir(app: Apps.App) {
        when (app.especial) {
            Apps.Especial.CONFIGURACOES -> configuracoes()
            Apps.Especial.SOBRE -> sobre()
            Apps.Especial.NENHUM -> {
                if (app === Apps.ygara && !Politicas.ygaraInstalado(this)) {
                    Toast.makeText(this, InstaladorYgara.situacao ?: "O Ygara ainda está sendo instalado.", Toast.LENGTH_LONG).show()
                    InstaladorYgara.iniciar(this)
                    return
                }
                val i = app.intencao(this) ?: return
                try {
                    startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Toast.makeText(this, "${app.rotulo} não está disponível neste celular.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ------------------------------------------------------------ Configurações (protegidas por senha)
    private fun configuracoes() {
        when {
            !Politicas.ehDono(this) -> startActivity(Intent(Settings.ACTION_SETTINGS))
            Politicas.travado(this) -> pedirSenha { menuAdministrador() }
            else -> menuAdministrador()
        }
    }

    private fun campoSenha(dica: String) = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        hint = dica
        isSingleLine = true
    }

    private fun caixa(vararg vs: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(8), dp(22), 0)
        vs.forEach { addView(it) }
    }

    private fun pedirSenha(depois: () -> Unit) {
        val campo = campoSenha("Senha de administrador")
        dialogo()
            .setIcon(R.drawable.ic_configuracoes)
            .setTitle("Configurações bloqueadas")
            .setMessage("O Azul OS está no modo travado. Para mexer nas configurações, digite a senha de administrador.")
            .setView(caixa(campo))
            .setPositiveButton("Entrar") { _, _ ->
                if (Senha.confere(this, campo.text.toString())) depois()
                else Toast.makeText(this, "Senha incorreta.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun menuAdministrador() {
        val travado = Politicas.travado(this)
        val opcoes = mutableListOf<Pair<String, () -> Unit>>()
        opcoes += (if (travado) "Abrir Configurações do Android (sai do modo travado)" else "Abrir Configurações do Android") to {
            Politicas.abrirConfiguracoesDoAndroid(this)
        }
        if (travado) opcoes += "Sair do modo travado" to { Politicas.sairDoModoTravado(this); montar() }
        else opcoes += "Voltar ao modo travado" to {
            // reaplica tudo: a lista de apps permitidos inclui apps instalados enquanto estava destravado
            Politicas.definirTravado(this, true); Politicas.aplicar(this); Politicas.entrarNoModoTravado(this); montar()
        }
        opcoes += "Procurar atualização agora" to { procurarAtualizacao() }
        opcoes += "Trocar a senha de administrador" to { trocarSenha() }
        opcoes += "Remover o Azul OS deste celular" to { confirmarRemocao() }
        dialogo()
            .setIcon(R.drawable.ic_configuracoes)
            .setTitle("Administrador")
            .setItems(opcoes.map { it.first }.toTypedArray()) { _, i -> opcoes[i].second() }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun trocarSenha() {
        val nova = campoSenha("Nova senha")
        val repete = campoSenha("Repita a nova senha")
        dialogo()
            .setTitle("Trocar a senha de administrador")
            .setView(caixa(nova, repete))
            .setPositiveButton("Trocar") { _, _ ->
                val s = nova.text.toString()
                when {
                    s.length < 4 -> Toast.makeText(this, "A senha precisa de pelo menos 4 caracteres.", Toast.LENGTH_LONG).show()
                    s != repete.text.toString() -> Toast.makeText(this, "As senhas não são iguais.", Toast.LENGTH_LONG).show()
                    else -> { Senha.trocar(this, s); Toast.makeText(this, "Senha trocada.", Toast.LENGTH_SHORT).show() }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarRemocao() {
        dialogo()
            .setTitle("Remover o Azul OS?")
            .setMessage("O celular sai do modo travado, os outros navegadores voltam e o Azul OS deixa de administrar o aparelho. " +
                "Depois disso, o Azul OS e o Ygara podem ser desinstalados normalmente.")
            .setPositiveButton("Remover") { _, _ ->
                Politicas.remover(this)
                Toast.makeText(this, "O Azul OS não administra mais este celular.", Toast.LENGTH_LONG).show()
                montar()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun procurarAtualizacao() {
        Toast.makeText(this, "Procurando atualização…", Toast.LENGTH_SHORT).show()
        Atualizador.verificar(this, forcar = true) {
            runOnUiThread {
                Toast.makeText(this, Atualizador.situacao ?: Atualizador.ultimoErro(this)
                    ?: "O Azul OS está atualizado (versão ${BuildConfig.VERSION_NAME}).",
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun sobre() {
        dialogo()
            .setIcon(R.drawable.logo_azul)
            .setTitle("Azul OS Mobile ${BuildConfig.VERSION_NAME}")
            .setPositiveButton("OK", null)
            .show()
    }
}
