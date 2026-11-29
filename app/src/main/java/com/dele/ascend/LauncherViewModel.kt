package com.dele.ascend

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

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
    var isDefaultHome by mutableStateOf(true)
    var systemMessage by mutableStateOf<String?>(null)
    var homeSignal by mutableIntStateOf(0)
    private var pinsVersion by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshApps() }
    }

    init {
        refreshApps()
        refreshDay()
        checkForUpdate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
    }

    fun refreshApps() {
        viewModelScope.launch {
            apps = withContext(Dispatchers.IO) { repo.loadApps { prefs.groupOverride(it) } }
        }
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
        var msg = "Quest complete: ${q.title}   +${q.xp} XP"
        var gained = q.xp
        if (todaysQuests.all { it.id in done }) {
            gained += 50
            prefs.streak = prefs.streak + 1
            prefs.lastClearDate = LocalDate.now().toString()
            streak = prefs.streak
            msg = "Daily Quest cleared. Bonus +50 XP. Streak: $streak days"
        }
        val before = Leveling.level(xp)
        xp += gained
        prefs.xp = xp
        val after = Leveling.level(xp)
        if (after > before) msg = "LEVEL UP. You have reached Level $after."
        systemMessage = msg
    }

    fun rename(name: String) {
        val clean = name.trim().take(16).ifEmpty { "DELE" }.uppercase()
        prefs.playerName = clean
        playerName = clean
    }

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

    /** Your pinned apps for this mode, or your most-used apps from the right groups. */
    fun loadout(mode: Mode): List<AppEntry> {
        @Suppress("UNUSED_VARIABLE") val v = pinsVersion // re-read when pins change
        val pins = prefs.pins(mode)
        val pinned = apps.filter { it.key in pins }
        if (pinned.isNotEmpty()) return pinned.take(12)
        val groups = if (mode == Mode.WORK) setOf(AppGroup.WORK, AppGroup.TOOLS)
        else setOf(AppGroup.SOCIAL, AppGroup.FUN, AppGroup.LEARN)
        return apps.filter { it.group in groups }.sortedByDescending { prefs.usage(it.key) }.take(8)
    }

    fun isPinned(mode: Mode, app: AppEntry): Boolean {
        @Suppress("UNUSED_VARIABLE") val v = pinsVersion
        return app.key in prefs.pins(mode)
    }

    fun togglePin(mode: Mode, app: AppEntry) {
        prefs.togglePin(mode, app.key)
        pinsVersion++
    }

    fun setGroup(app: AppEntry, group: AppGroup) {
        prefs.setGroupOverride(app.packageName, group)
        apps = apps.map { if (it.packageName == app.packageName) it.copy(group = group) else it }
    }

    /** Smart search: prefix > word start > contains > initials ("wa" -> WhatsApp, "gm" -> Google Maps). */
    fun search(query: String, group: AppGroup?): List<AppEntry> {
        val base = if (group == null) apps else apps.filter { it.group == group }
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
