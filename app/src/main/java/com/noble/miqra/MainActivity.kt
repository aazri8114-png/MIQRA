package com.noble.miqra

import android.Manifest
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Forest = Color(0xFF123B2D)
private val Green = Color(0xFF1D6048)
private val Gold = Color(0xFFC6A45B)
private val Cream = Color(0xFFF6F2E8)
private val Ink = Color(0xFF17251F)

data class Surah(val number: Int, val name: String, val latin: String, val ayahCount: Int)
data class Ayah(val number: Int, val arabic: String, val translation: String, val audio: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MiqraApp() }
    }
}

@Composable
fun MiqraApp() {
    var tab by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Surah?>(null) }
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Forest, secondary = Gold, background = Cream, surface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Cream) {
            Column {
                if (selected != null) {
                    SurahReader(selected!!, onBack = { selected = null })
                } else {
                    when (tab) {
                        0 -> HomeScreen(onOpenQuran = { tab = 1 }, onTeacher = { tab = 3 })
                        1 -> QuranScreen(onSelect = { selected = it })
                        2 -> LearnScreen()
                        else -> TeacherScreen()
                    }
                    NavigationBar(containerColor = Color.White) {
                        val items = listOf("Beranda", "Al-Qur'an", "Belajar", "Guru AI")
                        val icons = listOf(Icons.Filled.Home, Icons.Filled.MenuBook, Icons.Filled.School, Icons.Filled.RecordVoiceOver)
                        items.forEachIndexed { i, label ->
                            NavigationBarItem(
                                selected = tab == i,
                                onClick = { tab = i },
                                icon = { Icon(icons[i], contentDescription = label) },
                                label = { Text(label, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Header(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().background(Forest).padding(horizontal = 20.dp, vertical = 22.dp)) {
        Text("MIQRA", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(7.dp))
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, color = Color(0xFFD6E2D9), fontSize = 13.sp)
    }
}

@Composable
fun HomeScreen(onOpenQuran: () -> Unit, onTeacher: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header("Assalamu'alaikum", "Mulai perjalanan tilawahmu hari ini.")
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = Color.White, fontSize = 25.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("Cahaya ilmu, indahnya tilawah.", color = Color(0xFFE4D5AF), fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onOpenQuran, colors = ButtonDefaults.buttonColors(containerColor = Gold)) {
                        Text("Mulai membaca", color = Forest, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("Belajar bersama MIQRA", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            HomeTile("Al-Qur'an lengkap", "114 surah • 30 juz • terjemahan Indonesia", Icons.Filled.MenuBook, onOpenQuran)
            HomeTile("Guru ngaji", "Latihan membaca dan ulangi bacaan", Icons.Filled.RecordVoiceOver, onTeacher)
            HomeTile("Belajar tajwid", "Kenali hukum bacaan Al-Qur'an", Icons.Filled.School) {}
            Text("Konten Al-Qur'an dimuat dari layanan daring. Pastikan bacaan dipelajari bersama guru yang kompeten.", color = Color.Gray, fontSize = 11.sp)
        }
    }
}

@Composable
fun HomeTile(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { action() }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(Cream, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Forest)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Ink)
                Text(desc, color = Color.Gray, fontSize = 12.sp)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = Gold)
        }
    }
}

@Composable
fun QuranScreen(onSelect: (Surah) -> Unit) {
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            surahs = fetchSurahs()
            error = null
        } catch (e: Exception) { error = "Gagal memuat data. Periksa koneksi internet lalu coba lagi." }
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        Header("Al-Qur'an", "114 surah • 30 juz")
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("Cari nama surah...") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            shape = RoundedCornerShape(14.dp), singleLine = true
        )
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Forest) }
            error != null -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error!!); Button(onClick = { loading = true; scope.launch { try { surahs = fetchSurahs(); error = null } catch (_: Exception) { error = "Belum berhasil. Coba lagi." }; loading = false } }) { Text("Coba lagi") }
            }
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(surahs.filter { it.latin.contains(query, true) || it.name.contains(query, true) }) { s ->
                    Card(Modifier.fillMaxWidth().clickable { onSelect(s) }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).background(Cream, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                                Text(s.number.toString(), color = Forest, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.latin, fontWeight = FontWeight.Bold, color = Ink)
                                Text("${s.ayahCount} ayat", color = Color.Gray, fontSize = 12.sp)
                            }
                            Text(s.name, color = Forest, fontSize = 22.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SurahReader(surah: Surah, onBack: () -> Unit) {
    var ayahs by remember(surah.number) { mutableStateOf<List<Ayah>>(emptyList()) }
    var loading by remember(surah.number) { mutableStateOf(true) }
    var error by remember(surah.number) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) { onDispose { player?.release() } }
    LaunchedEffect(surah.number) {
        try { ayahs = fetchAyahs(surah.number) } catch (_: Exception) { error = "Tidak dapat memuat surah. Periksa internet." }
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Forest).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.ArrowBack, "Kembali", tint = Color.White, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(16.dp))
            Column {
                Text(surah.latin, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("${surah.ayahCount} ayat", color = Color(0xFFD6E2D9), fontSize = 12.sp)
            }
        }
        if (loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else if (error != null) Text(error!!, Modifier.padding(20.dp))
        else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(ayahs) { a ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(17.dp)) {
                        Text(a.arabic, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 29.sp, lineHeight = 48.sp, color = Ink)
                        Spacer(Modifier.height(10.dp))
                        Text(a.translation, color = Color.DarkGray, fontSize = 14.sp, lineHeight = 21.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Ayat ${a.number}", color = Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                try {
                                    player?.release()
                                    player = MediaPlayer().apply { setDataSource(a.audio); prepareAsync(); setOnPreparedListener { it.start() } }
                                } catch (_: Exception) { }
                            }) { Icon(Icons.Filled.PlayCircle, "Putar audio", tint = Forest) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LearnScreen() {
    val topics = listOf(
        "Hukum nun sukun dan tanwin" to "Izhar, idgham, iqlab, dan ikhfa.",
        "Hukum mim sukun" to "Izhar syafawi, ikhfa syafawi, dan idgham mimi.",
        "Mad" to "Mad asli, wajib muttasil, jaiz munfasil, arid lissukun, dan lainnya.",
        "Ghunnah" to "Mengenal bacaan dengung.",
        "Qalqalah" to "Qalqalah sugra dan kubra.",
        "Makharijul huruf" to "Tempat keluarnya huruf hijaiyah.",
        "Tartil dan waqaf" to "Membaca dengan tenang serta memahami tanda berhenti."
    )
    var expanded by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize()) {
        Header("Belajar tajwid", "Pahami aturan, lalu praktikkan bersama guru.")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(topics.size) { i ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().clickable { expanded = if (expanded == i) -1 else i }.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(topics[i].first, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Ink)
                            Icon(if (expanded == i) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Forest)
                        }
                        if (expanded == i) {
                            Spacer(Modifier.height(8.dp))
                            Text(topics[i].second, color = Color.DarkGray)
                            Text("Pelajari contoh bacaan dengan bimbingan guru ngaji.", color = Green, fontSize = 12.sp)
                        }
                    }
                }
            }
            item { QuizCard() }
        }
    }
}

