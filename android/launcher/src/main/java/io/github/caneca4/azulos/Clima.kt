package io.github.caneca4.azulos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * Temperatura de agora na tela inicial, ao lado da data. Usa a Open-Meteo (serviço aberto, sem chave e
 * sem cadastro) com a localização aproximada do celular arredondada para ~10 km; sem localização, usa a
 * última conhecida ou o Rio de Janeiro. Atualiza no máximo a cada 30 minutos.
 */
object Clima {
    private const val TAG = "AzulOS"
    private const val INTERVALO = 30 * 60 * 1000L
    private const val RIO_LAT = -22.91
    private const val RIO_LON = -43.17
    private val rodando = AtomicBoolean(false)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("clima", Context.MODE_PRIVATE)

    /** Texto guardado (ex.: "  ·  ☀ 28°"), ou null se ainda não houver. */
    fun texto(ctx: Context): String? = prefs(ctx).getString("texto", null)

    fun atualizar(ctx: Context, pronto: (String?) -> Unit) {
        val app = ctx.applicationContext
        val p = prefs(app)
        if (System.currentTimeMillis() - p.getLong("quando", 0) < INTERVALO) { pronto(texto(app)); return }
        if (!rodando.compareAndSet(false, true)) return
        Thread {
            try {
                val (lat, lon) = local(app)
                val url = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=temperature_2m,weather_code,is_day",
                    lat, lon)
                val atual = JSONObject(Rede.texto(url)).getJSONObject("current")
                val graus = atual.getDouble("temperature_2m").roundToInt()
                val t = "  ·  ${simbolo(atual.optInt("weather_code"), atual.optInt("is_day", 1) == 1)} $graus°"
                p.edit().putString("texto", t).putLong("quando", System.currentTimeMillis()).apply()
                Handler(Looper.getMainLooper()).post { pronto(t) }
            } catch (e: Exception) {
                Log.w(TAG, "temperatura", e)
            } finally {
                rodando.set(false)
            }
        }.start()
    }

    /** Última localização conhecida (rede, GPS ou qualquer outra); senão a anterior; senão o Rio. */
    private fun local(ctx: Context): Pair<Double, Double> {
        val p = prefs(ctx)
        val permitido = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (permitido) try {
            val lm = ctx.getSystemService(LocationManager::class.java)
            val l = lm?.getProviders(true)?.mapNotNull { lm.getLastKnownLocation(it) }?.maxByOrNull { it.time }
            if (l != null) {
                p.edit().putFloat("lat", l.latitude.toFloat()).putFloat("lon", l.longitude.toFloat()).apply()
                return l.latitude to l.longitude
            }
        } catch (e: SecurityException) { }
        return if (p.contains("lat")) p.getFloat("lat", 0f).toDouble() to p.getFloat("lon", 0f).toDouble()
        else RIO_LAT to RIO_LON
    }

    /** Símbolo do tempo pelo código WMO da Open-Meteo. */
    private fun simbolo(c: Int, dia: Boolean) = when (c) {
        0 -> if (dia) "☀" else "☾"
        1, 2 -> if (dia) "⛅" else "☾"
        3 -> "☁"
        45, 48 -> "🌫"
        in 51..67, in 80..82 -> "🌧"
        in 71..77, 85, 86 -> "❄"
        in 95..99 -> "⛈"
        else -> "☁"
    }
}
