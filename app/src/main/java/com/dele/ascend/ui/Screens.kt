package com.dele.ascend.ui

import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.AppEntry
import com.dele.ascend.AppGroup
import com.dele.ascend.BuildConfig
import com.dele.ascend.Directives
import com.dele.ascend.LauncherViewModel
import com.dele.ascend.Leveling
import com.dele.ascend.Mode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AscendApp(vm: LauncherViewModel, onRequestHome: () -> Unit) {
    val pager = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }

    // Pressing Home always brings you back to the dashboard.
    LaunchedEffect(vm.homeSignal) {
        query = ""
        pager.animateScrollToPage(0)
    }
    // Back never exits the launcher; from the app list it returns to the dashboard.
    BackHandler(enabled = true) {
        if (pager.currentPage != 0) scope.launch { pager.animateScrollToPage(0) }
    }

    Box(Modifier.fillMaxSize().background(Sys.Bg)) {
        GridBackground()
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().systemBarsPadding()) { page ->
            if (page == 0) {
                HomePage(vm, onRequestHome) { scope.launch { pager.animateScrollToPage(1) } }
            } else {
                AppsPage(vm, query, { query = it }, visible = pager.currentPage == 1)
            }
        }
        SystemToast(vm)
    }
}

@Composable
private fun HomePage(vm: LauncherViewModel, onRequestHome: () -> Unit, onOpenApps: () -> Unit) {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    val battery = remember(now.minute) {
        (ctx.getSystemService(BatteryManager::class.java))?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
    }
    val mode = vm.currentMode(now)
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var editName by remember { mutableStateOf(false) }
    val greeting = when (now.hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ── Header ──
        Column {
            Text("[ SYSTEM ONLINE ]", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 3.sp)
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), color = Sys.Text, fontFamily = Sys.Mono,
                fontSize = 64.sp, fontWeight = FontWeight.Light)
            Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(), color = Sys.Dim,
                fontFamily = Sys.Mono, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("PWR $battery%")
                Chip("MODE ${mode.name}${if (vm.modeOverride == "AUTO") " · AUTO" else ""}", highlight = true) { vm.cycleMode() }
                Chip("STREAK ${vm.streak}")
            }
        }

        if (!vm.isDefaultHome) {
            Banner("HOME AUTHORITY NOT GRANTED", "Tap to make ASCEND your default home screen. It will then start on every reboot.", Sys.Warn, onRequestHome)
        }
        vm.update?.let { u ->
            Banner("UPDATE AVAILABLE · ${u.versionName}", "Tap to download the new build (you are on v${BuildConfig.VERSION_NAME}).", Sys.Violet) {
                runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.apkUrl ?: u.pageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }

        // ── Status window ──
        val (level, into, need) = Leveling.progress(vm.xp)
        SystemPanel("STATUS", trailing = "RANK ${Leveling.rank(level)}") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { editName = true }) {
                    Text("$greeting,", color = Sys.Dim, fontSize = 12.sp)
                    Text(vm.playerName, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LEVEL", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
                    Text("$level", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            XpBar(into.toFloat() / need)
            Spacer(Modifier.height(4.dp))
            Text("XP $into / $need", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text("“${Directives.today(LocalDate.now())}”", color = Sys.Text, fontSize = 13.sp)
        }

        // ── Daily quest ──
        val doneCount = vm.todaysQuests.count { it.id in vm.questDone }
        SystemPanel("DAILY QUEST", trailing = "$doneCount/${vm.todaysQuests.size}") {
            vm.todaysQuests.forEach { q ->
                val done = q.id in vm.questDone
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !done) { vm.completeQuest(q) }.padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (done) "[✓]" else "[ ]", color = if (done) Sys.Ok else Sys.Cyan, fontFamily = Sys.Mono)
                    Spacer(Modifier.width(10.dp))
                    Text(q.title, color = if (done) Sys.Dim else Sys.Text, fontSize = 14.sp,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f))
                    Text("+${q.xp}", color = Sys.Violet, fontFamily = Sys.Mono, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Tap a quest when you've done it. Clear all four for a bonus. New quests at midnight.",
                color = Sys.Dim, fontSize = 11.sp)
        }

        // ── Loadout (apps for this mode) ──
        val loadout = vm.loadout(mode)
        SystemPanel(if (mode == Mode.WORK) "WORK LOADOUT" else "HOME LOADOUT", trailing = "long-press to pin") {
            if (loadout.isEmpty()) {
                Text("Scanning apps…", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 12.sp)
            }
            loadout.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { app ->
                        AppTile(app, onClick = { vm.launch(app) }, onLongClick = { selected = app }, modifier = Modifier.weight(1f))
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Text(
            "SWIPE LEFT FOR ALL APPS  ▶",
            color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 2.sp,
            modifier = Modifier.fillMaxWidth().clickable { onOpenApps() }.padding(vertical = 12.dp),
        )
    }

    selected?.let { AppActionsDialog(it, vm) { selected = null } }
    if (editName) NameDialog(vm.playerName, onDone = { vm.rename(it); editName = false }, onDismiss = { editName = false })
}

@Composable
private fun AppsPage(vm: LauncherViewModel, query: String, onQuery: (String) -> Unit, visible: Boolean) {
    var group by remember { mutableStateOf<AppGroup?>(null) }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    val focus = LocalFocusManager.current
    val results = remember(vm.apps, query, group) { vm.search(query, group) }
    LaunchedEffect(visible) { if (!visible) focus.clearFocus() }

    fun open(app: AppEntry) { vm.launch(app); onQuery(""); focus.clearFocus() }

    Column(Modifier.fillMaxSize().imePadding().padding(16.dp)) {
        Text("[ INVENTORY ]", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 3.sp)
        Text("${vm.apps.size} apps detected", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))

        val shape = RoundedCornerShape(6.dp)
        Box(Modifier.fillMaxWidth().background(Sys.Panel, shape).border(1.dp, Sys.Cyan, shape).padding(14.dp)) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = Sys.Text, fontFamily = Sys.Mono, fontSize = 16.sp),
                cursorBrush = SolidColor(Sys.Cyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let { open(it) } }),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Row {
                        Text("> ", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 16.sp)
                        Box {
                            if (query.isEmpty()) Text("search apps…", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 16.sp)
                            inner()
                        }
                    }
                },
            )
        }
        Spacer(Modifier.height(10.dp))

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("ALL", highlight = group == null) { group = null }
            AppGroup.entries.forEach { g ->
                Chip("${g.title} ${vm.apps.count { it.group == g }}", highlight = group == g) { group = g }
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f)) {
            items(results, key = { it.key }) { app ->
                AppTile(app, onClick = { open(app) }, onLongClick = { selected = app })
            }
        }
    }

    selected?.let { AppActionsDialog(it, vm) { selected = null } }
}

