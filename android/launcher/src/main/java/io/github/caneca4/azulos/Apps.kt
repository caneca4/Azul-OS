package io.github.caneca4.azulos

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Telephony

/** Os apps permitidos no Azul OS Mobile. Cada um é encontrado pela função (discar, câmera...),
 *  então funciona com os apps da Samsung, do Google ou de outro fabricante. */
object Apps {
    const val YGARA = "io.github.caneca4.ygara"
    const val YGARA_ATIVIDADE = "io.github.caneca4.ygara.MainActivity"

    /** Ação especial do launcher (não abre outro app). */
    enum class Especial { NENHUM, CONFIGURACOES, SOBRE }

    class App(
        val id: String,
        val rotulo: String,
        val icone: Int,
        val especial: Especial = Especial.NENHUM,
        val intencao: (Context) -> Intent? = { null },
        /** App de fora que só aparece se já vier no celular (ex.: instalado de fábrica); usa o ícone dele. */
        val deFabrica: List<String> = emptyList(),
    )

    /** Primeiro dos pacotes que estiver instalado no celular. */
    fun instalado(ctx: Context, pacotes: List<String>): String? = pacotes.firstOrNull {
        try { ctx.packageManager.getPackageInfo(it, 0); true } catch (e: PackageManager.NameNotFoundException) { false }
    }

    private fun categoria(cat: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, cat)

    val ygara = App("ygara", "Ygara", R.drawable.ic_ygara, intencao = {
        Intent(Intent.ACTION_MAIN).setComponent(ComponentName(YGARA, YGARA_ATIVIDADE))
    })
    val telefone = App("telefone", "Telefone", R.drawable.ic_telefone, intencao = { Intent(Intent.ACTION_DIAL) })
    val mensagens = App("mensagens", "Mensagens", R.drawable.ic_mensagens, intencao = { ctx ->
        val sms = Telephony.Sms.getDefaultSmsPackage(ctx)
        sms?.let { ctx.packageManager.getLaunchIntentForPackage(it) } ?: categoria(Intent.CATEGORY_APP_MESSAGING)
    })
    val camera = App("camera", "Câmera", R.drawable.ic_camera, intencao = {
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
    })
    val galeria = App("galeria", "Galeria", R.drawable.ic_galeria, intencao = { categoria(Intent.CATEGORY_APP_GALLERY) })
    // Calculadora e Relógio são do próprio Azul OS: funcionam em qualquer celular e no modo travado
    val calculadora = App("calculadora", "Calculadora", R.drawable.ic_calculadora, intencao = { ctx ->
        Intent(ctx, CalculadoraActivity::class.java)
    })
    val configuracoes = App("configuracoes", "Configurações", R.drawable.ic_configuracoes, Especial.CONFIGURACOES)
    val contatos = App("contatos", "Contatos", R.drawable.ic_contatos, intencao = { categoria(Intent.CATEGORY_APP_CONTACTS) })
    val relogio = App("relogio", "Relógio", R.drawable.ic_relogio, intencao = { ctx ->
        Intent(ctx, RelogioActivity::class.java)
    })
    val agenda = App("agenda", "Agenda", R.drawable.ic_agenda, intencao = { categoria(Intent.CATEGORY_APP_CALENDAR) })
    val musica = App("musica", "Música", R.drawable.ic_musica, intencao = { categoria(Intent.CATEGORY_APP_MUSIC) })
    val sobre = App("sobre", "Sobre o Azul OS", R.drawable.ic_sobre, Especial.SOBRE)
    // Mapas: o app de mapas do celular (normalmente o Google Maps); sem nenhum, o OpenStreetMap no Ygara
    val mapa = App("mapa", "Mapas", R.drawable.ic_mapa, intencao = { ctx ->
        val app = categoria(Intent.CATEGORY_APP_MAPS)
        val pm = ctx.packageManager
        when {
            pm.resolveActivity(app, 0) != null -> app
            instalado(ctx, listOf(GOOGLE_MAPS)) != null -> pm.getLaunchIntentForPackage(GOOGLE_MAPS)
            else -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/"))
                .setComponent(ComponentName(YGARA, YGARA_ATIVIDADE))
        }
    })
    // TikTok: não pode ser distribuído pelo Azul OS; aparece (e é liberado no modo travado) se já vier no celular
    private val TIKTOK = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")
    val tiktok = App("tiktok", "TikTok", R.drawable.ic_sobre, deFabrica = TIKTOK, intencao = { ctx ->
        instalado(ctx, TIKTOK)?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
    })
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"

