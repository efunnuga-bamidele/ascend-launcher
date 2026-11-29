package com.dele.ascend.ui

import android.app.Activity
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.dele.ascend.AppEntry
import com.dele.ascend.AppGroup
import com.dele.ascend.BuildConfig
import com.dele.ascend.Directives
import com.dele.ascend.LauncherViewModel
import com.dele.ascend.Leveling
import com.dele.ascend.Mode
import com.dele.ascend.WeatherApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private const val PAGE_HOME = 0
private const val PAGE_SYSTEM = 1
private const val PAGE_APPS = 2

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AscendApp(vm: LauncherViewModel, onRequestHome: () -> Unit) {
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var folder by remember { mutableStateOf<AppGroup?>(null) }
    var showControl by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(false) }
    var wantSearch by remember { mutableStateOf(false) }
    val goTo: (Int) -> Unit = { p -> scope.launch { pager.animateScrollToPage(p) } }

    // Pressing Home always brings you back to the first page with everything closed.
    LaunchedEffect(vm.homeSignal) {
        query = ""; selected = null; folder = null; showControl = false; editName = false
        pager.animateScrollToPage(PAGE_HOME)
    }
    // Back never exits the launcher; it returns to the first page.
    BackHandler(enabled = true) { if (pager.currentPage != PAGE_HOME) goTo(PAGE_HOME) }

    // Dark status-bar icons on the light theme, light icons otherwise.
    val activity = LocalContext.current as? Activity
    val view = LocalView.current
    val lightBars = Sys.theme.light
    SideEffect {
        activity?.window?.let { w ->
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = lightBars
            c.isAppearanceLightNavigationBars = lightBars
        }
    }

    val scrim = if (!vm.wallpaper) 1f else if (Sys.theme.light) 0.72f else 0.5f
    Box(Modifier.fillMaxSize().background(Sys.Bg.copy(alpha = scrim))) {
        GridBackground()
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                when (page) {
                    PAGE_HOME -> HomePage(vm, onRequestHome, onLong = { selected = it }, onFolder = { folder = it },
                        onControl = { showControl = true }, onSystem = { goTo(PAGE_SYSTEM) })
                    PAGE_SYSTEM -> SystemPage(vm, onControl = { showControl = true }, onEditName = { editName = true })
                    else -> AppsPage(vm, query, { query = it }, visible = pager.currentPage == PAGE_APPS,
                        wantFocus = wantSearch, onFocused = { wantSearch = false }, onLong = { selected = it })
                }
            }
            // Page dots + search pill
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    val on = pager.currentPage == i
                    Box(Modifier.padding(horizontal = 4.dp).size(if (on) 8.dp else 6.dp).clip(CircleShape)
                        .background(if (on) Sys.Cyan else Sys.Dim.copy(alpha = 0.6f)).clickable { goTo(i) })
                }
                Spacer(Modifier.width(12.dp))
                Chip("⌕  SEARCH") { wantSearch = true; goTo(PAGE_APPS) }
            }
            Dock(vm, onLong = { selected = it })
        }
        SystemToast(vm)
    }

    folder?.let { g -> FolderDialog(g, vm, onLong = { selected = it }, onDismiss = { folder = null }) }
    selected?.let { AppActionsDialog(it, vm) { selected = null } }
    if (showControl) ControlDialog(vm, onEditName = { editName = true }, onDismiss = { showControl = false })
    if (editName) NameDialog(vm.playerName, onDone = { vm.rename(it); editName = false }, onDismiss = { editName = false })
}

@Composable
private fun Dock(vm: LauncherViewModel, onLong: (AppEntry) -> Unit) {
    val dock = vm.dock()
    if (dock.isEmpty()) return
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 6.dp).fillMaxWidth().clip(shape)
            .background(Sys.Panel.copy(alpha = 0.55f)).border(1.dp, Sys.CyanDim, shape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        dock.forEach { app ->
            AppTile(app, onClick = { vm.launch(app) }, onLongClick = { onLong(app) },
                modifier = Modifier.weight(1f), showLabel = false)
        }
    }
}

