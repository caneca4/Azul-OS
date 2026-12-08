package io.github.caneca4.ygara

import android.content.Context
import org.json.JSONObject

/**
 * Sites e arquivos bloqueados: a mesma lista "WebsiteFilter.Block" do Ygara de PC
 * (assets/policies.json = branding/ygara/policies.json), mais o equivalente de celular
 * (APKs e páginas de outros navegadores para Android).
 *
 * Os padrões seguem o formato do Firefox: "<esquema>://<host>/<caminho>", com * curinga.
 */
class Bloqueio(ctx: Context) {
    private val padroes: List<Regex>

    init {
        val json = ctx.assets.open("policies.json").bufferedReader().use { it.readText() }
        val lista = JSONObject(json).getJSONObject("policies").getJSONObject("WebsiteFilter").getJSONArray("Block")
        val todos = (0 until lista.length()).map { lista.getString(it) } + EXTRAS_CELULAR
        padroes = todos.mapNotNull { converter(it) }
    }

    fun bloqueado(url: String): Boolean {
        val semFragmento = url.substringBefore('#')
        return padroes.any { it.matches(semFragmento) }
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
