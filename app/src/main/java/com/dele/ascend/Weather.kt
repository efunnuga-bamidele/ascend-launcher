package com.dele.ascend

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class Weather(val temp: Int, val high: Int, val low: Int, val label: String, val hours: List<Pair<String, Int>>)

/** Free weather from open-meteo.com (no account or key needed). */
object WeatherApi {
    // Change these three lines to move the weather widget to another town.
    const val PLACE = "Wallsend"
    private const val LAT = 54.99
    private const val LON = -1.53

    fun fetch(): Weather? = runCatching {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON" +
            "&current=temperature_2m,weather_code&hourly=temperature_2m" +
            "&daily=temperature_2m_max,temperature_2m_min&forecast_days=2&timezone=auto"
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        if (conn.responseCode != 200) return@runCatching null
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        // Hourly values start at midnight today, so the current hour is also the list position.
        val hours = runCatching {
            val start = cur.getString("time").substring(11, 13).toInt() + 1
            val temps = json.getJSONObject("hourly").getJSONArray("temperature_2m")
            (start until start + 5).map { i -> "%02d:00".format(i % 24) to temps.getDouble(i).roundToInt() }
        }.getOrDefault(emptyList())
        Weather(
            temp = cur.getDouble("temperature_2m").roundToInt(),
            high = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt(),
            low = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt(),
            label = describe(cur.getInt("weather_code")),
            hours = hours,
        )
    }.getOrNull()

    private fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        85, 86 -> "Snow showers"
        in 95..99 -> "Thunder"
        else -> "—"
    }
}

data class AgendaItem(val title: String, val time: String)

/** Reads the next events from the phone's own calendar (only after you allow it). */
object Agenda {
    fun allowed(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Returns null when calendar access has not been granted yet. */
    fun upcoming(ctx: Context): List<AgendaItem>? {
        if (!allowed(ctx)) return null
        return runCatching {
            val zone = ZoneId.systemDefault()
            val now = System.currentTimeMillis()
            val end = LocalDate.now().plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
                ContentUris.appendId(it, now); ContentUris.appendId(it, end)
            }.build()
            val cols = arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY)
            val out = mutableListOf<AgendaItem>()
            ctx.contentResolver.query(uri, cols, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { cur ->
                val today = LocalDate.now()
                while (cur.moveToNext() && out.size < 4) {
                    val title = cur.getString(0)?.takeIf { it.isNotBlank() } ?: "(no title)"
                    val begin = Instant.ofEpochMilli(cur.getLong(1)).atZone(zone)
                    val day = if (begin.toLocalDate() == today) "Today" else "Tomorrow"
                    val time = if (cur.getInt(2) == 1) "$day · all day" else "$day ${begin.format(DateTimeFormatter.ofPattern("HH:mm"))}"
                    out += AgendaItem(title, time)
                }
            }
            out.toList()
        }.getOrDefault(emptyList())
    }
}
