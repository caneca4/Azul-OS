package io.github.caneca4.azulos

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom

/** Senha de administrador do modo travado. Padrão "2010"; guardada só como hash SHA-256 com sal. */
object Senha {
    const val PADRAO = "2010"

    fun prefs(ctx: Context): SharedPreferences =
        ctx.createDeviceProtectedStorageContext().getSharedPreferences("azul", Context.MODE_PRIVATE)

    private fun hash(sal: String, senha: String): String =
        MessageDigest.getInstance("SHA-256").digest((sal + senha).toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun confere(ctx: Context, tentativa: String): Boolean {
        val p = prefs(ctx)
        val sal = p.getString("sal", null) ?: return tentativa == PADRAO
        return MessageDigest.isEqual(hash(sal, tentativa).toByteArray(), (p.getString("hash", "") ?: "").toByteArray())
    }

    fun trocar(ctx: Context, nova: String) {
        val b = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val sal = b.joinToString("") { "%02x".format(it) }
        prefs(ctx).edit().putString("sal", sal).putString("hash", hash(sal, nova)).apply()
    }

    fun ehPadrao(ctx: Context) = prefs(ctx).getString("sal", null) == null
}
