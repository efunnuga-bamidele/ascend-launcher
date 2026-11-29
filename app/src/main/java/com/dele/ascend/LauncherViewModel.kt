package com.dele.ascend

import android.app.ActivityManager
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dele.ascend.ui.Sys
import com.dele.ascend.ui.Themes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

data class Task(val text: String, val done: Boolean)
data class Place(val name: String, val address: String)
data class DeviceStats(val battery: Int, val ramUsed: Float, val storageUsed: Float, val storageFreeGb: Int)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    val prefs = Prefs(app)

    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var xp by mutableIntStateOf(prefs.xp)
        private set
    var streak by mutableIntStateOf(prefs.streak)
        private set
    var playerName by mutableStateOf(prefs.playerName)
        private set
    var modeOverride by mutableStateOf(prefs.modeOverride)
        private set
    var todaysQuests by mutableStateOf(QuestBook.today(LocalDate.now()))
        private set
    var questDone by mutableStateOf(prefs.questDone)
        private set
    var update by mutableStateOf<UpdateInfo?>(null)
        private set
    var weather by mutableStateOf<Weather?>(null)
        private set
    var agenda by mutableStateOf<List<AgendaItem>?>(null)
        private set
    var weatherPlace by mutableStateOf(prefs.lastPlace)
        private set
    var locationAllowed by mutableStateOf(true)
        private set
    var news by mutableStateOf<List<Headline>>(emptyList())
        private set
    var newsTopic by mutableIntStateOf(prefs.newsTopic)
        private set
    var city2 by mutableStateOf(prefs.city2)
        private set
    var coverStyle by mutableStateOf(prefs.coverStyle)
        private set
    var showCover by mutableStateOf(false)
    var art by mutableIntStateOf(prefs.art)
        private set
    var iconStyle by mutableStateOf(prefs.iconStyle)
        private set
    var iconShape by mutableStateOf(prefs.iconShape)
        private set
    var wallpaperMode by mutableStateOf(prefs.wallpaperMode)
        private set
    var wallpapers by mutableStateOf<List<ImageBitmap>>(emptyList())
        private set
    var slide by mutableIntStateOf(0)
    var hidden by mutableStateOf(prefs.hiddenWidgets)
        private set
    var customFolders by mutableStateOf(prefs.customFolders)
        private set
    var tasks by mutableStateOf(prefs.tasks.map { Task(it.substringAfter('|'), it.startsWith("1|")) })
        private set
    var places by mutableStateOf(prefs.places.map { Place(it.substringBefore('|'), it.substringAfter('|')) })
        private set
    var focusEndAt by mutableLongStateOf(prefs.focusEndAt)
        private set
    var focusMinutes by mutableIntStateOf(prefs.focusMinutes)
        private set
    var isDefaultHome by mutableStateOf(true)
    var systemMessage by mutableStateOf<String?>(null)
    var homeSignal by mutableIntStateOf(0)
    private var pinsVersion by mutableIntStateOf(0)
    private var lastWeatherAt = 0L
    private var lastNewsAt = 0L
    private var askedForFix = false

    /** After the screen has been off, greet you with the cover screen (if you turned it on). */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { if (coverStyle != "OFF") showCover = true }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshApps() }
    }

    init {
        Sys.theme = Themes.byId(prefs.themeId)
        Sys.iconSize = prefs.iconSize
        refreshApps()
        refreshNews()
        refreshDay()
        refreshWeather()
        refreshAgenda()
        loadWallpapers()
        checkForUpdate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(app, screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
        runCatching { getApplication<Application>().unregisterReceiver(screenReceiver) }
    }

    fun refreshApps() {
        val t = Sys.theme
        val look = IconLook(
            style = iconStyle, shape = iconShape,
            palette = t.icons.map { it.first.toArgb() to it.second.toArgb() },
            accent = t.accent.toArgb(), accent2 = t.accent2.toArgb(), panel = t.panel.toArgb(), light = t.light,
        )
        viewModelScope.launch {
            apps = withContext(Dispatchers.IO) { repo.loadApps(look) { prefs.folderOverride(it) } }
        }
    }

    // ── Look & feel ──────────────────────────────────────────────

    fun setTheme(id: String) {
        prefs.themeId = id
        Sys.theme = Themes.byId(id)
        refreshApps()
    }

    fun cycleIconStyle() {
        iconStyle = IconStyler.styles[(IconStyler.styles.indexOf(iconStyle) + 1) % IconStyler.styles.size]
        prefs.iconStyle = iconStyle
        refreshApps()
    }

    fun cycleIconShape() {
        iconShape = IconStyler.shapes[(IconStyler.shapes.indexOf(iconShape) + 1) % IconStyler.shapes.size]
        prefs.iconShape = iconShape
        refreshApps()
    }

    fun cycleWallpaperMode() {
        val modes = listOf("SYSTEM", "THEME", "PAGES", "SLIDESHOW", "HIDDEN")
        wallpaperMode = modes[(modes.indexOf(wallpaperMode) + 1) % modes.size]
        prefs.wallpaperMode = wallpaperMode
    }

    /** Called after you pick images. Keeps permission to read them after a reboot. */
    fun setWallpaperImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val cr = getApplication<Application>().contentResolver
        val picked = uris.take(8)
        picked.forEach { runCatching { cr.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        prefs.wallpaperUris = picked.map { it.toString() }
        if (wallpaperMode == "SYSTEM" || wallpaperMode == "HIDDEN") {
            wallpaperMode = "PAGES"; prefs.wallpaperMode = wallpaperMode
        }
        loadWallpapers()
        systemMessage = "${picked.size} wallpaper image(s) selected"
    }

    private fun loadWallpapers() {
        val uris = prefs.wallpaperUris
        if (uris.isEmpty()) { wallpapers = emptyList(); return }
        val cr = getApplication<Application>().contentResolver
        viewModelScope.launch {
            wallpapers = withContext(Dispatchers.IO) {
                uris.mapNotNull { s ->
                    runCatching {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, Uri.parse(s))) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            // Shrink big photos so they do not eat the phone's memory.
                            val longest = maxOf(info.size.width, info.size.height)
                            var sample = 1
                            while (longest / sample > 2200) sample *= 2
                            decoder.setTargetSampleSize(sample)
                        }.asImageBitmap()
                    }.getOrNull()
                }
            }
        }
    }

    fun toggleWidget(id: String) {
        hidden = if (id in hidden) hidden - id else hidden + id
        prefs.hiddenWidgets = hidden
    }

    /** Weather for wherever the phone is (town level), falling back to the last known place. */
    fun refreshWeather(force: Boolean = false) {
        val ctx = getApplication<Application>()
        locationAllowed = Locator.allowed(ctx)
        val now = System.currentTimeMillis()
        if (!force && now - lastWeatherAt < 30 * 60_000L) return
        lastWeatherAt = now
        viewModelScope.launch {
            val (w, place) = withContext(Dispatchers.IO) {
                val fix = Locator.lastKnown(ctx)
                val lat = fix?.first ?: prefs.lastLat
                val lon = fix?.second ?: prefs.lastLon
                val place = if (fix != null) Locator.placeName(ctx, lat, lon) ?: prefs.lastPlace else prefs.lastPlace
                if (fix != null) { prefs.lastLat = lat; prefs.lastLon = lon; prefs.lastPlace = place }
                WeatherApi.fetch(lat, lon) to place
            }
            if (w != null) { weather = w; weatherPlace = place } else lastWeatherAt = 0L
        }
        if (locationAllowed && !askedForFix) {
            askedForFix = true
            Locator.requestFresh(ctx) { refreshWeather(force = true) }
        }
    }

    fun refreshNews(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNewsAt < 30 * 60_000L) return
        lastNewsAt = now
        val path = NewsApi.topics[newsTopic % NewsApi.topics.size].second
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { NewsApi.fetch(path) }
            if (list.isNotEmpty()) news = list else lastNewsAt = 0L
        }
    }

    fun cycleNewsTopic() {
        newsTopic = (newsTopic + 1) % NewsApi.topics.size
        prefs.newsTopic = newsTopic
        news = emptyList()
        refreshNews(force = true)
    }

    fun cycleCity2() {
        val zones = listOf("Africa/Lagos", "Europe/London", "Europe/Lisbon", "America/New_York", "Asia/Dubai", "Asia/Tokyo")
        city2 = zones[(zones.indexOf(city2) + 1) % zones.size]
        prefs.city2 = city2
    }

    fun cycleIconSize() {
        val sizes = listOf(48, 56, 64, 72)
        Sys.iconSize = sizes[(sizes.indexOf(Sys.iconSize) + 1) % sizes.size]
        prefs.iconSize = Sys.iconSize
    }

    fun cycleArt() {
        art = if (art >= 3) -1 else art + 1
        prefs.art = art
    }

    fun cycleCover() {
        val styles = listOf("OFF", "CLOCK", "STATUS", "FOCUS")
        coverStyle = styles[(styles.indexOf(coverStyle) + 1) % styles.size]
        prefs.coverStyle = coverStyle
    }

    fun refreshAgenda() {
        val ctx = getApplication<Application>()
        viewModelScope.launch { agenda = withContext(Dispatchers.IO) { Agenda.upcoming(ctx) } }
    }

    fun deviceStats(): DeviceStats {
        val ctx = getApplication<Application>()
        val battery = ctx.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
        val mem = ActivityManager.MemoryInfo()
        ctx.getSystemService(ActivityManager::class.java)?.getMemoryInfo(mem)
        val ram = if (mem.totalMem > 0) 1f - mem.availMem.toFloat() / mem.totalMem else 0f
        val fs = StatFs(Environment.getDataDirectory().path)
        val total = fs.totalBytes.toFloat().coerceAtLeast(1f)
        return DeviceStats(battery, ram, 1f - fs.availableBytes / total, (fs.availableBytes / 1_073_741_824L).toInt())
    }

    // ── Productivity widgets ─────────────────────────────────────

    private fun saveTasks(v: List<Task>) {
        tasks = v
        prefs.tasks = v.map { (if (it.done) "1|" else "0|") + it.text }
    }

    fun addTask(text: String) {
        val t = text.trim().replace("\n", " ")
        if (t.isNotEmpty()) saveTasks(tasks + Task(t, false))
    }

    fun toggleTask(index: Int) {
        val t = tasks.getOrNull(index) ?: return
        saveTasks(tasks.toMutableList().also { it[index] = t.copy(done = !t.done) })
        if (!t.done) gainXp(5, "Task done: ${t.text}")
    }

    fun removeTask(index: Int) {
        if (index in tasks.indices) saveTasks(tasks.filterIndexed { i, _ -> i != index })
    }

    fun clearDoneTasks() = saveTasks(tasks.filter { !it.done })

    fun addPlace(name: String, address: String) {
        val n = name.trim().replace("|", " ")
        val a = address.trim().replace("\n", " ")
        if (n.isEmpty() || a.isEmpty()) return
        places = places + Place(n, a)
        prefs.places = places.map { "${it.name}|${it.address}" }
    }

    fun removePlace(p: Place) {
        places = places - p
        prefs.places = places.map { "${it.name}|${it.address}" }
    }

    fun cycleFocusMinutes() {
        focusMinutes = when (focusMinutes) { 15 -> 25; 25 -> 45; 45 -> 60; else -> 15 }
        prefs.focusMinutes = focusMinutes
    }

    fun startFocus() {
        focusEndAt = System.currentTimeMillis() + focusMinutes * 60_000L
        prefs.focusEndAt = focusEndAt
        systemMessage = "Focus session started: $focusMinutes minutes"
    }

    fun stopFocus(completed: Boolean) {
        if (focusEndAt == 0L) return
        focusEndAt = 0L
        prefs.focusEndAt = 0L
        if (completed) gainXp(20, "Focus session complete. Well done.")
    }

    // ── Quests, XP and levels ────────────────────────────────────

    private fun gainXp(amount: Int, message: String) {
        val before = Leveling.level(xp)
        xp += amount
        prefs.xp = xp
        val after = Leveling.level(xp)
        systemMessage = if (after > before) "LEVEL UP. You have reached Level $after." else "$message   +$amount XP"
    }

    /** Resets quests at midnight and keeps the streak honest. */
    fun refreshDay() {
        val today = LocalDate.now()
        if (prefs.questDate != today.toString()) {
            prefs.questDate = today.toString()
            prefs.questDone = emptySet()
            val last = prefs.lastClearDate
            if (last.isNotEmpty() && last != today.minusDays(1).toString() && last != today.toString()) {
                prefs.streak = 0
            }
            clearDoneTasks()
        }
        streak = prefs.streak
        questDone = prefs.questDone
        todaysQuests = QuestBook.today(today)
    }

    fun completeQuest(q: Quest) {
        if (q.id in questDone) return
        val done = questDone + q.id
        prefs.questDone = done
        questDone = done
        if (todaysQuests.all { it.id in done }) {
            prefs.streak = prefs.streak + 1
            prefs.lastClearDate = LocalDate.now().toString()
            streak = prefs.streak
            gainXp(q.xp + 50, "Daily Quest cleared. Streak: $streak days")
        } else {
            gainXp(q.xp, "Quest complete: ${q.title}")
        }
    }

    fun rename(name: String) {
        val clean = name.trim().take(16).ifEmpty { "DELE" }.uppercase()
        prefs.playerName = clean
        playerName = clean
    }

    // ── Modes, loadout, dock and folders ─────────────────────────

    fun currentMode(now: LocalDateTime): Mode = when (modeOverride) {
        "WORK" -> Mode.WORK
        "HOME" -> Mode.HOME
        else -> if (now.dayOfWeek.value in 1..5 && now.hour in 7..17) Mode.WORK else Mode.HOME
    }

    fun cycleMode() {
        modeOverride = when (modeOverride) { "AUTO" -> "WORK"; "WORK" -> "HOME"; else -> "AUTO" }
        prefs.modeOverride = modeOverride
        systemMessage = "Mode set to $modeOverride"
    }

    fun launch(app: AppEntry) {
        prefs.bumpUsage(app.key)
        repo.launch(app)
    }

    /** Your pinned apps for this mode, or your most-used apps from the right folders. */
    fun loadout(mode: Mode): List<AppEntry> {
        @Suppress("UNUSED_VARIABLE") val v = pinsVersion // re-read when pins change
        val pins = prefs.pins(mode)
        val pinned = apps.filter { it.key in pins }
        if (pinned.isNotEmpty()) return pinned.take(12)
        val groups = if (mode == Mode.WORK) setOf(AppGroup.WORK, AppGroup.MINE, AppGroup.TOOLS, AppGroup.TRAVEL)
        else setOf(AppGroup.SOCIAL, AppGroup.FUN, AppGroup.LEARN, AppGroup.AI)
        val titles = groups.map { it.title }.toSet()
        return apps.filter { it.folder in titles }.sortedByDescending { prefs.usage(it.key) }.take(8)
    }

    /** The row of apps on the first screen: Maps first, then the best of your loadout. */
    fun quickRow(mode: Mode): List<AppEntry> {
        val maps = apps.firstOrNull { it.packageName == MAPS_PACKAGE }
        return (listOfNotNull(maps) + loadout(mode).filter { it.packageName != MAPS_PACKAGE }).take(4)
    }

    fun isPinned(mode: Mode, app: AppEntry): Boolean {
        @Suppress("UNUSED_VARIABLE") val v = pinsVersion
        return app.key in prefs.pins(mode)
    }

    fun togglePin(mode: Mode, app: AppEntry) {
        prefs.togglePin(mode, app.key)
        pinsVersion++
    }

    /** Up to 5 apps along the bottom of every page. */
    fun dock(): List<AppEntry> {
        @Suppress("UNUSED_VARIABLE") val v = pinsVersion
        val saved = prefs.dock
        if (saved.isNotEmpty()) {
            val byKey = apps.associateBy { it.key }
            return saved.mapNotNull { byKey[it] }.take(5)
        }
        val wanted = listOf(
            listOf("dialer", "contacts", "phone"), listOf("messaging", "mms", "messag"),
            listOf("chrome", "browser"), listOf("whatsapp"), listOf("camera"),
        )
        return wanted.mapNotNull { keys ->
            keys.firstNotNullOfOrNull { k -> apps.firstOrNull { it.packageName.lowercase().contains(k) } }
        }.distinctBy { it.key }
    }

    fun inDock(app: AppEntry): Boolean = dock().any { it.key == app.key }

    fun toggleDock(app: AppEntry) {
        val cur = dock().map { it.key }
        val next = when {
            app.key in cur -> cur - app.key
            cur.size >= 5 -> { systemMessage = "Dock is full. Remove one app first."; return }
            else -> cur + app.key
        }
        prefs.dock = next
        pinsVersion++
    }

    /** Every folder name: yours first, then the built-in ones. */
    fun folderNames(): List<String> = (customFolders + AppGroup.entries.map { it.title }).distinct()

    /** Folders to show: your own (even when empty), then built-in ones that contain apps. */
    fun folders(): List<Pair<String, List<AppEntry>>> {
        val byFolder = apps.groupBy { it.folder }
        return folderNames().map { it to (byFolder[it] ?: emptyList()) }
            .filter { it.second.isNotEmpty() || it.first in customFolders }
    }

    fun appsIn(folder: String): List<AppEntry> = apps.filter { it.folder == folder }

    fun addFolder(name: String): Boolean {
        val n = name.trim().replace("\n", " ").take(24)
        if (n.isEmpty() || folderNames().any { it.equals(n, ignoreCase = true) }) return false
        customFolders = customFolders + n
        prefs.customFolders = customFolders
        return true
    }

    /** Deletes one of your folders. Its apps go back to their automatic folders. */
    fun deleteFolder(name: String) {
        appsIn(name).forEach { prefs.setFolderOverride(it.packageName, null) }
        customFolders = customFolders - name
        prefs.customFolders = customFolders
        refreshApps()
    }

    /** Moves an app into a folder, or back to its automatic folder when [folder] is null. */
    fun setFolder(app: AppEntry, folder: String?) {
        prefs.setFolderOverride(app.packageName, folder)
        if (folder == null) refreshApps()
        else apps = apps.map { if (it.packageName == app.packageName) it.copy(folder = folder) else it }
    }

    /** Smart search: prefix > word start > contains > initials ("wa" -> WhatsApp, "gm" -> Google Maps). */
    fun search(query: String, folder: String?): List<AppEntry> {
        val base = if (folder == null) apps else apps.filter { it.folder == folder }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.mapNotNull { a ->
            val label = a.label.lowercase()
            val words = label.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
            val initials = words.joinToString("") { it.take(1) }
            val score = when {
                label.startsWith(q) -> 0
                words.any { it.startsWith(q) } -> 1
                label.contains(q) -> 2
                initials.startsWith(q) -> 3
                a.packageName.lowercase().contains(q) -> 4
                else -> -1
            }
            if (score < 0) null else a to score
        }.sortedWith(compareBy<Pair<AppEntry, Int>> { it.second }.thenByDescending { prefs.usage(it.first.key) })
            .map { it.first }
    }

    private fun checkForUpdate() {
        val repoName = BuildConfig.UPDATE_REPO
        if (repoName.isBlank()) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { Updater.fetchLatest(repoName) }
            if (info != null && info.versionCode > BuildConfig.VERSION_CODE) update = info
        }
    }
}
