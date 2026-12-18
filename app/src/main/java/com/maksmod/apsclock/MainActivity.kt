package com.maksmod.apsclock

import android.media.RingtoneManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF111318),
                    surface = Color(0xFF1D2026),
                    primary = Color(0xFFA8C7FA),
                    onPrimary = Color(0xFF062E6F)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ApsClockApp()
                }
            }
        }
    }
}

@Composable
fun ApsClockApp() {
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Aps Clock", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA8C7FA))
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1D2026)) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Schedule, null) },
                    label = { Text("Zegar") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.HourglassBottom, null) },
                    label = { Text("Minutnik") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.Timer, null) },
                    label = { Text("Stoper") }
                )
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> ClockTab()
                1 -> TimerTab()
                2 -> StopwatchTab()
            }
        }
    }
}

@Composable
fun ClockTab() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    val timeStr = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }
    val secStr = remember(now) { SimpleDateFormat(":ss", Locale.getDefault()).format(Date(now)) }
    val dateStr = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale("pl")).format(Date(now)) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(timeStr, fontSize = 84.sp, fontWeight = FontWeight.Light, color = Color.White)
            Text(secStr, fontSize = 32.sp, color = Color(0xFFA8C7FA), modifier = Modifier.padding(bottom = 14.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(dateStr.replaceFirstChar { it.uppercase() }, fontSize = 18.sp, color = Color.Gray)
    }
}

@Composable
fun TimerTab() {
    val ctx = LocalContext.current
    var totalSec by remember { mutableIntStateOf(60) }
    var leftSec by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && leftSec > 0) {
            delay(1000)
            leftSec--
            if (leftSec == 0) {
                running = false
                try {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    RingtoneManager.getRingtone(ctx, uri)?.play()
                } catch (_: Exception) {}
            }
        }
    }

    val min = leftSec / 60
    val sec = leftSec % 60

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Szybkie pigułki AOSP (+1m, +5m, +10m)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(1 to "+1 min", 5 to "+5 min", 10 to "+10 min").forEach { (m, label) ->
                FilledTonalButton(onClick = {
                    running = false
                    totalSec += m * 60
                    leftSec = totalSec
                }) { Text(label) }
            }
        }

        // Duży wyświetlacz minutnika w stylu AOSP
        Surface(
            modifier = Modifier.size(240.dp),
            shape = CircleShape,
            color = Color(0xFF1D2026)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = String.format("%02d:%02d", min, sec),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (leftSec == 0) Color(0xFFF28B82) else Color.White
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            OutlinedButton(
                onClick = { running = false; totalSec = 60; leftSec = 60 },
                shape = CircleShape,
                modifier = Modifier.size(64.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Icon(Icons.Rounded.Refresh, contentDescription = "Reset") }

            Button(
                onClick = { if (leftSec > 0) running = !running },
                shape = CircleShape,
                modifier = Modifier.size(72.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(34.dp))
            }
        }
    }
}

@Composable
fun StopwatchTab() {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var laps by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(running) {
        var last = System.currentTimeMillis()
        while (running) {
            delay(30)
            val now = System.currentTimeMillis()
            elapsedMs += (now - last)
            last = now
        }
    }

    fun formatMs(ms: Long): String {
        val m = (ms / 60000)
        val s = (ms % 60000) / 1000
        val cs = (ms % 1000) / 10
        return String.format("%02d:%02d.%02d", m, s, cs)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(formatMs(elapsedMs), fontSize = 56.sp, fontWeight = FontWeight.Light, color = Color.White)
        Spacer(Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (running) {
                FilledTonalButton(
                    onClick = { laps = listOf(formatMs(elapsedMs)) + laps },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.height(56.dp)
                ) { Text("Okrążenie") }
            } else if (elapsedMs > 0) {
                OutlinedButton(
                    onClick = { elapsedMs = 0L; laps = emptyList() },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.height(56.dp)
                ) { Text("Wyczyść") }
            }

            Button(
                onClick = { running = !running },
                shape = CircleShape,
                modifier = Modifier.size(68.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(32.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            itemsIndexed(laps) { idx, lap ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#${laps.size - idx}", color = Color(0xFFA8C7FA))
                    Text(lap, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