@Composable
private fun ClockColumn(city: String, time: ZonedDateTime, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(city, color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Text(time.format(DateTimeFormatter.ofPattern("HH:mm")), color = Sys.Text, fontFamily = Sys.Mono,
            fontSize = 44.sp, fontWeight = FontWeight.Medium)
        Text(time.format(DateTimeFormatter.ofPattern("EEE d MMM")).uppercase(), color = Sys.Dim,
            fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun HomePage(
    vm: LauncherViewModel,
    onRequestHome: () -> Unit,
    onLong: (AppEntry) -> Unit,
    onFolder: (AppGroup) -> Unit,
    onControl: () -> Unit,
    onSystem: () -> Unit,
) {
    val ctx = LocalContext.current
    // Only changes once a minute, so the page is not redrawn every second.
    var now by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now().withSecond(0).withNano(0); delay(1000) } }
    val battery = remember(now) {
        ctx.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
    }
    val london = remember(now) { ZonedDateTime.now(ZoneId.of("Europe/London")) }
    val lagos = remember(now) { ZonedDateTime.now(ZoneId.of("Africa/Lagos")) }
    val mode = vm.currentMode(now)
    val (level, into, need) = Leveling.progress(vm.xp)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── World clock + weather widget ──
        val w = vm.weather
        SystemPanel("WORLD CLOCK", trailing = if (w != null) "${w.temp}°  ${w.label.uppercase()}" else null) {
            Row {
                ClockColumn("LONDON", london, Modifier.weight(1f))
                ClockColumn("LAGOS", lagos, Modifier.weight(1f))
            }
            if (w != null) {
                Spacer(Modifier.height(6.dp))
                Text("${WeatherApi.PLACE}  ·  HIGH ${w.high}°  LOW ${w.low}°", color = Sys.Dim,
                    fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 1.sp)
            }
        }

        // ── Level strip ──
        SystemPanel("${vm.playerName}  ·  LV $level", modifier = Modifier.clickable { onSystem() },
            trailing = "RANK ${Leveling.rank(level)}  ▶") {
            XpBar(into.toFloat() / need, height = 10)
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("MODE ${mode.name}${if (vm.modeOverride == "AUTO") " · AUTO" else ""}", highlight = true) { vm.cycleMode() }
            Chip("THEMES") { onControl() }
            Chip("PWR $battery%")
            Chip("STREAK ${vm.streak}")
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

        // ── Loadout (apps for this mode) ──
        val loadout = vm.loadout(mode)
        SectionTitle(if (mode == Mode.WORK) "WORK LOADOUT" else "HOME LOADOUT", trailing = "long-press an app for options")
        if (loadout.isEmpty()) Text("Scanning apps…", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 12.sp)
        loadout.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { app ->
                    AppTile(app, onClick = { vm.launch(app) }, onLongClick = { onLong(app) }, modifier = Modifier.weight(1f))
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // ── Folders ──
        val folders = AppGroup.entries.map { g -> g to vm.apps.filter { it.group == g } }.filter { it.second.isNotEmpty() }
        if (folders.isNotEmpty()) SectionTitle("FOLDERS", trailing = "${vm.apps.size} apps")
        folders.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (g, list) -> FolderTile(g, list, onClick = { onFolder(g) }, modifier = Modifier.weight(1f)) }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SystemPage(vm: LauncherViewModel, onControl: () -> Unit, onEditName: () -> Unit) {
    val hour = LocalDateTime.now().hour
    val greeting = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    val (level, into, need) = Leveling.progress(vm.xp)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("[ SYSTEM ONLINE ]", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp, letterSpacing = 3.sp,
            fontWeight = FontWeight.Bold, style = labelStyle())

        SystemPanel("STATUS", trailing = "RANK ${Leveling.rank(level)}") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { onEditName() }) {
                    Text("$greeting,", color = Sys.Dim, fontSize = 12.sp)
                    Text(vm.playerName, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LEVEL", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
                    Text("$level", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            XpBar(into.toFloat() / need, height = 10)
            Spacer(Modifier.height(4.dp))
            Text("XP $into / $need   ·   STREAK ${vm.streak} DAYS", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text("“${Directives.today(LocalDate.now())}”", color = Sys.Text, fontSize = 13.sp)
        }

        val doneCount = vm.todaysQuests.count { it.id in vm.questDone }
        SystemPanel("DAILY QUEST", trailing = "$doneCount/${vm.todaysQuests.size}") {
            vm.todaysQuests.forEach { q ->
                val done = q.id in vm.questDone
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !done) { vm.completeQuest(q) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (done) "[✓]" else "[ ]", color = if (done) Sys.Ok else Sys.Cyan, fontFamily = Sys.Mono, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text(q.title, color = if (done) Sys.Dim else Sys.Text, fontSize = 14.sp,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f))
                    Text("+${q.xp}", color = Sys.Violet, fontFamily = Sys.Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Tap a quest when you've done it. Clear all four for a bonus. New quests at midnight.",
                color = Sys.Dim, fontSize = 11.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("CONTROL PANEL · THEMES", highlight = true) { onControl() }
        }
    }
}

@Composable
private fun AppsPage(
    vm: LauncherViewModel,
    query: String,
    onQuery: (String) -> Unit,
    visible: Boolean,
    wantFocus: Boolean,
    onFocused: () -> Unit,
    onLong: (AppEntry) -> Unit,
) {
    var group by remember { mutableStateOf<AppGroup?>(null) }
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val results = remember(vm.apps, query, group) { vm.search(query, group) }
    LaunchedEffect(visible) { if (!visible) focus.clearFocus() }
    LaunchedEffect(wantFocus) {
        if (wantFocus) { delay(350); runCatching { requester.requestFocus() }; onFocused() }
    }

    fun open(app: AppEntry) { vm.launch(app); onQuery(""); focus.clearFocus() }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text("[ INVENTORY ]  ${vm.apps.size} APPS", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp,
            letterSpacing = 2.sp, fontWeight = FontWeight.Bold, style = labelStyle())
        Spacer(Modifier.height(10.dp))

        val shape = RoundedCornerShape(50)
        Box(Modifier.fillMaxWidth().background(Sys.Panel.copy(alpha = 0.88f), shape).border(1.2.dp, Sys.Cyan, shape)
            .padding(horizontal = 18.dp, vertical = 13.dp)) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = Sys.Text, fontFamily = Sys.Mono, fontSize = 16.sp),
                cursorBrush = SolidColor(Sys.Cyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let { open(it) } }),
                modifier = Modifier.fillMaxWidth().focusRequester(requester),
                decorationBox = { inner ->
                    Row {
                        Text("⌕ ", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 16.sp)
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
                val n = vm.apps.count { it.group == g }
                if (n > 0) Chip("${g.title} $n", highlight = group == g) { group = g }
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f)) {
            items(results, key = { it.key }) { app ->
                AppTile(app, onClick = { open(app) }, onLongClick = { onLong(app) })
            }
        }
    }
}

@Composable
private fun FolderDialog(group: AppGroup, vm: LauncherViewModel, onLong: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    val apps = vm.apps.filter { it.group == group }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sys.Panel,
        title = { Text("◆ ${group.title}", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 16.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                apps.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { app ->
                            AppTile(app, onClick = { vm.launch(app); onDismiss() }, onLongClick = { onLong(app) }, modifier = Modifier.weight(1f))
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = Sys.Cyan, fontFamily = Sys.Mono) } },
    )
}

@Composable
private fun ControlDialog(vm: LauncherViewModel, onEditName: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sys.Panel,
        title = { Text("◆ CONTROL PANEL", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 16.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("THEME", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 2.sp)
                Themes.all.forEach { t ->
                    val active = t.id == Sys.theme.id
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape)
                            .background(if (active) Sys.Cyan.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (active) Sys.Cyan else Sys.CyanDim, shape)
                            .clickable { vm.setTheme(t.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(t.bg, t.accent, t.accent2).forEach { col ->
                            Box(Modifier.padding(end = 5.dp).size(16.dp).clip(CircleShape).background(col).border(1.dp, Sys.Dim, CircleShape))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(t.name, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        if (active) Text("ACTIVE", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("OPTIONS", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 2.sp)
                ActionLine("ICONS: ${if (vm.themedIcons) "GLOSSY THEMED" else "ORIGINAL"}") { vm.toggleThemedIcons() }
                ActionLine("WALLPAPER: ${if (vm.wallpaper) "SHOWN" else "HIDDEN"}") { vm.toggleWallpaper() }
                ActionLine("MODE: ${vm.modeOverride}") { vm.cycleMode() }
                ActionLine("PLAYER NAME: ${vm.playerName}") { onEditName() }
                Text("ASCEND v${BuildConfig.VERSION_NAME}", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("DONE", color = Sys.Cyan, fontFamily = Sys.Mono) } },
    )
}

@Composable
private fun AppActionsDialog(app: AppEntry, vm: LauncherViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sys.Panel,
        title = { Text(app.label, color = Sys.Text, fontFamily = Sys.Mono) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionLine(if (vm.inDock(app)) "REMOVE FROM DOCK" else "ADD TO DOCK") { vm.toggleDock(app); onDismiss() }
                Mode.entries.forEach { m ->
                    val pinned = vm.isPinned(m, app)
                    ActionLine(if (pinned) "UNPIN FROM ${m.name} LOADOUT" else "PIN TO ${m.name} LOADOUT") { vm.togglePin(m, app) }
                }
                Text("MOVE TO FOLDER", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 2.sp)
                AppGroup.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { g -> Chip(g.title, highlight = g == app.group) { vm.setGroup(app, g); onDismiss() } }
                    }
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
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 7.dp))
}

@Composable
private fun NameDialog(current: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sys.Panel,
        title = { Text("PLAYER NAME", color = Sys.Cyan, fontFamily = Sys.Mono) },
        text = {
            val shape = RoundedCornerShape(12.dp)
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
