package com.techdoseeg.widgets

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class City(val ar: String, val en: String, val lat: Double, val lon: Double)

val CITIES = listOf(
    City("القاهرة", "Cairo", 30.04, 31.24), City("الإسكندرية", "Alexandria", 31.20, 29.92), City("الجيزة", "Giza", 30.01, 31.21),
    City("المنصورة", "Mansoura", 31.04, 31.38), City("طنطا", "Tanta", 30.79, 31.00), City("الزقازيق", "Zagazig", 30.59, 31.50),
    City("بورسعيد", "Port Said", 31.27, 32.30), City("السويس", "Suez", 29.97, 32.53), City("أسيوط", "Assiut", 27.18, 31.18),
    City("الأقصر", "Luxor", 25.69, 32.64), City("أسوان", "Aswan", 24.09, 32.90), City("الغردقة", "Hurghada", 27.26, 33.81)
)

data class Day(val date: Date, val min: Int, val max: Int, val symbol: String)
data class Now(val temp: Int, val humidity: Int, val wind: Int, val pressure: Int, val symbol: String, val days: List<Day>)

/** MET Norway forecast, cached for half an hour. */
object Weather {
    private fun prefs(c: Context) = c.getSharedPreferences("weather", Context.MODE_PRIVATE)
    fun city(c: Context) = prefs(c).getInt("city", 0)
    fun setCity(c: Context, i: Int) = prefs(c).edit().putInt("city", i).remove("json").apply()

    /** Blocking. Returns true when new data was stored. */
    fun fetch(c: Context, force: Boolean = false): Boolean {
        val p = prefs(c)
        if (!force && p.contains("json") && System.currentTimeMillis() - p.getLong("at", 0) < 30 * 60_000) return false
        val index = city(c)
        val city = CITIES[index]
        return runCatching {
            val url = URL("https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=${city.lat}&lon=${city.lon}")
            val link = url.openConnection() as HttpURLConnection
            link.connectTimeout = 4000
            link.readTimeout = 4000
            link.setRequestProperty("User-Agent", "TDWidgets/2.0 github.com/abdallahashraf412/TechDose")
            val json = link.inputStream.bufferedReader().use { it.readText() }
            if (index != city(c)) return false
            p.edit().putString("json", json).putLong("at", System.currentTimeMillis()).apply()
        }.isSuccess
    }

    fun read(c: Context): Now? = runCatching {
        val series = JSONObject(prefs(c).getString("json", null)!!).getJSONObject("properties").getJSONArray("timeseries")
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
        val points = (0 until series.length()).map { series.getJSONObject(it) }.map { parser.parse(it.getString("time"))!! to it.getJSONObject("data") }
        fun symbolOf(d: JSONObject) = listOf("next_1_hours", "next_6_hours", "next_12_hours")
            .firstNotNullOfOrNull { d.optJSONObject(it)?.optJSONObject("summary")?.optString("symbol_code") } ?: ""
        fun temp(d: JSONObject) = d.getJSONObject("instant").getJSONObject("details").getDouble("air_temperature")
        val hourAgo = System.currentTimeMillis() - 3_600_000
        val current = points.first { it.first.time >= hourAgo }
        val details = current.second.getJSONObject("instant").getJSONObject("details")
        val today = dayKey.format(Date())
        val days = points.filter { dayKey.format(it.first) >= today }.groupBy { dayKey.format(it.first) }.values.take(3).map { list ->
            val temps = list.map { temp(it.second) }
            val noon = list.minByOrNull { Math.abs(SimpleDateFormat("H", Locale.US).format(it.first).toInt() - 12) }!!
            Day(list.first().first, temps.min().roundToInt(), temps.max().roundToInt(), symbolOf(noon.second))
        }
        Now(
            temp(current.second).roundToInt(), details.getDouble("relative_humidity").roundToInt(),
            (details.getDouble("wind_speed") * 3.6).roundToInt(), details.getDouble("air_pressure_at_sea_level").roundToInt(),
            symbolOf(current.second), days
        )
    }.getOrNull()
}

fun describe(symbol: String, arabic: Boolean): String {
    val s = symbol.substringBefore('_')
    val (ar, en) = when {
        s.contains("thunder") -> "رعد" to "Thunder"
        s.contains("snow") || s.contains("sleet") -> "تلج" to "Snow"
        s.contains("rain") -> "مطر" to "Rain"
        s == "fog" -> "شبورة" to "Fog"
        s == "cloudy" -> "غيوم" to "Cloudy"
        s == "partlycloudy" || s == "fair" -> "غيوم خفيفة" to "Partly cloudy"
        s == "clearsky" -> "صافي" to "Clear"
        else -> "" to ""
    }
    return if (arabic) ar else en
}
