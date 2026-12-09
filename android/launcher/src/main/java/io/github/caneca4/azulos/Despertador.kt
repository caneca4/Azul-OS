package io.github.caneca4.azulos

import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Alarmes e temporizador do Relógio do Azul OS (AlarmManager: tocam com a tela apagada e o app fechado). */
object Despertador {
    const val CANAL = "alarmes"
    const val ID_TEMPORIZADOR = 9999
    private const val NOTIFICACAO = 2010

    class Alarme(val id: Int, var hora: Int, var minuto: Int, var ativo: Boolean = true, var diario: Boolean = false) {
        fun json() = JSONObject().put("id", id).put("h", hora).put("m", minuto).put("ativo", ativo).put("diario", diario)
        val texto get() = "%02d:%02d".format(hora, minuto)

        /** Próximo horário (hoje, se ainda não passou; senão amanhã). */
        fun proximo(agora: Long = System.currentTimeMillis()): Long = Calendar.getInstance().run {
            timeInMillis = agora
            set(Calendar.HOUR_OF_DAY, hora); set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= agora) add(Calendar.DAY_OF_YEAR, 1)
            timeInMillis
        }
    }

    private fun prefs(ctx: Context) = Senha.prefs(ctx)

    fun lista(ctx: Context): MutableList<Alarme> {
        val a = JSONArray(prefs(ctx).getString("alarmes", "[]"))
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Alarme(o.getInt("id"), o.getInt("h"), o.getInt("m"), o.optBoolean("ativo", true), o.optBoolean("diario"))
        }.sortedBy { it.hora * 60 + it.minuto }.toMutableList()
    }

    fun salvar(ctx: Context, l: List<Alarme>) {
        prefs(ctx).edit().putString("alarmes", JSONArray().apply { l.forEach { put(it.json()) } }.toString()).apply()
        agendarTodos(ctx)
    }

    fun novoId(ctx: Context) = (lista(ctx).maxOfOrNull { it.id } ?: 0) + 1

    private fun disparo(ctx: Context, id: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, id, Intent(ctx, DisparoAlarme::class.java).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun programar(ctx: Context, id: Int, quando: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val abrir = PendingIntent.getActivity(ctx, 0, Intent(ctx, RelogioActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val pi = disparo(ctx, id)
        // setAlarmClock: horário exato, acorda o celular e mostra o ícone de alarme na barra
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(quando, abrir), pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi)
        }
    }

    private fun cancelar(ctx: Context, id: Int) {
        ctx.getSystemService(AlarmManager::class.java).cancel(disparo(ctx, id))
    }

    /** Reagenda todos os alarmes ligados e o temporizador (depois de ligar o celular, atualizar, mudar a hora). */
    fun agendarTodos(ctx: Context) {
        val agora = System.currentTimeMillis()
        val l = lista(ctx)
        for (a in l) if (a.ativo) programar(ctx, a.id, a.proximo(agora)) else cancelar(ctx, a.id)
        val fim = fimTemporizador(ctx)
        if (fim > agora) programar(ctx, ID_TEMPORIZADOR, fim)
    }

    fun remover(ctx: Context, id: Int) {
        cancelar(ctx, id)
        salvar(ctx, lista(ctx).filter { it.id != id })
    }

    // ------------------------------------------------------------ temporizador
    fun fimTemporizador(ctx: Context) = prefs(ctx).getLong("temporizador_fim", 0)

    fun iniciarTemporizador(ctx: Context, duracaoMs: Long) {
        val fim = System.currentTimeMillis() + duracaoMs
        prefs(ctx).edit().putLong("temporizador_fim", fim).apply()
        programar(ctx, ID_TEMPORIZADOR, fim)
    }

    fun cancelarTemporizador(ctx: Context) {
        prefs(ctx).edit().remove("temporizador_fim").apply()
        cancelar(ctx, ID_TEMPORIZADOR)
    }

    fun soneca(ctx: Context, minutos: Int) {
        // soneca usa o mesmo caminho do temporizador, com o rótulo de alarme
        prefs(ctx).edit().putLong("temporizador_fim", System.currentTimeMillis() + minutos * 60_000L)
            .putBoolean("soneca", true).apply()
        programar(ctx, ID_TEMPORIZADOR, fimTemporizador(ctx))
    }

    // ------------------------------------------------------------ tocar
    fun canal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CANAL) == null) {
            nm.createNotificationChannel(NotificationChannel(CANAL, "Alarmes e temporizador",
                NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null); enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            })
        }
    }

    /** Chega a hora: atualiza a lista e abre a tela que toca. */
    fun disparar(ctx: Context, id: Int) {
        val titulo: String
        if (id == ID_TEMPORIZADOR) {
            val soneca = prefs(ctx).getBoolean("soneca", false)
            prefs(ctx).edit().remove("temporizador_fim").remove("soneca").apply()
            titulo = if (soneca) "Alarme" else "Temporizador"
        } else {
            val l = lista(ctx)
            val a = l.firstOrNull { it.id == id } ?: return
            if (!a.ativo) return
            if (!a.diario) a.ativo = false
            salvar(ctx, l) // reagenda o próximo, se for diário
            titulo = "Alarme ${a.texto}"
        }
        val tela = Intent(ctx, TocandoActivity::class.java).putExtra("titulo", titulo)
            .putExtra("alarme", id != ID_TEMPORIZADOR || titulo == "Alarme")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val pi = PendingIntent.getActivity(ctx, 1, tela, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        canal(ctx)
        val n = Notification.Builder(ctx, CANAL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titulo)
            .setContentText("Toque para parar")
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        try { ctx.getSystemService(NotificationManager::class.java).notify(NOTIFICACAO, n) } catch (e: Exception) { }
        // O Azul OS é Device Owner e tela inicial: pode abrir a tela mesmo em segundo plano
        try { ctx.startActivity(tela) } catch (e: Exception) { }
    }

    fun limparNotificacao(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(NOTIFICACAO)
    }
}

