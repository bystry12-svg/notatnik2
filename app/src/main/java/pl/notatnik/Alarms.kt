package pl.notatnik

import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.media.RingtoneManager
import org.json.JSONObject
import java.util.Calendar

object Alarms {
    private fun pending(c: Context, e: JSONObject): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java).putExtra("id", e.getInt("id"))
        return PendingIntent.getBroadcast(c, e.getInt("id"), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun set(c: Context, e: JSONObject) {
        val am = c.getSystemService(AlarmManager::class.java)
        if (e.getLong("time") <= System.currentTimeMillis()) return
        if (android.os.Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) return
        val show = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(e.getLong("time"), show), pending(c, e))
    }

    fun cancel(c: Context, e: JSONObject) =
        c.getSystemService(AlarmManager::class.java).cancel(pending(c, e))

    /** Przesuwa codzienny budzik na najbliższy przyszły termin (uwzględnia zmianę czasu). */
    fun nextDay(time: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = time }
        while (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    fun rescheduleAll(c: Context) {
        val list = Store.load(c, "events")
        val now = System.currentTimeMillis()
        list.forEach { event ->
            // Nie przesuwaj przyszłego budzika przy każdym otwarciu aplikacji.
            // Termin codzienny zmieniaj tylko wtedy, gdy poprzedni już minął
            // (np. po wyłączeniu telefonu w czasie alarmu).
            if (event.optBoolean("daily") && event.getLong("time") <= now) {
                event.put("time", nextDay(event.getLong("time")))
            }
            set(c, event)
        }
        Store.save(c, "events", list)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val list = Store.load(c, "events")
        val e = list.find { it.getInt("id") == i.getIntExtra("id", -1) } ?: return
        val nm = c.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel("alarm", "Budzik i przypomnienia", NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        channel.enableVibration(true)
        nm.createNotificationChannel(channel)
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, "alarm")
            .setSmallIcon(R.drawable.icon)
            .setContentTitle(e.getString("title"))
            .setContentText("Przypomnienie – przesuń, aby wyłączyć")
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // dzwoni do wyłączenia
        nm.notify(e.getInt("id"), n)
        if (e.optBoolean("daily")) {
            e.put("time", Alarms.nextDay(e.getLong("time")))
            Alarms.set(c, e)
        }
        Store.save(c, "events", list)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Alarms.rescheduleAll(c)
}