@Composable
fun QuizCard() {
    var answer by remember { mutableStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Tes singkat", color = Gold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Hukum bacaan nun sukun bertemu huruf ب adalah...", color = Color.White, fontWeight = FontWeight.SemiBold)
            listOf("Izhar", "Iqlab", "Idgham").forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().clickable { answer = i; submitted = false }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = answer == i, onClick = { answer = i; submitted = false }, colors = RadioButtonDefaults.colors(selectedColor = Gold, unselectedColor = Color.White))
                    Text(s, color = Color.White)
                }
            }
            Button(onClick = { submitted = true }, enabled = answer >= 0, colors = ButtonDefaults.buttonColors(containerColor = Gold)) { Text("Periksa jawaban", color = Forest) }
            if (submitted) Text(if (answer == 1) "Benar! Nun sukun bertemu ب dibaca iqlab." else "Belum tepat. Jawaban yang benar adalah Iqlab.", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TeacherScreen() {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tekan tombol mikrofon untuk mulai latihan.") }
    var listening by remember { mutableStateOf(false) }
    val speech = remember { if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null }
    DisposableEffect(Unit) { onDispose { speech?.destroy() } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening(speech, { transcript = it; status = "Bacaan tertangkap. Cocokkan kembali dengan mushaf dan guru." }, { status = it; listening = false })
        else status = "Izin mikrofon diperlukan untuk latihan suara."
    }
    Column(Modifier.fillMaxSize()) {
        Header("Guru ngaji", "Latihan membaca dengan bimbingan bertahap.")
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(94.dp).background(Forest, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.RecordVoiceOver, null, tint = Gold, modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("Assalamu'alaikum! Yuk, kita mengaji.", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Mulai dengan membaca perlahan. Dengarkan contoh dari qari, lalu ulangi ayat pilihanmu.", color = Color.Gray, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Latihan suara", fontWeight = FontWeight.Bold, color = Forest)
                    Spacer(Modifier.height(8.dp))
                    Text(status, color = Color.DarkGray)
                    if (transcript.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Hasil pengenalan suara", fontWeight = FontWeight.Bold)
                        Text(transcript, color = Ink, fontSize = 20.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                        Text("Catatan: transkripsi bukan penilaian tajwid. Minta guru memeriksa makhraj dan panjang-pendek bacaan.", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (speech == null) status = "Pengenalan suara tidak tersedia di perangkat ini."
                    else { listening = true; permission.launch(Manifest.permission.RECORD_AUDIO) }
                },
                enabled = !listening,
                colors = ButtonDefaults.buttonColors(containerColor = Forest),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Mic, null); Spacer(Modifier.width(8.dp)); Text(if (listening) "Mendengarkan..." else "Mulai membaca")
            }
            OutlinedButton(onClick = { transcript = ""; status = "Bagus, kita ulangi pelan-pelan. Bismillah."; listening = false }, modifier = Modifier.fillMaxWidth()) {
                Text("Ulangi latihan")
            }
        }
    }
}

private fun startListening(
    recognizer: SpeechRecognizer?,
    onResult: (String) -> Unit,
    onError: (String) -> Unit
) {
    if (recognizer == null) { onError("Pengenalan suara tidak tersedia."); return }
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "اقرأ الآية")
    }
    val reportResult = onResult
    val reportError = onError
    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onError(error: Int) { reportError("Suara belum tertangkap. Coba lagi atau periksa dukungan bahasa Arab.") }
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (text.isNullOrBlank()) reportError("Belum ada bacaan yang dikenali.") else reportResult(text)
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })
    recognizer.startListening(intent)
}

