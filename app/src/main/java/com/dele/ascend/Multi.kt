package com.dele.ascend

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.tools.EngineeringTool
import com.dele.ascend.tools.ToolsMenu
import com.dele.ascend.tools.toolTitle
import com.dele.ascend.ui.Backdrop
import com.dele.ascend.ui.Chip
import com.dele.ascend.ui.Sys
import com.dele.ascend.ui.Themes

/** How a tool or app is opened from ASCEND. */
enum class OpenMode { FULL, SPLIT, FLOAT }

/**
 * Two apps at once. Android doesn't let a launcher start split screen directly, so ASCEND opens the
 * first app, asks Android to split it (through the ASCEND screen-lock accessibility switch), then opens
 * the second app in the other half.
 */
object Splitter {
    private val main = Handler(Looper.getMainLooper())

    fun launchIntentFor(ctx: Context, key: String): Intent? {
        val pkg = key.substringBefore('/')
        val act = key.substringAfter('/', "")
        return if (act.isNotBlank()) Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(pkg, act))
        else ctx.packageManager.getLaunchIntentForPackage(pkg)
    }

    fun toolIntent(ctx: Context, tool: String?): Intent =
        Intent(ctx, ToolActivity::class.java).putExtra(ToolActivity.EXTRA_TOOL, tool)

    private fun Intent.fresh() = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun Intent.beside() =
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)

    /** Opens [first] and [second] side by side. Returns false if the accessibility switch is off. */
    fun pair(ctx: Context, first: Intent, second: Intent): Boolean {
        val app = ctx.applicationContext
        val access = AscendAccess.instance
        runCatching { app.startActivity(first.fresh()) }
        if (access == null) {
            main.postDelayed({ runCatching { app.startActivity(second.beside()) } }, 700)
            return false
        }
        main.postDelayed({
            access.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            main.postDelayed({ runCatching { app.startActivity(second.beside()) } }, 900)
        }, 900)
        return true
    }

    /** Opens [intent] next to whatever app is on screen now (used by the edge panel). */
    fun beside(ctx: Context, intent: Intent): Boolean {
        val app = ctx.applicationContext
        val access = AscendAccess.instance ?: run {
            runCatching { app.startActivity(intent.beside()) }
            return false
        }
        access.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        main.postDelayed({ runCatching { app.startActivity(intent.beside()) } }, 900)
        return true
    }

    /** Asks for a small floating window (works where the phone allows free-form windows; otherwise opens normally). */
    fun floating(ctx: Context, intent: Intent) {
        val m = ctx.resources.displayMetrics
        val w = (m.widthPixels * 0.86f).toInt()
        val h = (m.heightPixels * 0.52f).toInt()
        val left = (m.widthPixels - w) / 2
        val top = (m.heightPixels * 0.18f).toInt()
        val opts = ActivityOptions.makeBasic().setLaunchBounds(Rect(left, top, left + w, top + h))
        runCatching { ctx.applicationContext.startActivity(intent.fresh(), opts.toBundle()) }
            .onFailure { runCatching { ctx.applicationContext.startActivity(intent.fresh()) } }
    }

    fun open(ctx: Context, intent: Intent, mode: OpenMode): Boolean = when (mode) {
        OpenMode.FULL -> { runCatching { ctx.applicationContext.startActivity(intent.fresh()) }; true }
        OpenMode.SPLIT -> beside(ctx, intent)
        OpenMode.FLOAT -> { floating(ctx, intent); true }
    }
}

/** Engineering tools in their own window, so they can sit beside another app or float. */
class ToolActivity : ComponentActivity() {
    companion object { const val EXTRA_TOOL = "tool" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        Sys.theme = Themes.byId(prefs.themeId)
        Sys.font = prefs.font
        val start = intent.getStringExtra(EXTRA_TOOL)
        setContent {
            var tool by rememberSaveable { mutableStateOf(start) }
            Box(Modifier.fillMaxSize().background(Sys.Bg)) {
                Backdrop()
                Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (tool == null) "Engineering tools" else toolTitle(tool!!), color = Sys.Text,
                            fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (tool != null) Chip("All tools") { tool = null }
                        Spacer(Modifier.padding(4.dp))
                        Chip("Close", highlight = true) { finish() }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (tool == null) ToolsMenu { tool = it } else EngineeringTool(tool!!)
                    Spacer(Modifier.height(24.dp).fillMaxWidth())
                }
            }
        }
    }
}

/**
 * The floating edge panel: a slim handle on the right edge of the screen, over any app.
 * Tap it for your favourite apps and tools, opened full screen, beside the current app, or floating.
 */
