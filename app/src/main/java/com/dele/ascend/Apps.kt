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

/** The built-in folders. You can also create your own folders inside the launcher. */
enum class AppGroup(val title: String) {
    MINE("My Builds"), DEV("Dev Tools"), AI("AI Tools"), GOOGLE("Google"), WORK("Work"), LEARN("Learn"),
    SOCIAL("Comms"), FINANCE("Finance"), TRAVEL("Travel"), SHOP("Shopping"), TOOLS("Tools"), FUN("Fun"), OTHER("Other")
}

enum class Mode { WORK, HOME }

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val folder: String,
    val icon: ImageBitmap,
) {
    val key: String get() = "$packageName/$activityName"
}

const val MAPS_PACKAGE = "com.google.android.apps.maps"

/** Sorts apps into folders automatically. You can override any app by long-pressing it. */
object Categorizer {
    // Checked in order: the first group whose keyword matches wins.
    private val rules: List<Pair<AppGroup, List<String>>> = listOf(
        // Web apps you installed from Chrome (your own builds) land here.
        AppGroup.MINE to listOf("webapk", "com.dele."),
        AppGroup.DEV to listOf("github", "gitlab", "termux", "vscode", "replit", "acode", "pydroid", "postman", "expo", "vercel", "supabase", "figma", "stackoverflow"),
        AppGroup.AI to listOf("claude", "anthropic", "chatgpt", "openai", "copilot", "perplexity", "deepseek", "grok"),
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
            "outlook", "teams", "office", "excel", "powerpoint", "slack", "atlas", "zoom", "linkedin",
            "authenticator", "adobe", "scanner", "pdf", "onedrive", "sharepoint", "indeed", "workday",
            "dropbox", "webex", "wps"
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
            "browser", "brave", "security", "compass", "recorder", "notes", "torch", "flashlight",
            "vpn", "tunnelbear", "cleaner", "installer", "miui", "xiaomi", "poco", "alexa"
        ),
    )

    fun categorize(pkg: String, label: String, info: ApplicationInfo?): AppGroup {
        val hay = "$pkg $label".lowercase()
        if (rules[0].second.any { hay.contains(it) }) return AppGroup.MINE
        // Everything made by Google goes into the Google folder.
        if (pkg.startsWith("com.google.") || pkg == "com.android.vending" || pkg == "com.android.chrome") return AppGroup.GOOGLE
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

/** Everything the icon painter needs to know about the current theme and your choices. */
data class IconLook(
    val style: String,
    val shape: String,
    val palette: List<Pair<Int, Int>>,
    val accent: Int,
    val accent2: Int,
    val panel: Int,
    val light: Boolean,
)

/**
 * Draws every app icon in one consistent shape and style.
 *  GLOSS    glossy tile in the theme's colours
 *  COLOUR   glossy tile in the app's own colour
 *  AURORA   every tile uses the theme's two accent colours
 *  GLASS    frosted glass tile
 *  OUTLINE  dark tile with an accent outline and accent symbol
 *  ORIGINAL the app's own icon, clipped to the chosen shape
 */
object IconStyler {
    val styles = listOf("GLOSS", "COLOUR", "AURORA", "GLASS", "OUTLINE", "ORIGINAL")
    val shapes = listOf("ROUNDED", "CIRCLE", "SQUARE")

    fun render(d: Drawable, px: Int, key: String, look: IconLook): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val size = px.toFloat()
        val rect = RectF(0f, 0f, size, size)
        val radius = size * when (look.shape) { "CIRCLE" -> 0.5f; "SQUARE" -> 0.16f; else -> 0.27f }
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        c.clipPath(path)
        // Adaptive icon layers are drawn 50% larger than the visible tile.
        val o = (size * 0.25f).toInt()
        val adaptive = d as? AdaptiveIconDrawable
        val mono = if (Build.VERSION.SDK_INT >= 33 && adaptive != null) adaptive.monochrome else null

        fun drawOriginal() {
            if (adaptive != null) {
                adaptive.background?.let { it.setBounds(-o, -o, px + o, px + o); it.draw(c) }
                adaptive.foreground?.let { it.setBounds(-o, -o, px + o, px + o); it.draw(c) }
            } else {
                d.setBounds(0, 0, px, px); d.draw(c)
            }
        }
        fun gloss() {
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(0f, 0f, 0f, size * 0.55f, 0x4DFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, size, size * 0.55f, paint)
            paint.shader = LinearGradient(0f, size * 0.7f, 0f, size, 0x00000000, 0x2E000000, Shader.TileMode.CLAMP)
            c.drawRect(0f, size * 0.7f, size, size, paint)
            paint.shader = null
        }
        fun outline(color: Int) {
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = size * 0.06f // half is clipped away, leaving a thin rim
            paint.color = color
            c.drawPath(path, paint)
            paint.style = Paint.Style.FILL
        }

        if (look.style == "ORIGINAL") { drawOriginal(); return bmp }
        // In COLOUR style, apps without a simple symbol keep their own artwork under the gloss.
        if (look.style == "COLOUR" && mono == null) { drawOriginal(); gloss(); return bmp }

        var glyph = Color.WHITE
        when (look.style) {
            "COLOUR" -> {
                val base = dominant(d)
                paint.shader = LinearGradient(0f, 0f, 0f, size, shade(base, 1.22f), shade(base, 0.82f), Shader.TileMode.CLAMP)
            }
            "AURORA" -> paint.shader = LinearGradient(0f, 0f, size, size, look.accent, look.accent2, Shader.TileMode.CLAMP)
            "GLASS" -> {
                paint.shader = null
                paint.color = if (look.light) 0xCCFFFFFF.toInt() else 0x3DFFFFFF
                if (look.light) glyph = look.accent
            }
            "OUTLINE" -> {
                paint.shader = null
                paint.color = look.panel
                glyph = look.accent
            }
            else -> {
                val (top, bottom) = look.palette[Math.floorMod(key.hashCode(), look.palette.size)]
                paint.shader = LinearGradient(0f, 0f, 0f, size, top, bottom, Shader.TileMode.CLAMP)
            }
        }
        c.drawRect(rect, paint)
        paint.shader = null

        when {
            mono != null -> {
                val m = mono.mutate()
                m.setTint(glyph)
                val mo = (size * 0.20f).toInt()
                m.setBounds(-mo, -mo, px + mo, px + mo); m.draw(c)
            }
            adaptive != null -> {
                val fg = adaptive.foreground
                if (fg != null) { fg.setBounds(-o, -o, px + o, px + o); fg.draw(c) } else drawOriginal()
            }
            else -> {
                val inset = (size * 0.13f).toInt()
                d.setBounds(inset, inset, px - inset, px - inset); d.draw(c)
            }
        }

        when (look.style) {
            "GLASS" -> outline(if (look.light) 0x33000000 else 0x80FFFFFF.toInt())
            "OUTLINE" -> outline(look.accent)
            else -> gloss()
        }
        return bmp
    }

    /** The app icon's own main colour, kept in a range where a white symbol stays readable. */
    private fun dominant(d: Drawable): Int {
        val n = 24
        val small = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, n, n); d.draw(Canvas(small))
        var r = 0f; var g = 0f; var b = 0f; var total = 0f
        val hsv = FloatArray(3)
        for (y in 0 until n) for (x in 0 until n) {
            val p = small.getPixel(x, y)
            if (Color.alpha(p) < 128) continue
            Color.colorToHSV(p, hsv)
            val w = hsv[1] * hsv[2] + 0.02f
            r += Color.red(p) * w; g += Color.green(p) * w; b += Color.blue(p) * w; total += w
        }
        small.recycle()
        if (total <= 0f) return 0xFF5B6B80.toInt()
        Color.colorToHSV(Color.rgb((r / total).toInt(), (g / total).toInt(), (b / total).toInt()), hsv)
        hsv[2] = hsv[2].coerceIn(0.38f, 0.78f)
        return Color.HSVToColor(hsv)
    }

    private fun shade(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )
}

class AppRepository(private val context: Context) {

    fun loadApps(look: IconLook, folderOverride: (String) -> String?): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val infos = pm.queryIntentActivities(intent, 0)
        val px = (72 * context.resources.displayMetrics.density).toInt()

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
                        folder = folderOverride(ai.packageName)
                            ?: Categorizer.categorize(ai.packageName, label, ai.applicationInfo).title,
                        icon = IconStyler.render(ri.loadIcon(pm), px, key, look).asImageBitmap(),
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
