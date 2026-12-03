package com.prism.companion.live

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class WeatherNow(
    val city: String,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val condition: String,
    val humidity: Int,
    val windKph: Int
)

data class LiveMatch(
    val sport: String,
    val competition: String,
    val status: String,
    val home: String,
    val homeScore: String,
    val away: String,
    val awayScore: String
)

/** Public no-key feeds. No boAt credentials or private API tokens are reused. */
object PrismLiveData {
    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 9000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PRISM-Companion/1.0")
        }
        try {
            require(connection.responseCode in 200..299) { "Service returned HTTP ${connection.responseCode}" }
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally { connection.disconnect() }
    }

    suspend fun weather(cityInput: String): WeatherNow {
        val city = cityInput.trim()
        require(city.length >= 2) { "Enter a city name" }
        val encoded = URLEncoder.encode(city, "UTF-8")
        val geo = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
        val place = geo.optJSONArray("results")?.optJSONObject(0) ?: error("City not found")
        val lat = place.getDouble("latitude")
        val lon = place.getDouble("longitude")
        val displayCity = place.optString("name", city)
        val forecast = getJson("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto")
        val current = forecast.getJSONObject("current")
        val code = current.optInt("weather_code", -1)
        return WeatherNow(
            displayCity,
            current.optDouble("temperature_2m").toInt(),
            current.optDouble("apparent_temperature").toInt(),
            weatherLabel(code),
            current.optInt("relative_humidity_2m"),
            current.optDouble("wind_speed_10m").toInt()
        )
    }

    suspend fun scores(): List<LiveMatch> {
        val output = mutableListOf<LiveMatch>()
        // ESPN's public personalized header discovers active cricket series.
        runCatching {
            val header = getJson("https://site.api.espn.com/apis/personalized/v2/scoreboard/header?sport=cricket&region=in&tz=Asia%2FCalcutta")
            val leagues = header.optJSONArray("sports")?.optJSONObject(0)?.optJSONArray("leagues")
            if (leagues != null) {
                for (i in 0 until minOf(leagues.length(), 5)) {
                    val league = leagues.optJSONObject(i) ?: continue
                    val id = league.optString("id")
                    if (id.isBlank()) continue
                    val board = getJson("https://site.api.espn.com/apis/site/v2/sports/cricket/$id/scoreboard")
                    output += parseEvents(board, "Cricket", league.optString("name"))
                    if (output.size >= 5) break
                }
            }
        }
        // Soccer is also available through ESPN's public scoreboard surface.
        runCatching {
            val board = getJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard")
            output += parseEvents(board, "Football", "Premier League")
        }
        return output.distinctBy { it.sport + it.home + it.away }.take(8)
    }

    private fun parseEvents(board: JSONObject, sport: String, competitionFallback: String): List<LiveMatch> {
        val events = board.optJSONArray("events") ?: return emptyList()
        val result = mutableListOf<LiveMatch>()
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val competitions = event.optJSONArray("competitions")
            val competition = competitions?.optJSONObject(0)
            val competitors = competition?.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue
            val first = competitors.optJSONObject(0) ?: continue
            val second = competitors.optJSONObject(1) ?: continue
            val status = competition.optJSONObject("status")?.optJSONObject("type")?.optString("shortDetail")
                ?: event.optJSONObject("status")?.optJSONObject("type")?.optString("shortDetail")
                ?: "Scheduled"
            result += LiveMatch(
                sport,
                event.optString("name", competitionFallback),
                status.ifBlank { "Scheduled" },
                first.optJSONObject("team")?.optString("displayName", "Team 1") ?: "Team 1",
                first.optString("score", "—"),
                second.optJSONObject("team")?.optString("displayName", "Team 2") ?: "Team 2",
                second.optString("score", "—")
            )
        }
        return result
    }

    private fun weatherLabel(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Mostly clear"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Conditions unavailable"
    }
}
