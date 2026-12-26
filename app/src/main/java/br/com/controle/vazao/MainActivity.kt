package br.com.controle.vazao

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SHEETS_URL = "https://script.google.com/macros/s/AKfycbxT22TxDM2kA8AZni6NaIqqCrC9gU5Duk_fpYngKeYIZb4Mpf9RW4Aq2sM3SwKo16uM4A/exec"

private data class Meter(val name: String, val previous: String = "0,00", val current: String = "", val previousDate: String = "—")
private data class Panel(val title: String, val sheet: String, val subtitle: String, val color: Color, val meters: List<String>)

private val panels = listOf(
    Panel("Alta Vazão", "Alta Vazão", "B-14", Color(0xFF079B43), listOf("B-14")),
    Panel("Moto-bomba 1", "Moto-bomba 1", "Bombas 15 e 16", Color(0xFF0875D1), listOf("B-15-1", "B-15-2", "B-16-1", "B-16-2")),
    Panel("Moto-bomba 2", "Moto-bomba 2", "Bombas 17 e 18", Color(0xFFF47700), listOf("B-17-1", "B-17-2", "B-18-1", "B-18-2")),
    Panel("Média Vazão", "Media Vazão", "B-86", Color(0xFF673AB7), listOf("B-86-1", "B-86-2"))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { VazaoApp(this) } }
    }
}