private suspend fun fetchSurahs(): List<Surah> = withContext(Dispatchers.IO) {
    val json = getJson("https://api.alquran.cloud/v1/surah")
    val data = json.getJSONArray("data")
    (0 until data.length()).map { i ->
        val s = data.getJSONObject(i)
        Surah(s.getInt("number"), s.getString("name"), s.getString("englishName"), s.getInt("numberOfAyahs"))
    }
}

private suspend fun fetchAyahs(number: Int): List<Ayah> = withContext(Dispatchers.IO) {
    val json = getJson("https://api.alquran.cloud/v1/surah/$number/editions/quran-uthmani,id.indonesian,ar.alafasy")
    val editions = json.getJSONArray("data")
    val arabic = editions.getJSONObject(0).getJSONArray(" ayahs".trim())
    val translation = editions.getJSONObject(1).getJSONArray(" ayahs".trim())
    val audio = editions.getJSONObject(2).getJSONArray(" ayahs".trim())
    (0 until arabic.length()).map { i ->
        Ayah(
            arabic.getJSONObject(i).getInt("numberInSurah"),
            arabic.getJSONObject(i).getString("text"),
            translation.getJSONObject(i).getString("text"),
            audio.getJSONObject(i).optString("audio", "")
        )
    }
}

private fun getJson(address: String): JSONObject {
    val connection = URL(address).openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("User-Agent", "MIQRA-Android/1.0")
    try {
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        if (json.optString("status") != "OK") error("API response not OK")
        return json
    } finally { connection.disconnect() }
}