class DisparoAlarme : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Despertador.disparar(context, intent.getIntExtra("id", -1))
    }
}

/** Tela do alarme tocando: aparece por cima da tela de bloqueio, toca o som de alarme e vibra. */
class TocandoActivity : Activity() {
    private var toque: Ringtone? = null
    private var vibrador: Vibrator? = null
    private val h = Handler(Looper.getMainLooper())

    private fun dp(v: Number) = Estilo.dp(this, v)

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val titulo = intent.getStringExtra("titulo") ?: "Alarme"
        val ehAlarme = intent.getBooleanExtra("alarme", true)
        val raiz = FrameLayout(this)
        raiz.addView(ImageView(this).apply {
            setImageResource(R.drawable.papel_de_parede); scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        col.addView(ImageView(this).apply { setImageResource(R.drawable.ic_relogio) },
            LinearLayout.LayoutParams(dp(96), dp(96)))
        col.addView(TextView(this).apply {
            text = titulo; textSize = 24f; gravity = Gravity.CENTER; Estilo.rotulo(this); setPadding(0, dp(18), 0, 0)
        })
        col.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"; textSize = 72f; gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL); Estilo.rotulo(this)
        })
        col.addView(Estilo.botaoLadrilho(this, "Parar", 0xFFFF7A6B.toInt(), 0xFFD11F3C.toInt()) { parar() },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(64)).apply { topMargin = dp(36) })
        if (ehAlarme) col.addView(Estilo.botaoLadrilho(this, "Soneca (10 min)", 0xFF8BC7FF.toInt(), 0xFF0A5FC8.toInt()) {
            Despertador.soneca(this, 10); parar()
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(14) })
        raiz.addView(col, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(raiz)
        tocar()
        h.postDelayed({ parar() }, 5 * 60 * 1000L) // para sozinho depois de 5 minutos
    }

    private fun tocar() {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        toque = uri?.let { RingtoneManager.getRingtone(this, it) }?.apply {
            audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            if (Build.VERSION.SDK_INT >= 28) isLooping = true
            try { play() } catch (e: Exception) { }
        }
        vibrador = getSystemService(Vibrator::class.java)?.apply {
            if (hasVibrator()) vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0))
        }
    }

    private fun parar() {
        h.removeCallbacksAndMessages(null)
        toque?.stop(); toque = null
        vibrador?.cancel(); vibrador = null
        Despertador.limparNotificacao(this)
        finish()
    }

    override fun onDestroy() {
        toque?.stop(); vibrador?.cancel()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { parar() }

}