@Composable
private fun VazaoApp(context: Context) {
    var selected by remember { mutableStateOf<Int?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf("Conectando ao Google Sheets…") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("controle_vazao", Context.MODE_PRIVATE) }
    val history = remember { mutableStateListOf<JSONObject>().also { list ->
        runCatching {
            val arr = JSONArray(prefs.getString("history", "[]") ?: "[]")
            for (i in 0 until arr.length()) list.add(arr.getJSONObject(i))
        }
    } }
    LaunchedEffect(Unit) {
        runCatching {
            val remote = withContext(Dispatchers.IO) { readSheets() }
            history.clear()
            history.addAll(remote)
            prefs.edit().putString("history", JSONArray(history).toString()).apply()
            syncMessage = "Google Sheets conectado"
        }.onFailure { syncMessage = "Sem conexão com a planilha: ${it.message ?: "verifique a internet"}" }
    }
    val panel = selected?.let { panels[it] }

    Surface(color = Color(0xFFEAF3FC), modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (panel == null) {
            Column(
                Modifier.fillMaxSize().background(Color(0xFFEAF3FC)).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    Modifier.fillMaxWidth().background(Color(0xFF064B98), RoundedCornerShape(22.dp)).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("💧", fontSize = 38.sp)
                    Text("Registradoras", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Selecione um painel", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF12345A))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(0, 1).forEach { index ->
                        val item = panels[index]
                        Card(
                            onClick = { selected = index },
                            colors = CardDefaults.cardColors(containerColor = homeCardColor(index)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f).height(154.dp)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                PanelIllustrationIcon(item.title, Color(0xFF064B98), Modifier.size(62.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(item.title, color = Color(0xFF082B55), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Text(item.subtitle, color = Color(0xFF23496F), fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(2, 3).forEach { index ->
                        val item = panels[index]
                        Card(
                            onClick = { selected = index },
                            colors = CardDefaults.cardColors(containerColor = item.color),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f).height(154.dp)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                PanelIllustrationIcon(item.title, Color(0xFF064B98), Modifier.size(62.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(item.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Text(item.subtitle, color = Color.White.copy(alpha = .95f), fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(syncMessage, color = Color(0xFF365A80), fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            PanelScreen(
                panel = panel, history = history, saving = saving,
                onBack = { selected = null },
                onSave = { date, values ->
                    scope.launch {
                        saving = true
                        runCatching {
                            withContext(Dispatchers.IO) { saveToSheets(panel.title, date, values) }
                            val record = JSONObject().put("panel", panel.title).put("date", date).put("values", JSONObject(values))
                            history.add(0, record)
                            prefs.edit().putString("history", JSONArray(history).toString()).apply()
                            syncMessage = "Leitura salva na aba ${panel.sheet}"
                        }.onFailure { syncMessage = "Falha ao salvar: ${it.message ?: "verifique a conexão"}" }
                        saving = false
                    }
                },
                onHistory = { showHistory = true }
            )
        }
    }

    if (showHistory && panel != null) {
        AlertDialog(onDismissRequest = { showHistory = false }, title = { Text("Histórico — ${panel.title}") },
            text = {
                val records = history.filter { it.optString("panel") == panel.title }
                if (records.isEmpty()) Text("Nenhuma leitura encontrada na planilha.")
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(records) { record ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(displaySheetDate(record.optString("date")), fontWeight = FontWeight.Bold, color = panel.color)
                            val values = record.optJSONObject("values")
                            panel.meters.forEach { meter -> Text("$meter  •  ${values?.optString(meter, "") ?: ""}") }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Fechar") } })
    }
    if (showSettings) {
        AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("Conexão") },
            text = { Text(syncMessage) },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    syncMessage = "Atualizando…"
                    runCatching {
                        val remote = withContext(Dispatchers.IO) { readSheets() }
                        history.clear(); history.addAll(remote)
                        prefs.edit().putString("history", JSONArray(history).toString()).apply()
                        syncMessage = "Google Sheets conectado"
                    }.onFailure { syncMessage = "Falha na conexão: ${it.message}" }
                    showSettings = false
                }
            }) { Text("Sincronizar") } })
    }
}

@Composable
private fun PanelScreen(
    panel: Panel, history: List<JSONObject>, saving: Boolean,
    onBack: () -> Unit, onSave: (String, Map<String, String>) -> Unit, onHistory: () -> Unit
) {
    val latestByMeter = remember(history.size, panel) {
        panel.meters.associateWith { meter ->
            history.firstOrNull { it.optString("panel") == panel.title && it.optJSONObject("values")?.has(meter) == true }
        }
    }
    val meters = remember(panel, history.size) {
        panel.meters.map { name ->
            val record = latestByMeter[name]
            Meter(name, record?.optJSONObject("values")?.optString(name, "0,00") ?: "0,00", "",
                record?.optString("date", "—")?.let { displaySheetDate(it) } ?: "—")
        }.toMutableStateList()
    }
    var currentDate by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())) }
    val total = meters.sumOf { (parseNumber(it.current) ?: parseNumber(it.previous) ?: 0.0) - (parseNumber(it.previous) ?: 0.0) }
    val fmt = remember { java.text.DecimalFormat("#,##0.00", java.text.DecimalFormatSymbols(Locale("pt", "BR"))) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color(0xFF064B98)) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(panel.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = panel.color,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(panel.subtitle, color = Color.DarkGray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            IconButton(onClick = onHistory) { Icon(Icons.Default.History, "Histórico", tint = panel.color) }
        }
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = panelTint(panel)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                PanelIllustrationIcon(panel.title, Color(0xFF064B98), Modifier.size(62.dp))
                Spacer(Modifier.width(14.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(panel.title, color = Color(0xFF082B55), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(panel.subtitle, color = Color(0xFF23496F), fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = panelTint(panel)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Data anterior: ${meters.map { it.previousDate }.filter { it != "—" }.maxOrNull() ?: "—"}",
                    fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currentDate, onValueChange = { currentDate = it },
                    label = { Text("Data atual") }, placeholder = { Text("dd/mm/aaaa") },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp), singleLine = true
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (panel.title == "Moto-bomba 1" || panel.title == "Moto-bomba 2") {
                items(meters.chunked(2)) { pair ->
                    Card(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                        colors = CardDefaults.cardColors(containerColor = panelTint(panel)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val pumpNumber = pair.firstOrNull()?.name?.substringAfter("-")?.substringBefore("-") ?: ""
                            Text("Bomba $pumpNumber", color = panel.color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { meter ->
                                    MeterEntryCard(
                                        meter = meter,
                                        panel = panel,
                                        fmt = fmt,
                                        modifier = Modifier.weight(1f),
                                        onCurrentChange = { updated -> 
                                            val index = meters.indexOfFirst { it.name == meter.name }
                                            if (index >= 0) meters[index] = meters[index].copy(current = updated)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(meters) { meter ->
                    MeterEntryCard(
                        meter = meter,
                        panel = panel,
                        fmt = fmt,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                        onCurrentChange = { updated ->
                            val index = meters.indexOfFirst { it.name == meter.name }
                            if (index >= 0) meters[index] = meters[index].copy(current = updated)
                        }
                    )
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = panel.color.copy(alpha = .16f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOTAL FILTRADO", fontWeight = FontWeight.Bold, color = Color(0xFF12345A))
                Text(fmt.format(total), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF071B35))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val values = meters.associate { it.name to it.current }
                    onSave(currentDate, values)
                },
                enabled = !saving && meters.all { it.current.isNotBlank() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF079B43))
            ) {
                Icon(Icons.Default.Save, null); Spacer(Modifier.width(5.dp))
                Text(if (saving) "Salvando…" else "Salvar leitura")
            }
            OutlinedButton(onClick = onHistory, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Search, null); Spacer(Modifier.width(5.dp)); Text("Consultar")
            }
        }
        TextButton(
            onClick = { meters.indices.forEach { i -> meters[i] = meters[i].copy(current = "") } },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Limpar campos") }
    }
}


@Composable
private fun PanelIllustrationIcon(title: String, tint: Color, modifier: Modifier = Modifier) {
    when (title) {
        "Alta Vazão" -> Icon(Icons.Filled.Speed, contentDescription = "Medidor de vazão", tint = tint, modifier = modifier)
        "Moto-bomba 1", "Moto-bomba 2" -> PumpIllustration(tint, modifier)
        else -> Icon(Icons.Filled.WaterDrop, contentDescription = "Gota de água", tint = tint, modifier = modifier)
    }
}

@Composable
private fun PumpIllustration(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 70f
        fun p(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * sx, y * sy)
        val stroke = 4f * ((sx + sy) / 2f)
        val bodyTop = 25f * sy
        val bodyHeight = 25f * sy

        // Motor elétrico horizontal, com aletas e tampa traseira
        drawRoundRect(tint, p(8f, 25f), androidx.compose.ui.geometry.Size(42f * sx, bodyHeight),
            androidx.compose.ui.geometry.CornerRadius(7f * sx, 7f * sy))
        drawCircle(tint, 7f * sx, p(10f, 37.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        for (x in listOf(22f, 29f, 36f, 43f)) {
            drawLine(tint, p(x, 27f), p(x, 48f), strokeWidth = stroke * .65f)
        }
        // Acoplamento e corpo da bomba centrífuga
        drawRoundRect(tint, p(50f, 31f), androidx.compose.ui.geometry.Size(10f * sx, 13f * sy),
            androidx.compose.ui.geometry.CornerRadius(2f * sx, 2f * sy))
        drawCircle(tint, 15f * sx, p(73f, 37.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawCircle(tint, 5f * sx, p(73f, 37.5f))
        // Boca de sucção, descarga e base de fixação
        drawLine(tint, p(73f, 22f), p(73f, 10f), strokeWidth = stroke)
        drawLine(tint, p(73f, 10f), p(88f, 10f), strokeWidth = stroke)
        drawLine(tint, p(88f, 10f), p(88f, 17f), strokeWidth = stroke)
        drawLine(tint, p(73f, 53f), p(73f, 60f), strokeWidth = stroke)
        drawLine(tint, p(8f, 55f), p(88f, 55f), strokeWidth = stroke)
        drawLine(tint, p(17f, 50f), p(17f, 55f), strokeWidth = stroke)
        drawLine(tint, p(63f, 50f), p(63f, 55f), strokeWidth = stroke)
        drawLine(tint, p(84f, 50f), p(84f, 55f), strokeWidth = stroke)
    }
}

@Composable
private fun MeterEntryCard(
    meter: Meter,
    panel: Panel,
    fmt: java.text.DecimalFormat,
    modifier: Modifier = Modifier,
    onCurrentChange: (String) -> Unit
) {
    val diff = (parseNumber(meter.current) ?: parseNumber(meter.previous) ?: 0.0) -
        (parseNumber(meter.previous) ?: 0.0)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .78f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(meter.name, color = panel.color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Última: ${meter.previous}", fontSize = 11.sp, color = Color.DarkGray)
            OutlinedTextField(
                value = meter.current,
                onValueChange = onCurrentChange,
                label = { Text("Atual") },
                placeholder = { Text("Leitura") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Text("Dif.: ${fmt.format(diff)}", color = panel.color, fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp)
        }
    }
}

private fun normalizeSheetLabel(value: String): String =
    java.text.Normalizer.normalize(value.trim(), java.text.Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace("[^A-Za-z0-9]+".toRegex(), "")
        .lowercase(Locale.ROOT)

private fun displaySheetDate(value: String): String {
    val formats = listOf("dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
    for (pattern in formats) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale("pt", "BR")).apply { isLenient = false }.parse(value.trim())
        }.getOrNull()
        if (parsed != null) {
            return SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(parsed)
        }
    }
    return value
}

private fun parseSheetDate(value: String): Long {
    val formats = listOf("dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
    for (pattern in formats) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale("pt", "BR")).apply { isLenient = false }.parse(value.trim())?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return 0L
}

private fun readSheets(): List<JSONObject> {
    val connection = (URL(SHEETS_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 20000
        readTimeout = 20000
        setRequestProperty("Accept", "application/json")
    }
    val responseCode = connection.responseCode
    val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
    val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
    connection.disconnect()
    check(responseCode in 200..299) { "Erro ao consultar planilha (HTTP $responseCode): $response" }

    val root = JSONObject(response)
    check(root.optBoolean("sucesso")) { root.optString("erro", "Resposta inválida da planilha") }
    val records = mutableListOf<JSONObject>()
    val tabs = root.optJSONArray("abas") ?: JSONArray()
    for (i in 0 until tabs.length()) {
        val tab = tabs.optJSONObject(i) ?: continue
        val sheetName = normalizeSheetLabel(tab.optString("nome"))
        val panel = panels.firstOrNull { normalizeSheetLabel(it.sheet) == sheetName } ?: continue
        val rows = tab.optJSONArray("dados") ?: continue
        if (rows.length() < 2) continue

        val headers = rows.optJSONArray(0) ?: continue
        val headerIndexes = (0 until headers.length()).associateBy { normalizeSheetLabel(headers.optString(it)) }
        val dateColumn = headerIndexes[normalizeSheetLabel("Data")] ?: 0
        val indexes = panel.meters.associateWith { meter ->
            headerIndexes[normalizeSheetLabel(meter)] ?: -1
        }

        for (r in 1 until rows.length()) {
            val row = rows.optJSONArray(r) ?: continue
            val date = row.optString(dateColumn).trim()
            if (date.isBlank()) continue
            val values = JSONObject()
            indexes.forEach { (meter, col) ->
                if (col >= 0 && col < row.length()) {
                    val raw = row.optString(col).trim()
                    if (raw.isNotBlank() && raw != "null") values.put(meter, raw)
                }
            }
            if (values.length() > 0) {
                records.add(JSONObject().put("panel", panel.title).put("date", date).put("values", values))
            }
        }
    }
    return records.sortedByDescending { parseSheetDate(it.optString("date")) }
}

private fun saveToSheets(panel: String, date: String, values: Map<String, String>) {
    val payload = JSONObject()
        .put("painel", panel)
        .put("data", date)
        .put("valores", JSONObject(values))

    val connection = (URL(SHEETS_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        doOutput = true
        connectTimeout = 30000
        readTimeout = 30000
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
        instanceFollowRedirects = true
    }

    connection.outputStream.use { output ->
        output.write(payload.toString().toByteArray(Charsets.UTF_8))
    }

    val responseCode = connection.responseCode
    val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
    val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
    connection.disconnect()

    val result = runCatching { JSONObject(response) }
        .getOrElse { throw IllegalStateException("Resposta inválida do Apps Script (HTTP $responseCode): $response") }

    check(result.optBoolean("sucesso")) {
        result.optString("erro", "Não foi possível salvar a leitura.")
    }
}

private fun panelTint(panel: Panel): Color = when (panel.title) {
    "Alta Vazão" -> Color(0xFFD7EAFE)
    "Moto-bomba 1" -> Color(0xFFCFF2D2)
    "Moto-bomba 2" -> Color(0xFFFFDDBA)
    else -> Color(0xFFE3D9FF)
}

private fun homeCardColor(index: Int): Color = when (index) {
    0 -> Color(0xFFD7EAFE)
    1 -> Color(0xFFCFF2D2)
    2 -> Color(0xFFFFDDBA)
    else -> Color(0xFFE3D9FF)
}

private fun parseNumber(value: String): Double? {
    val raw = value.trim().replace(" ", "")
    if (raw.isBlank()) return null
    val normalized = if (raw.contains(",")) raw.replace(".", "").replace(",", ".") else raw
    return normalized.toDoubleOrNull()
}
