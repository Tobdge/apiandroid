package com.example.ej26apis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ej26apis.ui.theme.Ej26APISTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class City(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class WeatherInfo(
    val cityName: String,
    val temperature: Double,
    val apparentTemperature: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherCode: Int,
    val description: String,
    val time: String
)

data class WeatherUiState(
    val isLoading: Boolean = false,
    val weather: WeatherInfo? = null,
    val errorMessage: String? = null
)

private val cities = listOf(
    City("Tuxtla Gutierrez", 16.7569, -93.1292),
    City("Ciudad de Mexico", 19.4326, -99.1332),
    City("Monterrey", 25.6866, -100.3161),
    City("Guadalajara", 20.6597, -103.3496)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Ej26APISTheme {
                WeatherApp()
            }
        }
    }
}

@Composable
fun WeatherApp() {
    var selectedCity by remember { mutableStateOf(cities.first()) }
    var uiState by remember { mutableStateOf(WeatherUiState()) }
    val coroutineScope = rememberCoroutineScope()

    fun loadWeather(city: City) {
        uiState = WeatherUiState(isLoading = true)
        coroutineScope.launch {
            uiState = try {
                WeatherUiState(weather = fetchWeather(city))
            } catch (exception: Exception) {
                WeatherUiState(errorMessage = "No se pudo consultar el clima. Revisa tu conexi\u00f3n e intenta de nuevo.")
            }
        }
    }

    LaunchedEffect(Unit) {
        loadWeather(selectedCity)
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFEAF6FF),
                            Color(0xFFF8FBFF),
                            Color(0xFFEAF3EA)
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Header()
                CitySelector(
                    selectedCity = selectedCity,
                    onCitySelected = { city ->
                        selectedCity = city
                        loadWeather(city)
                    }
                )
                Button(
                    onClick = { loadWeather(selectedCity) },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Consultar clima")
                }
                WeatherContent(uiState = uiState)
            }
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Clima F\u00e1cil",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF123047)
        )
        Text(
            text = "Consulta el clima actual usando datos de Open-Meteo.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF415466)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CitySelector(
    selectedCity: City,
    onCitySelected: (City) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedCity.name,
            onValueChange = {},
            readOnly = true,
            label = { Text("Ciudad") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            cities.forEach { city ->
                DropdownMenuItem(
                    text = { Text(city.name) },
                    onClick = {
                        expanded = false
                        onCitySelected(city)
                    }
                )
            }
        }
    }
}

@Composable
private fun WeatherContent(uiState: WeatherUiState) {
    when {
        uiState.isLoading -> LoadingCard()
        uiState.errorMessage != null -> MessageCard(
            title = "Ocurri\u00f3 un problema",
            message = uiState.errorMessage
        )
        uiState.weather != null -> WeatherCard(weather = uiState.weather)
        else -> MessageCard(
            title = "Sin datos",
            message = "Selecciona una ciudad y presiona consultar."
        )
    }
}

@Composable
private fun LoadingCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp))
            Text(
                text = "Consultando Open-Meteo...",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun MessageCard(title: String, message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF123047)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF415466)
            )
        }
    }
}

@Composable
private fun WeatherCard(weather: WeatherInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = weather.cityName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF123047)
                )
                Text(
                    text = "${weather.description} · Datos de Open-Meteo",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF415466)
                )
            }
            Text(
                text = "${weather.temperature.formatOneDecimal()}°C",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F6B8C)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WeatherRow(label = "Sensaci\u00f3n t\u00e9rmica", value = "${weather.apparentTemperature.formatOneDecimal()}\u00b0C")
                WeatherRow(label = "Humedad", value = "${weather.humidity}%")
                WeatherRow(label = "Viento", value = "${weather.windSpeed.formatOneDecimal()} km/h")
                WeatherRow(label = "Codigo WMO", value = weather.weatherCode.toString())
                WeatherRow(label = "Actualizado", value = weather.time)
            }
        }
    }
}

@Composable
private fun WeatherRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5A6A78)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF123047)
        )
    }
}

suspend fun fetchWeather(city: City): WeatherInfo = withContext(Dispatchers.IO) {
    val query = listOf(
        "latitude=${city.latitude}",
        "longitude=${city.longitude}",
        "current=${encode("temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")}",
        "timezone=${encode("America/Mexico_City")}",
        "wind_speed_unit=kmh"
    ).joinToString("&")
    val url = URL("https://api.open-meteo.com/v1/forecast?$query")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8000
        readTimeout = 8000
    }

    try {
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException("Respuesta HTTP ${connection.responseCode}")
        }

        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val current = JSONObject(response).getJSONObject("current")
        val code = current.getInt("weather_code")

        WeatherInfo(
            cityName = city.name,
            temperature = current.getDouble("temperature_2m"),
            apparentTemperature = current.getDouble("apparent_temperature"),
            humidity = current.getInt("relative_humidity_2m"),
            windSpeed = current.getDouble("wind_speed_10m"),
            weatherCode = code,
            description = weatherCodeDescription(code),
            time = current.getString("time")
        )
    } finally {
        connection.disconnect()
    }
}

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun weatherCodeDescription(code: Int): String {
    return when (code) {
        0 -> "Despejado"
        1, 2 -> "Principalmente despejado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
        71, 73, 75, 77, 85, 86 -> "Nieve"
        95, 96, 99 -> "Tormenta"
        else -> "Clima no clasificado"
    }
}

private fun Double.formatOneDecimal(): String = String.format("%.1f", this)

@Preview(showBackground = true)
@Composable
fun WeatherAppPreview() {
    Ej26APISTheme {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Header()
                Spacer(modifier = Modifier.height(18.dp))
                WeatherCard(
                    weather = WeatherInfo(
                        cityName = "Tuxtla Gutierrez",
                        temperature = 29.8,
                        apparentTemperature = 32.2,
                        humidity = 59,
                        windSpeed = 13.1,
                        weatherCode = 1,
                        description = "Principalmente despejado",
                        time = "2026-05-04T12:00"
                    )
                )
            }
        }
    }
}
