package com.dele.ascend

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

enum class AppGroup(val title: String) {
    MINE("MY BUILDS"), WORK("WORK"), LEARN("LEARN"), AI("AI TOOLS"), SOCIAL("COMMS"),
    FINANCE("FINANCE"), TRAVEL("TRAVEL"), SHOP("SHOPPING"), TOOLS("TOOLS"), FUN("FUN"), OTHER("OTHER")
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

/** Sorts apps into folders automatically. You can override any app by long-pressing it. */
object Categorizer {
    // Checked in order: the first group whose keyword matches wins.
    private val rules: List<Pair<AppGroup, List<String>>> = listOf(
        // Web apps you installed from Chrome (your own builds) land here.
        AppGroup.MINE to listOf("webapk", "com.dele."),
        AppGroup.AI to listOf("claude", "anthropic", "chatgpt", "openai", "gemini", "bard", "copilot", "perplexity", "deepseek", "grok"),
        AppGroup.FINANCE to listOf(
            "bank", "monzo", "revolut", "lemfi", "paypal", "wallet", "moneybox", "trading", "binance",
            "coinbase", "klarna", "barclays", "lloyds", "hsbc", "natwest", "santander", "starling",
            "transferwise", "com.wise", "worldremit", "sendwave", "taptap", "finance"
        ),
        AppGroup.SHOP to listOf(
            "temu", "amazon.mshop", "ebay", "aliexpress", "shein", "vinted", "argos", "com.hm", "tesco",
            "asda", "aldi", "lidl", "shopping", "sainsbury", "morrisons", "justeat", "deliveroo", "ubereats"
        ),
        AppGroup.TRAVEL to listOf(
            "maps", "uber", "bolt", "flix", "trainline", "rail", "booking", "waze", "airbnb", "ryanair",
            "easyjet", "nationalexpress", "skyscanner", "citymapper", "charge", "zap", "volkswagen"
        ),
        AppGroup.WORK to listOf(
            "outlook", "teams", "office", "excel", "powerpoint", "slack", "atlas", "zoom", "apps.docs",
            "sheets", "slides", "gmail", "calendar", "linkedin", "authenticator", "adobe", "scanner",
            "pdf", "onedrive", "sharepoint", "indeed", "workday", "dropbox", "webex", "wps", "github"
        ),
        AppGroup.LEARN to listOf(
            "duolingo", "coursera", "udemy", "kindle", "books", "khan", "notion", "anki", "audible",
            "skillshare", "edx", "quizlet", "dictionary", "translate", "news", "medium", "theory",
            "driving", "bbc", "cnn"
        ),
        AppGroup.SOCIAL to listOf(
            "whatsapp", "messenger", "facebook", "instagram", "telegram", "signal", "dialer", "phone",
            "contacts", "messag", "mms", "snapchat", "twitter", "threads", "discord", "viber", "skype", "yolla"
        ),
        AppGroup.FUN to listOf(
            "youtube", "netflix", "crunchyroll", "spotify", "game", "music", "prime", "tiktok", "disney",
            "twitch", "anime", "player", "podcast", "steam", "playstation", "xbox", "nintendo", "vlc", "video"
        ),
        AppGroup.TOOLS to listOf(
            "settings", "camera", "clock", "calculator", "files", "gallery", "photos", "weather",
            "chrome", "browser", "brave", "security", "compass", "recorder", "notes", "torch",
            "flashlight", "vpn", "tunnelbear", "cleaner", "vending", "installer", "miui", "xiaomi", "poco", "alexa"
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
            ApplicationInfo.CATEGORY_MAPS -> AppGroup.TRAVEL
            ApplicationInfo.CATEGORY_IMAGE -> AppGroup.TOOLS
            ApplicationInfo.CATEGORY_NEWS -> AppGroup.LEARN
            else -> AppGroup.OTHER
        }
    }
}

/**
 * Draws every app icon in one consistent shape.
 * With a palette: a glossy gradient tile in the theme's colours, with the app's symbol on top.
 * Without: the app's original icon, just clipped to the same rounded shape.
 */
object IconStyler {
    fun render(d: Drawable, px: Int, key: String, palette: List<Pair<Int, Int>>?): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val size = px.toFloat()
        val rect = RectF(0f, 0f, size, size)
        val path = Path().apply { addRoundRect(rect, size * 0.27f, size * 0.27f, Path.Direction.CW) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        c.clipPath(path)
        // Adaptive icon layers are drawn 50% larger than the visible tile.
        val o = (size * 0.25f).toInt()

        if (palette.isNullOrEmpty()) {
            if (d is AdaptiveIconDrawable) {
                d.background?.let { it.setBounds(-o, -o, px + o, px + o); it.draw(c) }
                d.foreground?.let { it.setBounds(-o, -o, px + o, px + o); it.draw(c) }
            } else {
                d.setBounds(0, 0, px, px); d.draw(c)
            }
            return bmp
        }

        val (top, bottom) = palette[Math.floorMod(key.hashCode(), palette.size)]
        paint.shader = LinearGradient(0f, 0f, 0f, size, top, bottom, Shader.TileMode.CLAMP)
        c.drawRect(rect, paint)

        val mono = if (Build.VERSION.SDK_INT >= 33 && d is AdaptiveIconDrawable) d.monochrome else null
        when {
            mono != null -> {
                val m = mono.mutate()
                m.setTint(Color.WHITE)
                val mo = (size * 0.20f).toInt()
                m.setBounds(-mo, -mo, px + mo, px + mo); m.draw(c)
            }
            d is AdaptiveIconDrawable -> {
                val fg = d.foreground
                if (fg != null) { fg.setBounds(-o, -o, px + o, px + o); fg.draw(c) }
                else { d.setBounds(0, 0, px, px); d.draw(c) }
            }
            else -> {
                val inset = (size * 0.13f).toInt()
                d.setBounds(inset, inset, px - inset, px - inset); d.draw(c)
            }
        }

        // Glass highlight on the top half and a soft shade at the bottom.
        paint.shader = LinearGradient(0f, 0f, 0f, size * 0.55f, 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, size, size * 0.55f, paint)
        paint.shader = LinearGradient(0f, size * 0.7f, 0f, size, 0x00000000, 0x33000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, size * 0.7f, size, size, paint)
        return bmp
    }
}

class AppRepository(private val context: Context) {

    fun loadApps(palette: List<Pair<Int, Int>>?, groupOverride: (String) -> AppGroup?): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val infos = pm.queryIntentActivities(intent, 0)
        val px = (60 * context.resources.displayMetrics.density).toInt()

        return infos.asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { ri ->
                runCatching {
                    val ai = ri.activityInfo
                    val label = ri.loadLabel(pm).toString()
                    val key = "${ai.packageName}/${ai.name}"
                    AppEntry(
                        label = label,
                        packageName = ai.packageName,
                        activityName = ai.name,
                        group = groupOverride(ai.packageName)
                            ?: Categorizer.categorize(ai.packageName, label, ai.applicationInfo),
                        icon = IconStyler.render(ri.loadIcon(pm), px, key, palette).asImageBitmap(),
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
