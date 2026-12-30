package pl.notatnik

import android.Manifest
import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private var tab = 0
    private var day: Calendar = Calendar.getInstance()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val root = column().apply { setPadding(dp(12), dp(12), dp(12), dp(12)) }
        val tabs = LinearLayout(this)
        listOf("Notatki", "Zakupy", "Terminarz").forEachIndexed { i, name ->
            tabs.addView(button(name) { tab = i; render() }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        content = column()
        root.addView(tabs)
        root.addView(ScrollView(this).apply { addView(content) })
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        if (Build.VERSION.SDK_INT in 31..32 &&
            !getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
        }
    }

    override fun onResume() {
        super.onResume()
        Alarms.rescheduleAll(this)
        render()
    }

    private fun render() {
        content.removeAllViews()
        when (tab) { 0 -> notes(); 1 -> shopping(); else -> planner() }
    }

    private fun notes() {
        val list = Store.load(this, "notes")
        content.addView(button("+ Nowa notatka") { editNote(list, null) })
        list.forEach { n ->
            content.addView(row(n.getString("title"), { editNote(list, n) }) { remove("notes", list, n) })
        }
    }

    private fun editNote(list: MutableList<JSONObject>, note: JSONObject?) =
        ask("Notatka", note?.getString("title") ?: "", true) { text ->
            if (note == null) list.add(0, JSONObject().put("title", text)) else note.put("title", text)
            Store.save(this, "notes", list)
            render()
        }

    private fun shopping() {
        val list = Store.load(this, "shopping")
        content.addView(button("+ Dodaj produkt") {
            ask("Co kupić?") { list.add(JSONObject().put("title", it)); Store.save(this, "shopping", list); render() }
        })
        list.forEach { item ->
            val box = CheckBox(this).apply {
                text = item.getString("title")
                textSize = 18f
                isChecked = item.optBoolean("done")
                strike(isChecked)
                setOnCheckedChangeListener { _, checked ->
                    item.put("done", checked); strike(checked); Store.save(this@MainActivity, "shopping", list)
                }
            }
            val line = LinearLayout(this)
            line.addView(box, LinearLayout.LayoutParams(0, -2, 1f))
            line.addView(button("✕") { list.remove(item); Store.save(this, "shopping", list); render() })
            content.addView(line)
        }
    }

    private fun CheckBox.strike(on: Boolean) {
        paintFlags = if (on) paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        else paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        setTextColor(if (on) Color.GRAY else Color.BLACK)
    }

    private fun planner() {
        val list = Store.load(this, "events")
        val calendar = CalendarView(this).apply {
            firstDayOfWeek = Calendar.MONDAY
            date = day.timeInMillis
            setOnDateChangeListener { _, y, m, d -> day.set(y, m, d); render() }
        }
        content.addView(calendar)
        content.addView(button("+ Przypomnienie w wybranym dniu") { addEvent(list, false) })
        content.addView(button("+ Budzik codzienny") { addEvent(list, true) })
        val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val timeFmt = SimpleDateFormat("HH:mm", Locale("pl"))
        list.filter { it.optBoolean("daily") || dayFmt.format(Date(it.getLong("time"))) == dayFmt.format(day.time) }
            .sortedBy { timeFmt.format(Date(it.getLong("time"))) }
            .forEach { e ->
                val mark = if (e.optBoolean("daily")) "🔁 " else ""
                val label = "$mark${timeFmt.format(Date(e.getLong("time")))}  ${e.getString("title")}"
                content.addView(row(label, {}) { remove("events", list, e) })
            }
    }

    private fun addEvent(list: MutableList<JSONObject>, daily: Boolean) =
        ask(if (daily) "Nazwa budzika" else "O czym przypomnieć?") { title ->
            val now = Calendar.getInstance()
            TimePickerDialog(this, { _, h, min ->
                val t = (if (daily) Calendar.getInstance() else day.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, min)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                var time = t.timeInMillis
                if (daily) time = Alarms.nextDay(time)
                if (time <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Ten termin już minął", Toast.LENGTH_LONG).show()
                } else {
                    val e = JSONObject().put("id", (System.currentTimeMillis() % Int.MAX_VALUE).toInt())
                        .put("title", title).put("time", time).put("daily", daily)
                    list.add(e)
                    Store.save(this, "events", list)
                    Alarms.set(this, e)
                    render()
                }
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
        }

    private fun remove(key: String, list: MutableList<JSONObject>, item: JSONObject) {
        AlertDialog.Builder(this).setMessage("Usunąć?")
            .setPositiveButton("Usuń") { _, _ -> if (key == "events") Alarms.cancel(this, item); list.remove(item); Store.save(this, key, list); render() }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    private fun ask(title: String, initial: String = "", multi: Boolean = false, done: (String) -> Unit) {
        val input = EditText(this).apply {
            setText(initial)
            isSingleLine = !multi
            if (multi) minLines = 4
        }
        AlertDialog.Builder(this).setTitle(title).setView(input)
            .setPositiveButton("OK") { _, _ ->
                val s = input.text.toString().trim()
                if (s.isNotEmpty()) done(s)
            }
            .setNegativeButton("Anuluj", null).show()
    }

    private fun row(label: String, open: () -> Unit, delete: () -> Unit) = LinearLayout(this).apply {
        val text = TextView(context).apply {
            this.text = label; textSize = 18f; maxLines = 3
            setPadding(dp(8), dp(14), dp(8), dp(14))
            setOnClickListener { open() }
        }
        addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        addView(button("✕", delete))
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun button(label: String, click: () -> Unit) =
        Button(this).apply { text = label; isAllCaps = false; setOnClickListener { click() } }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