@Composable
private fun AppActionsDialog(app: AppEntry, vm: LauncherViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A1428),
        title = { Text(app.label, color = Sys.Text, fontFamily = Sys.Mono) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ASSIGN GROUP", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 2.sp)
                AppGroup.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { g -> Chip(g.title, highlight = g == app.group) { vm.setGroup(app, g); onDismiss() } }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Mode.entries.forEach { m ->
                    val pinned = vm.isPinned(m, app)
                    ActionLine(if (pinned) "UNPIN FROM ${m.name} LOADOUT" else "PIN TO ${m.name} LOADOUT") { vm.togglePin(m, app) }
                }
                ActionLine("APP INFO") {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    onDismiss()
                }
                ActionLine("UNINSTALL") {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    onDismiss()
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = Sys.Cyan, fontFamily = Sys.Mono) } },
    )
}

@Composable
private fun ActionLine(text: String, onClick: () -> Unit) {
    Text("› $text", color = Sys.Text, fontFamily = Sys.Mono, fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 6.dp))
}

@Composable
private fun NameDialog(current: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A1428),
        title = { Text("PLAYER NAME", color = Sys.Cyan, fontFamily = Sys.Mono) },
        text = {
            val shape = RoundedCornerShape(6.dp)
            Box(Modifier.fillMaxWidth().border(1.dp, Sys.Cyan, shape).padding(12.dp)) {
                BasicTextField(text, { text = it }, singleLine = true,
                    textStyle = TextStyle(color = Sys.Text, fontFamily = Sys.Mono, fontSize = 18.sp),
                    cursorBrush = SolidColor(Sys.Cyan), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onDone(text) }) { Text("SAVE", color = Sys.Cyan, fontFamily = Sys.Mono) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Sys.Dim, fontFamily = Sys.Mono) } },
    )
}

@Composable
private fun BoxScope.SystemToast(vm: LauncherViewModel) {
    val msg = vm.systemMessage
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(msg) {
        if (msg != null) { shown = msg; delay(3200); vm.systemMessage = null }
    }
    AnimatedVisibility(
        visible = msg != null,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(16.dp),
    ) {
        SystemPanel("SYSTEM") { Text(shown, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 13.sp) }
    }
}
