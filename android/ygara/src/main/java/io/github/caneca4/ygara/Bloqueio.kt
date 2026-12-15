package io.github.caneca4.ygara

import android.content.Context
import android.net.Uri
import org.json.JSONObject

/**
 * Sites e arquivos bloqueados: a mesma lista "WebsiteFilter.Block" do Ygara de PC
 * (assets/policies.json = branding/ygara/policies.json), mais o equivalente de celular
 * (APKs e páginas de outros navegadores para Android) e a lista só do celular em
 * assets/bloqueio-celular.txt (sites pornográficos e a rede social X/Twitter).
 *
 * Os padrões seguem o formato do Firefox: "<esquema>://<host>/<caminho>", com * curinga.
 */
class Bloqueio(ctx: Context) {
    private val padroes: List<Regex>
    private val dominios = HashSet<String>()
    private val palavras = mutableListOf<String>()
    private val termos = mutableListOf<String>()
    private val finais = mutableListOf<String>()
    private val buscas = mutableListOf<String>()

    init {
        val json = ctx.assets.open("policies.json").bufferedReader().use { it.readText() }
        val lista = JSONObject(json).getJSONObject("policies").getJSONObject("WebsiteFilter").getJSONArray("Block")
        val todos = (0 until lista.length()).map { lista.getString(it) } + EXTRAS_CELULAR
        padroes = todos.mapNotNull { converter(it) }
        ctx.assets.open("bloqueio-celular.txt").bufferedReader().useLines { linhas ->
            for (l in linhas.map { it.trim().lowercase() }) when {
                l.isEmpty() || l.startsWith("#") -> {}
                l.startsWith("palavra:") -> palavras.add(l.removePrefix("palavra:"))
                l.startsWith("termo:") -> termos.add(l.removePrefix("termo:"))
                l.startsWith("busca:") -> buscas.add(normalizar(l.removePrefix("busca:")))
                l.startsWith("final:") -> finais.add("." + l.removePrefix("final:"))
                else -> dominios.add(l)
            }
        }
    }

    /** O nome do site (ou um domínio acima dele) está na lista do celular? */
    fun siteBloqueado(host: String): Boolean {
        val h = host.lowercase().trimEnd('.').removePrefix("www.")
        if (finais.any { h.endsWith(it) }) return true
        if (palavras.any { it in h }) return true
        var d = h
        while (true) {
            if (d in dominios) return true
            val ponto = d.indexOf('.')
            if (ponto < 0) return false
            d = d.substring(ponto + 1)
        }
    }

    /** O texto (o que foi digitado, ou um endereço já decodificado) tem um termo proibido? */
    fun termoProibido(texto: String): Boolean {
        val t = texto.lowercase()
        return termos.any { it in t }
    }

    fun bloqueado(url: String): Boolean {
        val decodificado = try { Uri.decode(url.replace('+', ' ')) } catch (e: Exception) { url }
        if (termoProibido(decodificado)) return true
        val semFragmento = url.substringBefore('#')
        val host = try { Uri.parse(semFragmento).host } catch (e: Exception) { null }
        if (host != null && siteBloqueado(host)) return true
        if (buscaBloqueada(semFragmento)) return true
        return padroes.any { it.matches(semFragmento) }
    }

    /** Parâmetros que os sites de pesquisa (DuckDuckGo, Google, Bing, Yahoo, YouTube, Wikipédia...) usam para o texto. */
    private val PARAMETROS_BUSCA = setOf("q", "p", "query", "search", "search_query", "text", "wd", "k", "term", "s")

