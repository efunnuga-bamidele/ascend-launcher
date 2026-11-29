package com.dele.ascend.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.LauncherViewModel
import com.dele.ascend.Leveling
import com.dele.ascend.MAPS_PACKAGE
import com.dele.ascend.NewsApi
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Widget ids and the names shown in the Control Panel. Order here is the order on screen. */
val WIDGETS = listOf(
    "clock" to "Time & weather",
    "agenda" to "Agenda",
    "news" to "News headlines",
    "tasks" to "Today's tasks",
    "focus" to "Focus timer",
    "travel" to "Travel",
    "level" to "Level & XP",
    "monitor" to "Phone status",
)

private fun startSafely(ctx: Context, intent: Intent) {
    runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Opens Google Maps turn-by-turn navigation, or any maps app if Google Maps is missing. */
fun navigateTo(ctx: Context, address: String) {
    val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(address))).setPackage(MAPS_PACKAGE)
    runCatching { ctx.startActivity(nav.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { searchMap(ctx, address) }
}

fun searchMap(ctx: Context, query: String) {
    startSafely(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query))))
}

@Composable
private fun ClockColumn(city: String, time: ZonedDateTime, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(city, color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(time.format(DateTimeFormatter.ofPattern("HH:mm")), color = Sys.Text, fontFamily = Sys.Mono,
            fontSize = 44.sp, fontWeight = if (Sys.theme.pro) FontWeight.Light else FontWeight.Medium)
        Text(time.format(DateTimeFormatter.ofPattern("EEE d MMM")), color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 12.sp)
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column {
        Text(label, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
        Text(value, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Local time and weather for where you are, plus a second city (tap it to change). */
@Composable
fun ClockWidget(vm: LauncherViewModel, now: LocalDateTime, actions: HostActions) {
    val here = remember(now) { ZonedDateTime.now() }
    val there = remember(now, vm.city2) {
        runCatching { ZonedDateTime.now(ZoneId.of(vm.city2)) }.getOrDefault(ZonedDateTime.now())
    }
    val w = vm.weather
    SystemPanel("Time & weather", trailing = if (w != null) "${w.temp}°  ${w.label}" else null) {
        Row {
            ClockColumn(vm.weatherPlace, here, Modifier.weight(1f))
            ClockColumn(vm.city2.substringAfterLast('/').replace('_', ' ') + "  ›", there,
                Modifier.weight(1f).clickable { vm.cycleCity2() })
        }
        if (w != null) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Fact("Feels like", "${w.feels}°")
                Fact("High / low", "${w.high}° / ${w.low}°")
                Fact("Rain today", "${w.rainChance}%")
                Fact("Wind", "${w.wind} mph")
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Fact("Humidity", "${w.humidity}%")
                Fact("UV index", "${w.uv}")
                Fact("Sunrise", w.sunrise)
                Fact("Sunset", w.sunset)
            }
            if (w.hours.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    w.hours.forEach { h ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${h.temp}°", color = Sys.Text, fontFamily = Sys.Mono, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("${h.rain}%", color = if (h.rain >= 40) Sys.Cyan else Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
                            Text(h.time, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
                        }
                    }
                }
                Text("Next hours: temperature, chance of rain", color = Sys.Dim, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (!vm.locationAllowed) {
            Text("Tap to use your current location for time and weather.", color = Sys.Cyan, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().clickable { actions.requestLocation() }.padding(top = 10.dp))
        }
    }
}

@Composable
fun NewsWidget(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val topic = NewsApi.topics[vm.newsTopic % NewsApi.topics.size].first
    SystemPanel("News · $topic", trailing = "Change", onTrailing = { vm.cycleNewsTopic() }) {
        if (vm.news.isEmpty()) Text("Loading headlines…", color = Sys.Dim, fontSize = 14.sp)
        vm.news.forEachIndexed { i, h ->
            Row(Modifier.fillMaxWidth().clickable { startSafely(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(h.link))) }.padding(vertical = 6.dp)) {
                Text("${i + 1}", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(22.dp))
                Text(h.title, color = Sys.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Text("Headlines from BBC News. Tap one to read the full story.", color = Sys.Dim, fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun AgendaWidget(vm: LauncherViewModel, actions: HostActions) {
    val items = vm.agenda
    SystemPanel("Agenda", trailing = if (items != null) "Today & tomorrow" else null) {
        when {
            items == null -> Text("Tap to show your calendar here.", color = Sys.Cyan, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().clickable { actions.requestCalendar() }.padding(vertical = 6.dp))
            items.isEmpty() -> Text("Nothing scheduled. Clear runway.", color = Sys.Dim, fontSize = 14.sp)
            else -> items.forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.time, color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(118.dp))
                    Text(e.title, color = Sys.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun TasksWidget(vm: LauncherViewModel, onAdd: () -> Unit) {
    val done = vm.tasks.count { it.done }
    SystemPanel("Today's tasks", trailing = "+ Add", onTrailing = onAdd) {
        if (vm.tasks.isEmpty()) {
            Text("What are the three things that would make today a win?", color = Sys.Dim, fontSize = 14.sp)
        }
        vm.tasks.forEachIndexed { i, t ->
            Row(Modifier.fillMaxWidth().clickable { vm.toggleTask(i) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (t.done) "●" else "○", color = if (t.done) Sys.Ok else Sys.Cyan, fontSize = 16.sp)
                Spacer(Modifier.width(10.dp))
                Text(t.text, color = if (t.done) Sys.Dim else Sys.Text, fontSize = 14.sp,
                    textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f))
                Text("✕", color = Sys.Dim, fontSize = 16.sp,
                    modifier = Modifier.clickable { vm.removeTask(i) }.padding(horizontal = 10.dp, vertical = 2.dp))
            }
        }
        if (done > 0) {
            Text("Clear $done finished", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 12.sp,
                modifier = Modifier.clickable { vm.clearDoneTasks() }.padding(vertical = 6.dp))
        }
    }
}

@Composable
fun FocusWidget(vm: LauncherViewModel) {
    val endAt = vm.focusEndAt
    var left by remember { mutableLongStateOf(0L) }
    LaunchedEffect(endAt) {
        while (endAt > 0L) {
            left = endAt - System.currentTimeMillis()
            if (left <= 0L) { vm.stopFocus(completed = true); break }
            delay(1000)
        }
    }
    val running = endAt > 0L
    SystemPanel("Focus timer", trailing = if (running) "Stop" else "${vm.focusMinutes} min", onTrailing = {
        if (running) vm.stopFocus(completed = false) else vm.cycleFocusMinutes()
    }) {
        if (running) {
            val secs = (left.coerceAtLeast(0L) / 1000).toInt()
            Text("%02d:%02d".format(secs / 60, secs % 60), color = Sys.Text, fontFamily = Sys.Mono, fontSize = 36.sp,
                fontWeight = if (Sys.theme.pro) FontWeight.Light else FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            XpBar(1f - left.coerceAtLeast(0L) / (vm.focusMinutes * 60_000f), height = 8)
            Spacer(Modifier.height(6.dp))
            Text("One thing only. Phone down. +20 XP when you finish.", color = Sys.Dim, fontSize = 12.sp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Deep work, one block at a time.", color = Sys.Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Chip("Start", highlight = true) { vm.startFocus() }
            }
        }
    }
}

@Composable
fun TravelWidget(vm: LauncherViewModel, onWhereTo: () -> Unit, onAddPlace: () -> Unit, onManage: () -> Unit) {
    val ctx = LocalContext.current
    SystemPanel("Travel", trailing = if (vm.places.isNotEmpty()) "Edit" else null, onTrailing = onManage) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("⌕  Where to?", highlight = true) { onWhereTo() }
            vm.places.forEach { p -> Chip("➤ ${p.name}") { navigateTo(ctx, p.address) } }
            Chip("+ Place") { onAddPlace() }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Fuel / charging") { searchMap(ctx, "EV charging station") }
            Chip("Food") { searchMap(ctx, "restaurants") }
            Chip("Hotels") { searchMap(ctx, "hotels") }
            Chip("Parking") { searchMap(ctx, "parking") }
        }
        if (vm.places.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Save Home, the depot or a customer site with “+ Place” for one-tap navigation.", color = Sys.Dim, fontSize = 12.sp)
        }
    }
}

@Composable
fun LevelWidget(vm: LauncherViewModel, onOpen: () -> Unit) {
    val (level, into, need) = Leveling.progress(vm.xp)
    val doneCount = vm.todaysQuests.count { it.id in vm.questDone }
    SystemPanel("${vm.playerName} · Level $level", modifier = Modifier.clickable { onOpen() },
        trailing = "Rank ${Leveling.rank(level)}") {
        XpBar(into.toFloat() / need, height = 10)
        Spacer(Modifier.height(6.dp))
        Text("XP $into / $need  ·  quests $doneCount/${vm.todaysQuests.size}  ·  streak ${vm.streak}",
            color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 12.sp)
    }
}

@Composable
fun MonitorWidget(vm: LauncherViewModel, now: LocalDateTime) {
    val s = remember(now) { vm.deviceStats() }
    SystemPanel("Phone status") {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Gauge("Battery", "${s.battery}%", s.battery / 100f, Modifier.weight(1f))
            Gauge("Memory", "${(s.ramUsed * 100).toInt()}%", s.ramUsed, Modifier.weight(1f))
            Gauge("Storage", "${s.storageFreeGb} GB free", s.storageUsed, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Gauge(label: String, value: String, fraction: Float, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp)
        Text(value, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(5.dp))
        XpBar(fraction, height = 6)
    }
}
