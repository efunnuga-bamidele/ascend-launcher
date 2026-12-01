package com.dele.ascend.ui

import androidx.compose.foundation.interaction.MutableInteractionSource

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.BuildConfig
import com.dele.ascend.HyperTheme
import com.dele.ascend.IconStyler
import com.dele.ascend.LauncherViewModel
import com.dele.ascend.ScreenLock
import kotlin.math.roundToInt

private val TABS = listOf("Look", "Icons", "Wallpaper", "Widgets", "Lock", "Home", "About")

/** Page transitions offered in settings. */
val TRANSITIONS = listOf("SLIDE" to "Slide", "DEPTH" to "Depth", "FADE" to "Fade", "CUBE" to "Cube", "ZOOM" to "Zoom")

private fun nice(s: String) = s.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

/** A full-screen settings area with tabs, replacing the old small dialog. */
@Composable
fun SettingsScreen(vm: LauncherViewModel, actions: HostActions, onEditName: () -> Unit, onClose: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    BackHandler { onClose() }
    // Solid and touch-proof: taps in empty space must never reach the home screen underneath.
    Box(Modifier.fillMaxSize().background(Sys.Bg)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        Backdrop()
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Settings", color = Sys.Text, fontFamily = Sys.Mono, fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Chip("Done", highlight = true) { onClose() }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TABS.forEachIndexed { i, name -> Chip(name, highlight = i == tab) { tab = i } }
            }
            Spacer(Modifier.height(10.dp))
            AnimatedContent(targetState = tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab",
                modifier = Modifier.weight(1f)) { t ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (t) {
                        0 -> LookTab(vm)
                        1 -> IconsTab(vm)
                        2 -> WallpaperTab(vm, actions)
                        3 -> WidgetsTab(vm)
                        4 -> LockTab(vm, onClose)
                        5 -> HomeTab(vm, actions, onEditName, onClose)
                        else -> AboutTab(vm)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/** A row of choices; the chosen one is highlighted. */
@Composable
private fun Choices(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) -> Chip(label, highlight = id == selected) { onPick(id) } }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = Sys.Dim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
}

@Composable
private fun Toggle(text: String, sub: String? = null, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .toggleable(value = on, role = Role.Switch, onValueChange = { onClick() }).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text, color = Sys.Text, fontSize = 15.sp)
            if (sub != null) Text(sub, color = Sys.Dim, fontSize = 12.sp)
        }
        val shape = RoundedCornerShape(50)
        Box(Modifier.width(46.dp).height(27.dp).clip(shape).background(if (on) Sys.Cyan else Sys.Text.copy(alpha = 0.23f)).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(21.dp).clip(shape).background(Color.White))
        }
    }
}

@Composable
private fun Stepper(label: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, show: String, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Sys.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(show, color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps,
        colors = SliderDefaults.colors(thumbColor = Sys.Cyan, activeTrackColor = Sys.Cyan, inactiveTrackColor = Sys.Text.copy(alpha = 0.15f)))
}