    private fun normalizar(t: String): String =
        java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), "")

    /** A pesquisa (em qualquer site) contém um termo bloqueado? */
    fun buscaBloqueada(url: String): Boolean {
        if (buscas.isEmpty()) return false
        val u = try { Uri.parse(url) } catch (e: Exception) { return false }
        val textos = try {
            u.queryParameterNames.filter { it.lowercase() in PARAMETROS_BUSCA }.flatMap { u.getQueryParameters(it) }
        } catch (e: Exception) { emptyList() }
        // pesquisas no caminho, como /search/taiwan ou /wiki/Especial:Pesquisar/taiwan
        val caminho = u.path ?: ""
        val tudo = (textos + if (Regex("(?i)/(search|pesquisa|busca|results?)").containsMatchIn(caminho)) listOf(caminho) else emptyList())
            .map { normalizar(it) }
        return tudo.any { t -> buscas.any { it in t } }
    }

    /**
     * Pesquisa segura obrigatória: se o endereço é uma pesquisa no DuckDuckGo, Google, Bing ou Yahoo sem o
     * filtro de conteúdo adulto no máximo, devolve o mesmo endereço com o filtro ligado (senão, null).
     */
    fun buscaSegura(url: String): String? {
        val u = try { Uri.parse(url) } catch (e: Exception) { return null }
        val h = u.host?.lowercase() ?: return null
        val (param, valor) = when {
            h == "duckduckgo.com" || h.endsWith(".duckduckgo.com") -> "kp" to "1"
            Regex("^(www\\.)?google\\.[a-z.]+$").matches(h) && u.path?.startsWith("/search") == true -> "safe" to "active"
            (h == "bing.com" || h.endsWith(".bing.com")) && u.path?.startsWith("/search") == true -> "adlt" to "strict"
            h.endsWith("search.yahoo.com") -> "vm" to "r"
            else -> return null
        }
        if (u.getQueryParameter("q") == null && u.getQueryParameter("p") == null) return null
        if (u.getQueryParameter(param) == valor) return null
        val b = u.buildUpon().clearQuery()
        u.queryParameterNames.filter { it != param }.forEach { n -> u.getQueryParameters(n).forEach { b.appendQueryParameter(n, it) } }
        return b.appendQueryParameter(param, valor).build().toString()
    }

    /** Arquivo baixado bloqueado pelo nome (quando o endereço não termina com a extensão). */
    fun arquivoBloqueado(nome: String): Boolean {
        val n = nome.lowercase()
        return EXTENSOES.any { n.endsWith(it) }
    }

    companion object {
        val EXTENSOES = listOf(".apk", ".apks", ".xapk", ".apkm", ".aab", ".deb", ".rpm", ".appimage",
            ".flatpak", ".flatpakref", ".snap")

        val EXTRAS_CELULAR = listOf(
            "*://*/*.apk", "*://*/*.apk?*", "*://*/*.apks", "*://*/*.xapk", "*://*/*.apkm",
            "*://play.google.com/store/apps/details?id=com.android.chrome*",
            "*://play.google.com/store/apps/details?id=com.sec.android.app.sbrowser*",
            "*://play.google.com/store/apps/details?id=org.mozilla.*",
            "*://play.google.com/store/apps/details?id=com.microsoft.emmx*",
            "*://play.google.com/store/apps/details?id=com.opera.*",
            "*://play.google.com/store/apps/details?id=com.brave.browser*",
            "*://play.google.com/store/apps/details?id=com.duckduckgo.mobile.android*",
            "*://play.google.com/store/apps/details?id=com.vivaldi.browser*",
            "*://play.google.com/store/apps/details?id=com.kiwibrowser.browser*",
            "*://galaxystore.samsung.com/detail/com.sec.android.app.sbrowser*",
            "*://www.apkmirror.com/*", "*://apkpure.com/*", "*://*.apkpure.com/*", "*://f-droid.org/*",
            "*://*.uptodown.com/*",
        )

        /** Converte um padrão do Firefox em expressão regular sobre o endereço inteiro. */
        fun converter(p: String): Regex? {
            val i = p.indexOf("://")
            if (i < 0) return null
            val esquema = p.substring(0, i)
            val resto = p.substring(i + 3)
            val barra = resto.indexOf('/')
            val host = if (barra < 0) resto else resto.substring(0, barra)
            val caminho = if (barra < 0) "/*" else resto.substring(barra)
            val re = StringBuilder()
            re.append(if (esquema == "*") "https?" else Regex.escape(esquema))
            re.append("://")
            re.append(when {
                host == "*" -> "[^/]*"
                host.startsWith("*.") -> "([^/]*\\.)?" + Regex.escape(host.substring(2))
                else -> Regex.escape(host)
            })
            re.append("(:[0-9]+)?")
            re.append(caminho.split('*').joinToString(".*") { if (it.isEmpty()) "" else Regex.escape(it) })
            return try { Regex(re.toString(), RegexOption.IGNORE_CASE) } catch (e: Exception) { null }
        }
    }
}
