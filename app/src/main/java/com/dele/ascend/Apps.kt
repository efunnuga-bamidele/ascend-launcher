package com.dele.ascend

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

enum class AppGroup(val title: String) {
    WORK("WORK"), LEARN("LEARN"), SOCIAL("SOCIAL"), TOOLS("TOOLS"), FUN("FUN"), OTHER("OTHER")
}

enum class Mode { WORK, HOME }

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val group: AppGroup,
    val icon: ImageBitmap,
) {
    val key: String get() = "$packageName/$activityName"
}

/** Sorts apps into groups automatically. You can override any app by long-pressing it. */
object Categorizer {
    // Checked in order: the first group whose keyword matches wins.
    private val rules: List<Pair<AppGroup, List<String>>> = listOf(
        AppGroup.WORK to listOf(
            "outlook", "teams", "office", "microsoft.office.word", "excel", "powerpoint", "slack",
            "atlas", "zoom", "apps.docs", "sheets", "slides", "gmail", "calendar", "linkedin",
            "authenticator", "adobe", "scanner", "pdf", "onedrive", "sharepoint", "indeed",
            "workday", "dropbox", "webex"
        ),
        AppGroup.LEARN to listOf(
            "duolingo", "coursera", "udemy", "kindle", "books", "khan", "notion", "claude",
            "chatgpt", "gemini", "anki", "audible", "skillshare", "edx", "quizlet", "dictionary",
            "translate", "news", "medium", "theory", "driving", "github"
        ),
        AppGroup.SOCIAL to listOf(
            "whatsapp", "messenger", "facebook", "instagram", "telegram", "signal", "dialer",
            "phone", "contacts", "messag", "mms", "snapchat", "twitter", "threads", "discord",
            "viber", "skype"
        ),
        AppGroup.FUN to listOf(
            "youtube", "netflix", "crunchyroll", "spotify", "game", "music", "prime", "tiktok",
            "disney", "twitch", "anime", "player", "podcast", "steam", "playstation", "xbox"
        ),
        AppGroup.TOOLS to listOf(
            "settings", "camera", "clock", "calculator", "files", "gallery", "photos", "maps",
            "weather", "bank", "wallet", "pay", "chrome", "browser", "security", "waze", "charge",
            "zap", "trainline", "uber", "bolt", "compass", "recorder", "notes", "torch",
            "flashlight", "vpn", "cleaner", "miui", "xiaomi", "poco", "volkswagen"
        ),
    )

    fun categorize(pkg: String, label: String, info: ApplicationInfo?): AppGroup {
        val hay = "$pkg $label".lowercase()
        for ((group, keys) in rules) if (keys.any { hay.contains(it) }) return group
        return when (info?.category) {
            ApplicationInfo.CATEGORY_GAME,
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO -> AppGroup.FUN
            ApplicationInfo.CATEGORY_SOCIAL -> AppGroup.SOCIAL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppGroup.WORK
            ApplicationInfo.CATEGORY_MAPS,
            ApplicationInfo.CATEGORY_IMAGE -> AppGroup.TOOLS
            ApplicationInfo.CATEGORY_NEWS -> AppGroup.LEARN
            else -> AppGroup.OTHER
        }
    }
}

class AppRepository(private val context: Context) {

    fun loadApps(groupOverride: (String) -> AppGroup?): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val infos = pm.queryIntentActivities(intent, 0)
        val px = (48 * context.resources.displayMetrics.density).toInt()

        return infos.asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { ri ->
                runCatching {
                    val ai = ri.activityInfo
                    val label = ri.loadLabel(pm).toString()
                    AppEntry(
                        label = label,
                        packageName = ai.packageName,
                        activityName = ai.name,
                        group = groupOverride(ai.packageName)
                            ?: Categorizer.categorize(ai.packageName, label, ai.applicationInfo),
                        icon = ri.loadIcon(pm).toBitmap(px, px).asImageBitmap(),
                    )
                }.getOrNull()
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launch(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { context.startActivity(intent) }
    }
}