@Composable
private fun ColumnScope.LookTab(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    SystemPanel("Phone style") {
        Text("One tap sets colours, icons, font, home layout and gestures. You can still change anything below.",
            color = Sys.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
        StylePicker(vm)
    }
    SystemPanel("Match my phone") {
        Text("Use the colours of the wallpaper you set in HyperOS / Poco, like Poco Launcher does.", color = Sys.Dim, fontSize = 13.sp)
        Toggle("Follow my phone's colours", "Changes by itself when you change wallpaper", vm.followPhone) { vm.toggleFollowPhone() }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("🌙 Match now · dark", highlight = true) { vm.matchPhoneTheme(light = false) }
            Chip("☀ Match now · light") { vm.matchPhoneTheme(light = true) }
            if (HyperTheme.isXiaomi(ctx)) Chip("🎨 Themes app") { if (!HyperTheme.openThemesApp(ctx)) vm.systemMessage = "Couldn't open the Themes app." }
        }
    }
    SystemPanel("Font style") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FONTS.forEach { (id, name) ->
                val on = Sys.font == id
                val shape = RoundedCornerShape(14.dp)
                Column(Modifier.clip(shape).background(if (on) Sys.Cyan.copy(alpha = 0.18f) else Sys.Text.copy(alpha = 0.06f))
                    .border(1.dp, if (on) Sys.Cyan else Sys.Text.copy(alpha = 0.10f), shape).clickable { vm.setFont(id) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("Aa 12:45", color = Sys.Text, fontSize = 20.sp, fontFamily = if (id == "THEME") null else Sys.family(id))
                    Text(name, color = Sys.Dim, fontSize = 11.sp)
                }
            }
        }
    }
    SystemPanel("Page transition") {
        Choices(TRANSITIONS, vm.transition) { vm.pickTransition(it) }
        Spacer(Modifier.height(6.dp))
        Text("How the screens move when you swipe between them.", color = Sys.Dim, fontSize = 12.sp)
    }
    Themes.custom?.let { mine ->
        SectionTitle("My wallpaper theme")
        ThemeCard(mine, mine.id == Sys.theme.id, onClick = { vm.chooseTheme(mine.id) })
    }
    Themes.groups.forEach { group ->
        val list = Themes.all.filter { it.group == group }
        if (list.isEmpty()) return@forEach
        SectionTitle(group, trailing = "${list.size}")
        list.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t -> ThemeCard(t, t.id == Sys.theme.id, onClick = { vm.chooseTheme(t.id) }, modifier = Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ColumnScope.IconsTab(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val preview = vm.apps.take(5)
    SystemPanel("Preview") {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.SpaceEvenly) {
            preview.forEach { Image(it.icon, contentDescription = null, modifier = Modifier.size((Sys.iconSize * 0.8f).dp)) }
        }
    }
    SystemPanel("Icon design") {
        Label("Style")
        Choices(IconStyler.styles.map { it to nice(it) }, vm.iconStyle) { vm.pickIconStyle(it) }
        Label("Shape")
        Choices(IconStyler.shapes.map { it to nice(it) }, vm.iconShape) { vm.pickIconShape(it) }
    }
    SystemPanel("Size & spacing") {
        Stepper("Icon size", Sys.iconSize.toFloat(), 44f..76f, 7, "${Sys.iconSize} dp") { vm.setIconSize((it / 4).roundToInt() * 4) }
        Stepper("Space between icons", Sys.iconGap.toFloat(), 4f..24f, 9, "${Sys.iconGap} dp") { vm.setIconGap((it / 2).roundToInt() * 2) }
    }
    SystemPanel("Icon packs", trailing = "${vm.iconPacks.size} installed") {
        Text("Icon packs from the Play Store replace your app icons with a whole designed set.", color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        val hyper = if (HyperTheme.isXiaomi(ctx)) listOf(HyperTheme.ICONS_ID to "Poco theme icons") else emptyList()
        Choices(listOf("" to "ASCEND designs") + hyper + vm.iconPacks.map { it.pkg to it.label }, vm.iconPack) { vm.pickIconPack(it) }
        if (hyper.isNotEmpty()) {
            Text("“Poco theme icons” borrows the icons of the theme you applied in the Themes app, if your phone allows it.",
                color = Sys.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Free packs" to "icon pack free", "Anime" to "anime icon pack", "Sci-fi" to "neon icon pack",
                "Minimal" to "minimal line icon pack").forEach { (label, q) ->
                Chip("⬇ $label") {
                    startSafely(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(q) + "&c=apps")))
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.WallpaperTab(vm: LauncherViewModel, actions: HostActions) {
    val ctx = LocalContext.current
    var showPhoneWalls by remember { mutableStateOf(false) }
    if (showPhoneWalls) PhoneWallpapersDialog(vm) { showPhoneWalls = false }
    SystemPanel("From your Poco / HyperOS") {
        Text("Use the wallpapers and themes you already have on the phone.", color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Show phone wallpaper", highlight = vm.wallpaperMode == "SYSTEM") { vm.pickWallpaperMode("SYSTEM"); vm.matchPhoneTheme(Sys.theme.light, quiet = true) }
            Chip("📂 Built-in wallpapers") { showPhoneWalls = true }
            Chip("🎨 Themes app") { if (!HyperTheme.openThemesApp(ctx)) actions.systemWallpaper() }
        }
        Text("Tip: pick a theme or wallpaper in the Themes app, come back, and ASCEND shows it and matches its colours.",
            color = Sys.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
    SystemPanel("Launcher background") {
        Choices(listOf("THEME" to "Theme art", "PAGES" to "My images (per page)", "SLIDESHOW" to "Slideshow",
            "SYSTEM" to "Phone wallpaper", "HIDDEN" to "Plain colour"), vm.wallpaperMode) { vm.pickWallpaperMode(it) }
        if (vm.wallpaperMode == "THEME") {
            Label("Artwork")
            Choices(listOf("-1" to "Theme default") + ART_NAMES.mapIndexed { i, n -> "$i" to n }, "${vm.art}") { vm.pickArt(it.toInt()) }
        }
    }
    SystemPanel("Images", trailing = "${vm.wallpapers.size}/8") {
        if (vm.wallpapers.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.wallpapers.forEach {
                    Image(it, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.width(54.dp).height(96.dp).clip(RoundedCornerShape(10.dp)))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("+ From gallery", highlight = true) { actions.pickImages() }
            Chip("⬇ Download new") { vm.downloadWallpaper() }
            if (vm.wallpapers.isNotEmpty()) Chip("Clear") { vm.removeWallpaperImages() }
        }
        Spacer(Modifier.height(8.dp))
        Text("Find more wallpapers:", color = Sys.Dim, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Unsplash" to "https://unsplash.com/t/wallpapers", "Anime" to "https://wallhaven.cc/search?q=anime&categories=010&purity=100",
                "Sci-fi" to "https://wallhaven.cc/search?q=sci-fi&purity=100", "Minimal" to "https://unsplash.com/s/photos/minimal-wallpaper")
                .forEach { (label, url) -> Chip("🌐 $label") { startSafely(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
        }
        Text("Save a picture you like, then tap “From gallery”.", color = Sys.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
    SystemPanel("Theme from wallpaper") {
        Text("Make a theme from the colours of your first image.", color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("🌙 Dark", highlight = true) { vm.themeFromWallpaper(light = false) }
            Chip("☀ Light") { vm.themeFromWallpaper(light = true) }
        }
    }
    SystemPanel("Phone wallpaper") {
        Text("Set the phone's own wallpaper, including what shows behind the lock screen.", color = Sys.Dim, fontSize = 13.sp)
        Label("Use the theme artwork")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Home") { vm.applyPhoneWallpaper("HOME", false) }
            Chip("Lock screen") { vm.applyPhoneWallpaper("LOCK", false) }
            Chip("Both", highlight = true) { vm.applyPhoneWallpaper("BOTH", false) }
        }
        if (vm.wallpapers.isNotEmpty()) {
            Label("Use my first image")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Home") { vm.applyPhoneWallpaper("HOME", true) }
                Chip("Lock screen") { vm.applyPhoneWallpaper("LOCK", true) }
                Chip("Both", highlight = true) { vm.applyPhoneWallpaper("BOTH", true) }
            }
        }
        Spacer(Modifier.height(6.dp))
        ActionLine("Open the phone's wallpaper picker  ›") { actions.systemWallpaper() }
    }
}

@Composable
private fun ColumnScope.WidgetsTab(vm: LauncherViewModel) {
    val all = WIDGETS.map { it.first }
    SystemPanel("First-screen widgets") {
        Text("Turn widgets on or off, and use the arrows to change their order.", color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        vm.widgetOrder(all).forEach { id ->
            val name = WIDGETS.firstOrNull { it.first == id }?.second ?: id
            val on = id !in vm.hidden
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Toggle(name, on = on) { vm.toggleWidget(id) } }
                Text("▲", color = Sys.Cyan, fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable { vm.moveWidget(all, id, -1) }.padding(10.dp))
                Text("▼", color = Sys.Cyan, fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable { vm.moveWidget(all, id, 1) }.padding(10.dp))
            }
        }
    }
    SystemPanel("News") {
        ActionLine("Topic: ${com.dele.ascend.NewsApi.topics[vm.newsTopic % com.dele.ascend.NewsApi.topics.size].first}  ›") { vm.cycleNewsTopic() }
    }
    SystemPanel("Second clock") {
        ActionLine("City: ${vm.city2.substringAfterLast('/').replace('_', ' ')}  ›") { vm.cycleCity2() }
    }
}

@Composable
private fun ColumnScope.LockTab(vm: LauncherViewModel, onClose: () -> Unit) {
    val ctx = LocalContext.current
    SystemPanel("Cover screen") {
        Text("A lock-screen style page shown when you wake the phone, before your home screen.", color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Choices(COVER_STYLES, vm.coverStyle) { vm.setCover(it) }
        Spacer(Modifier.height(6.dp))
        ActionLine("Preview cover screen  ›") { vm.showCover = true; onClose() }
    }
    SystemPanel("Screen lock") {
        @Suppress("UNUSED_VARIABLE") val tick = vm.resumeCount
        val access = ScreenLock.accessOn(ctx)
        val admin = ScreenLock.adminOn(ctx)
        Toggle("Double-tap to lock", "Double-tap an empty part of the home screen", vm.doubleTapLock) {
            vm.toggleDoubleTapLock()
            if (vm.doubleTapLock && !ScreenLock.ready(ctx)) vm.showLockSetup = true
        }
        val status = when {
            access -> "✓ Ready · Accessibility switch (fingerprint keeps working)"
            admin -> "✓ Ready · Screen-lock permission (PIN needed after each lock)"
            else -> "Not allowed yet · tap “Set up” below"
        }
        Text(status, color = if (access || admin) Sys.Ok else Sys.Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 4.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("🔒 Lock now", highlight = true) { if (!ScreenLock.lock(ctx)) vm.showLockSetup = true }
            Chip(if (access || admin) "Change method" else "Set up") { vm.showLockSetup = true }
            if (admin) Chip("Remove permission") { ScreenLock.removeAdmin(ctx); vm.systemMessage = "Screen-lock permission removed" }
        }
    }
    SystemPanel("Phone lock screen") {
        Text("The PIN, fingerprint and lock-screen clock belong to Android itself. These open the right pages in your phone settings.",
            color = Sys.Dim, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        ActionLine("PIN, pattern & fingerprint  ›") { startSafely(ctx, Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        ActionLine("Lock screen notifications  ›") { startSafely(ctx, Intent("android.settings.NOTIFICATION_SETTINGS")) }
        ActionLine("Screen timeout & always-on  ›") { startSafely(ctx, Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
        Text("To change the lock-screen picture, use Wallpaper › Phone wallpaper › Lock screen.", color = Sys.Dim, fontSize = 12.sp)
    }
}

@Composable
private fun ColumnScope.HomeTab(vm: LauncherViewModel, actions: HostActions, onEditName: () -> Unit, onClose: () -> Unit) {
    SystemPanel("You") {
        ActionLine("Name: ${vm.playerName}  ›") { onEditName() }
        ActionLine("Mode: ${nice(vm.modeOverride)}  ›") { vm.cycleMode() }
        Text("Auto switches to Work mode on weekdays 7am–6pm.", color = Sys.Dim, fontSize = 12.sp)
    }
    SystemPanel("Home layout") {
        Choices(HOME_LAYOUTS, vm.homeLayout) { vm.chooseLayout(it) }
        Text("Each layout has its own clock at the top. Classic shows a greeting and the clock widget instead.",
            color = Sys.Dim, fontSize = 12.sp)
        Label("Pull down on the home screen")
        Choices(listOf("NOTIFY" to "Notifications", "SEARCH" to "Search (iPhone)"), vm.pullDown) { vm.pickPullDown(it) }
        Toggle("App names under icons", on = vm.showLabels) { vm.toggleLabels() }
    }
    SystemPanel("Side sliders & edge panel") {
        Text("Swipe in from the right edge of the home screen for tools, split screen and favourites; from the left edge for controls.",
            color = Sys.Text, fontSize = 13.sp)
        Toggle("Edge panel over other apps", "A slim handle on the right edge of every app", vm.edgePanel) { vm.toggleEdgePanel() }
        Text("Split screen and screenshots use the “ASCEND screen lock” Accessibility switch (Settings › Lock).",
            color = Sys.Dim, fontSize = 12.sp)
    }
    SystemPanel("Navigation") {
        Label("Default travel mode")
        Choices(listOf("driving" to "🚗 Drive", "walking" to "🚶 Walk", "transit" to "🚆 Transit", "bicycling" to "🚲 Cycle"),
            vm.travelMode) { vm.pickTravelMode(it) }
    }
    SystemPanel("Arranging apps") {
        Text("• Hold a widget (or an empty spot) to arrange the home screen, then drag cards up or down.\n" +
            "• Hold an app and drag it to move it. Hold and let go for the app menu.\n" +
            "• App menu › “Add to / Remove from home screen”.\n" +
            "• Open a folder and tap ✎ to rename it.\n• Pull down on the home screen for notifications.",
            color = Sys.Text, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row { Chip("↕ Arrange home now", highlight = true) { vm.arranging = true; onClose() } }
    }
    SystemPanel("Default home") {
        ActionLine(if (vm.isDefaultHome) "✓ ASCEND is your home screen" else "Make ASCEND your home screen  ›") { actions.requestHome() }
        ActionLine("Show my weather location  ›") { actions.requestLocation() }
        ActionLine("Show my calendar  ›") { actions.requestCalendar() }
    }
}

@Composable
private fun ColumnScope.AboutTab(vm: LauncherViewModel) {
    SystemPanel("ASCEND") {
        Text("Version ${BuildConfig.VERSION_NAME}", color = Sys.Text, fontSize = 15.sp)
        Text("${vm.apps.size} apps · ${Themes.all.size} themes · ${IconStyler.styles.size} icon styles · ${FONTS.size} fonts",
            color = Sys.Dim, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Text("Weather by Open-Meteo. Headlines by BBC News. Wallpapers by Picsum.", color = Sys.Dim, fontSize = 12.sp)
    }
}