    // Rádio: o rádio FM do próprio celular (Motorola, Xiaomi, LG...); sem ele, as rádios online no Ygara
    private val RADIO_FM = listOf(
        "com.motorola.fmplayer", "com.android.fmradio", "com.caf.fmradio", "com.android.fm", "com.miui.fm",
        "com.huawei.android.FMRadio", "com.sec.android.app.fm", "com.lge.fmradio", "com.asus.fmradio",
        "com.sonyericsson.fmradio", "com.mediatek.fmradio", "com.transsion.fmradio",
    )
    val radio = App("radio", "Rádio", R.drawable.ic_radio, intencao = { ctx ->
        instalado(ctx, RADIO_FM)?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.radios.com.br/"))
                .setComponent(ComponentName(YGARA, YGARA_ATIVIDADE))
    })

    /** App de fora que aparece (com o ícone dele) só se já vier instalado no celular. */
    private fun deFabrica(id: String, rotulo: String, pacotes: List<String>) =
        App(id, rotulo, R.drawable.ic_sobre, deFabrica = pacotes, intencao = { ctx ->
            instalado(ctx, pacotes)?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
        })
    val kwai = deFabrica("kwai", "Kwai", listOf("com.kwai.video", "com.kwai.bulldog", "com.kwai.kwai_lite"))
    val shopee = deFabrica("shopee", "Shopee", listOf("com.shopee.br", "com.shopee.br.lite"))

    /** Dock embaixo (sem nomes) e grade com o resto dos apps permitidos. */
    val dock = listOf(ygara, telefone, mensagens, camera, configuracoes)
    // 8 por página (2 fileiras): os apps do Azul OS na primeira, TikTok, Rádio, Kwai e Shopee na segunda
    val grade = listOf(contatos, galeria, calculadora, relogio, agenda, musica, mapa, sobre, tiktok, radio, kwai, shopee)
    val todos = dock + grade

    /** Pacote que atende a intenção, ou null se o celular não tiver esse app. */
    fun pacote(ctx: Context, app: App): String? {
        val i = app.intencao(ctx) ?: return null
        i.component?.let { c ->
            return try { ctx.packageManager.getPackageInfo(c.packageName, 0); c.packageName }
            catch (e: PackageManager.NameNotFoundException) { null }
        }
        val pm = ctx.packageManager
        val r = if (Build.VERSION.SDK_INT >= 33)
            pm.resolveActivity(i, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        else @Suppress("DEPRECATION") pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)
        val p = r?.activityInfo?.packageName ?: return null
        // "android" = janela de escolha do sistema (vários apps); pega o primeiro candidato real
        if (p == "android") {
            @Suppress("DEPRECATION")
            return pm.queryIntentActivities(i, 0).firstOrNull()?.activityInfo?.packageName
        }
        return p
    }

    /** Pacotes que o modo travado deixa abrir. */
    fun pacotesPermitidos(ctx: Context): Array<String> {
        val s = linkedSetOf(ctx.packageName, YGARA)
        todos.forEach { a -> pacote(ctx, a)?.let { s.add(it) } }
        // Telas do sistema necessárias para os apps permitidos funcionarem:
        // chamadas (Samsung/Google/AOSP), pedidos de permissão e a janela "abrir com".
        s.addAll(listOf(
            "com.samsung.android.incallui", "com.android.incallui", "com.android.server.telecom",
            "com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer",
            "com.google.android.permissioncontroller", "com.android.permissioncontroller",
            "com.android.intentresolver", "com.android.documentsui", "com.google.android.documentsui",
        ))
        return s.toTypedArray()
    }

    /** Todo app que se apresenta como navegador (abre qualquer endereço https). */
    fun navegadoresInstalados(ctx: Context): Set<String> {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE)
        val pm = ctx.packageManager
        val lista = if (Build.VERSION.SDK_INT >= 33)
            pm.queryIntentActivities(i, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        else @Suppress("DEPRECATION") pm.queryIntentActivities(i, PackageManager.MATCH_ALL)
        return lista.map { it.activityInfo.packageName }.toSet()
    }

    /** Navegadores conhecidos (escondidos mesmo que ainda não estejam instalados). */
    val NAVEGADORES_CONHECIDOS = listOf(
        "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary", "com.google.android.apps.chrome",
        "com.sec.android.app.sbrowser", "com.sec.android.app.sbrowser.beta", "com.sec.android.app.sbrowser.lite",
        "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.fenix", "org.mozilla.focus", "org.mozilla.klar",
        "com.microsoft.emmx", "com.opera.browser", "com.opera.mini.native", "com.opera.gx", "com.brave.browser",
        "com.duckduckgo.mobile.android", "com.vivaldi.browser", "com.kiwibrowser.browser", "com.UCMobile.intl",
        "com.uc.browser.en", "com.yandex.browser", "mark.via.gp", "com.mi.globalbrowser", "com.huawei.browser",
        "org.torproject.torbrowser", "io.github.forkmaintainers.iceraven", "us.spotco.fennec_dos", "org.bromite.bromite",
        "com.cloudmosa.puffinFree", "com.android.browser", "com.google.android.googlequicksearchbox.webview",
    )
}
