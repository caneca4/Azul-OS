package io.github.caneca4.azulos

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom

/** Senha de administrador do modo travado. Padrão "21062024"; trocada, fica só como hash SHA-256 com sal. */
object Senha {
    const val PADRAO = "21062024"

    fun prefs(ctx: Context): SharedPreferences =
        ctx.createDeviceProtectedStorageContext().getSharedPreferences("azul", Context.MODE_PRIVATE)

    private fun hash(sal: String, senha: String): String =
        MessageDigest.getInstance("SHA-256").digest((sal + senha).toByteArray())
            .joinToString("") { "%02x".format(it) }

    /** Uma vez por celular: volta para a senha padrão nova (vale também para quem já tinha trocado a senha). */
    private fun migrar(ctx: Context) {
        val p = prefs(ctx)
        if (!p.getBoolean("senha_21062024", false))
            p.edit().remove("sal").remove("hash").putBoolean("senha_21062024", true).apply()
    }

    fun confere(ctx: Context, tentativa: String): Boolean {
        migrar(ctx)
        val p = prefs(ctx)
        val sal = p.getString("sal", null) ?: return tentativa == PADRAO
        return MessageDigest.isEqual(hash(sal, tentativa).toByteArray(), (p.getString("hash", "") ?: "").toByteArray())
    }

    fun trocar(ctx: Context, nova: String) {
        migrar(ctx)
        val b = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val sal = b.joinToString("") { "%02x".format(it) }
        prefs(ctx).edit().putString("sal", sal).putString("hash", hash(sal, nova)).apply()
    }

    fun ehPadrao(ctx: Context): Boolean { migrar(ctx); return prefs(ctx).getString("sal", null) == null }
}