class EdgePanelService : Service() {
    companion object {
        private const val CHANNEL = "edge"
        fun allowed(ctx: Context) = Settings.canDrawOverlays(ctx)
        fun askPermission(ctx: Context) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        fun start(ctx: Context) {
            if (!allowed(ctx)) return
            runCatching { ctx.startForegroundService(Intent(ctx, EdgePanelService::class.java)) }
        }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, EdgePanelService::class.java)) }
    }

    private lateinit var wm: WindowManager
    private var handle: View? = null
    private var panel: View? = null
    private var mode = OpenMode.SPLIT

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Edge panel", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle("ASCEND edge panel")
            .setContentText("Tap the handle on the right edge for tools and apps")
            .setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(7, n)
        showHandle()
    }

    override fun onDestroy() {
        runCatching { handle?.let { wm.removeView(it) } }
        runCatching { panel?.let { wm.removeView(it) } }
        super.onDestroy()
    }

    private fun overlayParams(w: Int, h: Int, focus: Boolean = false) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        (if (focus) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    )

    private fun accent(): Int {
        val a = Sys.theme.accent
        return Color.argb(255, (a.red * 255).toInt(), (a.green * 255).toInt(), (a.blue * 255).toInt())
    }

    private fun showHandle() {
        val prefs = Prefs(this)
        Sys.theme = Themes.byId(prefs.themeId)
        val v = View(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.argb(170, Color.red(accent()), Color.green(accent()), Color.blue(accent())))
            }
            contentDescription = "Open ASCEND edge panel"
        }
        val p = overlayParams(dp(9), dp(96)).apply {
            gravity = Gravity.END or Gravity.TOP
            y = (resources.displayMetrics.heightPixels * 0.34f).toInt()
        }
        var downX = 0f; var downY = 0f; var startY = 0
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startY = p.y; true }
                MotionEvent.ACTION_MOVE -> {
                    val dy = (e.rawY - downY).toInt()
                    if (kotlin.math.abs(dy) > dp(12)) { p.y = startY + dy; runCatching { wm.updateViewLayout(v, p) } }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(e.rawY - downY) < dp(12)) togglePanel(p.y)
                    true
                }
                else -> false
            }
        }
        handle = v
        runCatching { wm.addView(v, p) }
    }

    private fun togglePanel(y: Int) {
        panel?.let { runCatching { wm.removeView(it) }; panel = null; return }
        val prefs = Prefs(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(Color.argb(235, 18, 22, 32))
                setStroke(dp(1), Color.argb(60, 255, 255, 255))
            }
        }
        fun label(t: String, size: Float = 11f, bold: Boolean = false) = TextView(this).apply {
            text = t; setTextColor(Color.WHITE); textSize = size; gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        fun item(icon: View, text: String, onClick: () -> Unit) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(6))
                isClickable = true
                setOnClickListener { onClick() }
            }
            box.addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)))
            box.addView(label(text, 10f))
            col.addView(box, LinearLayout.LayoutParams(dp(68), LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        fun emoji(e: String) = TextView(this).apply {
            text = e; textSize = 20f; gravity = Gravity.CENTER
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(Color.argb(60, 255, 255, 255)) }
        }

        val modeLabel = label(modeText(), 11f, true).apply {
            setPadding(0, dp(4), 0, dp(8))
            setTextColor(accent())
            isClickable = true
        }
        modeLabel.setOnClickListener {
            mode = when (mode) { OpenMode.SPLIT -> OpenMode.FLOAT; OpenMode.FLOAT -> OpenMode.FULL; OpenMode.FULL -> OpenMode.SPLIT }
            modeLabel.text = modeText()
        }
        col.addView(modeLabel, LinearLayout.LayoutParams(dp(68), LinearLayout.LayoutParams.WRAP_CONTENT))

        fun openIntent(i: Intent) {
            closePanel()
            if (!Splitter.open(this, i, mode) && mode == OpenMode.SPLIT) {
                Toast.makeText(this, "For split screen, switch on “ASCEND screen lock” in Accessibility (Settings › Lock).", Toast.LENGTH_LONG).show()
            }
        }

        // Favourite apps: the dock.
        prefs.dock.take(5).forEach { key ->
            val intent = Splitter.launchIntentFor(this, key) ?: return@forEach
            val pkg = key.substringBefore('/')
            val icon = ImageView(this).apply {
                runCatching { setImageDrawable(packageManager.getApplicationIcon(pkg)) }
            }
            val name = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("App")
            item(icon, name.take(9)) { openIntent(intent) }
        }
        item(emoji("♨"), "Steam") { openIntent(Splitter.toolIntent(this, "steam")) }
        item(emoji("🔥"), "Boiler") { openIntent(Splitter.toolIntent(this, "boiler")) }
        item(emoji("⇄"), "Convert") { openIntent(Splitter.toolIntent(this, "convert")) }
        item(emoji("⚡"), "Electrical") { openIntent(Splitter.toolIntent(this, "electrical")) }
        item(emoji("🧰"), "All tools") { openIntent(Splitter.toolIntent(this, null)) }
        val calc = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        item(emoji("🧮"), "Calculator") { openIntent(calc) }
        item(emoji("🔦"), "Torch") { closePanel(); Torch.toggle(this) }
        item(emoji("⧉"), "Split now") {
            closePanel()
            if (AscendAccess.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) != true)
                Toast.makeText(this, "Switch on “ASCEND screen lock” in Accessibility to split screens.", Toast.LENGTH_LONG).show()
        }
        item(emoji("⌂"), "ASCEND") {
            closePanel()
            runCatching { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        item(emoji("✕"), "Close") { closePanel() }

        val scroll = ScrollView(this).apply { addView(col); isVerticalScrollBarEnabled = false }
        val h = (resources.displayMetrics.heightPixels * 0.62f).toInt()
        val p = overlayParams(LinearLayout.LayoutParams.WRAP_CONTENT, h).apply {
            gravity = Gravity.END or Gravity.TOP
            x = dp(14)
            this.y = (y - h / 3).coerceAtLeast(dp(40))
        }
        panel = scroll
        runCatching { wm.addView(scroll, p) }
    }

    private fun modeText() = when (mode) { OpenMode.SPLIT -> "⧉ Split"; OpenMode.FLOAT -> "◱ Float"; OpenMode.FULL -> "▢ Full" }

    private fun closePanel() { panel?.let { runCatching { wm.removeView(it) } }; panel = null }
}

/** Torch on/off from anywhere. */
object Torch {
    private var on = false
    fun toggle(ctx: Context) {
        val cm = ctx.getSystemService(android.hardware.camera2.CameraManager::class.java) ?: return
        runCatching {
            val id = cm.cameraIdList.firstOrNull { cid ->
                cm.getCameraCharacteristics(cid).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            on = !on
            cm.setTorchMode(id, on)
        }
    }
}
