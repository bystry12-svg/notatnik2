package pl.notatnik

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.*

class InfoWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val fmt = SimpleDateFormat("d.MM HH:mm", Locale("pl"))
        val next = Store.load(c, "events")
            .filter { it.getLong("time") > System.currentTimeMillis() }
            .sortedBy { it.getLong("time") }.take(3)
        val toBuy = Store.load(c, "shopping").filter { !it.optBoolean("done") }
        val text = buildString {
            append("NADCHODZĄCE\n")
            if (next.isEmpty()) append("Brak przypomnień\n")
            next.forEach { append("⏰ ${fmt.format(Date(it.getLong("time")))}  ${it.getString("title")}\n") }
            append("\nDO KUPIENIA: ${toBuy.size}\n")
            append(toBuy.take(4).joinToString(", ") { it.getString("title") })
        }
        val v = RemoteViews(c.packageName, R.layout.widget)
        v.setTextViewText(R.id.text, text)
        v.setOnClickPendingIntent(R.id.text, PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        m.updateAppWidget(ids, v)
    }

    companion object {
        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, InfoWidget::class.java))
            if (ids.isNotEmpty()) InfoWidget().onUpdate(c, m, ids)
        }
    }
}
