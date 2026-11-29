package com.dele.ascend.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.Directives
import com.dele.ascend.LauncherViewModel
import com.dele.ascend.Leveling
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

val ART_NAMES = listOf("Orbs", "Bands", "Rings", "Dunes")

/**
 * The built-in wallpaper that comes with every theme, drawn in the theme's own colours.
 * [artOverride] 0..3 picks a design; anything else uses the theme's default design.
 */
@Composable
fun ThemeArt(artOverride: Int) {
    val t = Sys.theme
    val art = if (artOverride in ART_NAMES.indices) artOverride else Themes.all.indexOf(t).coerceAtLeast(0) % ART_NAMES.size
    val a = t.accent
    val b = t.accent2
    val bg = t.bg
    val panel = t.panel
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(bg, panel)))
        val w = size.width
        val h = size.height
        fun orb(c: Color, x: Float, y: Float, r: Float, alpha: Float) {
            val centre = Offset(x, y)
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), Color.Transparent), center = centre, radius = r),
                radius = r, center = centre)
        }
        when (art) {
            0 -> {
                orb(a, w * 0.85f, h * 0.12f, w * 0.9f, 0.60f)
                orb(b, w * 0.10f, h * 0.55f, w * 0.8f, 0.50f)
                orb(a, w * 0.70f, h * 0.95f, w * 0.7f, 0.40f)
            }
            1 -> rotate(-32f) {
                val bw = w * 0.62f
                listOf(a.copy(alpha = 0.55f), panel, b.copy(alpha = 0.5f), panel.copy(alpha = 0.9f), a.copy(alpha = 0.35f))
                    .forEachIndexed { i, c ->
                        drawRoundRect(c, topLeft = Offset(-w * 0.6f + i * bw * 0.55f, -h * 0.2f + i * h * 0.22f),
                            size = Size(bw, h * 0.75f), cornerRadius = CornerRadius(bw * 0.35f))
                    }
            }
            2 -> {
                val centre = Offset(w * 0.8f, h * 0.22f)
                for (i in 1..9) {
                    val c = if (i % 2 == 0) a.copy(alpha = 0.5f - i * 0.045f) else b.copy(alpha = 0.45f - i * 0.04f)
                    drawCircle(c, radius = w * 0.16f * i, center = centre, style = Stroke(width = w * 0.035f))
                }
            }
            else -> {
                fun dune(c: Color, top: Float, amp: Float, shift: Float) {
                    val p = Path()
                    p.moveTo(0f, h)
                    val steps = 24
                    for (s in 0..steps) {
                        p.lineTo(w * s / steps, top + amp * sin(s / steps.toFloat() * 2f * PI.toFloat() + shift))
                    }
                    p.lineTo(w, h)
                    p.close()
                    drawPath(p, c)
                }
                orb(b, w * 0.72f, h * 0.30f, w * 0.5f, 0.70f)
                dune(b.copy(alpha = 0.35f), h * 0.52f, h * 0.04f, 0f)
                dune(a.copy(alpha = 0.45f), h * 0.64f, h * 0.05f, 1.6f)
                dune(panel, h * 0.78f, h * 0.04f, 3.1f)
            }
        }
    }
}

val COVER_STYLES = listOf("OFF" to "Off", "CLOCK" to "Clock & weather", "STATUS" to "Level & day", "FOCUS" to "Focus")

/**
 * A lock-screen style cover shown over the launcher after the screen has been off.
 * Tap it or swipe up to get to your home screen. (The phone's real PIN / fingerprint
 * lock screen belongs to Android and cannot be replaced by a launcher.)
 */
@Composable
fun CoverScreen(vm: LauncherViewModel) {
    var now by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now().withSecond(0).withNano(0); delay(1000) } }
    BackHandler { vm.showCover = false }
    val style = vm.coverStyle
    val shadow = labelStyle()

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { detectVerticalDragGestures { _, drag -> if (drag < -10f) vm.showCover = false } }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.showCover = false }
            .systemBarsPadding().padding(28.dp)
    ) {
        Column(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM")), color = Sys.Text, fontFamily = Sys.Mono, fontSize = 16.sp, style = shadow)
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), color = Sys.Text, fontFamily = Sys.Mono, fontSize = 88.sp,
                fontWeight = FontWeight.Light, style = shadow)
            val w = vm.weather
            if (w != null) {
                Text("${w.temp}°  ${w.label}  ·  ${vm.weatherPlace}", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, style = shadow)
            }
            Spacer(Modifier.height(28.dp))

            if (style == "STATUS") {
                val (level, into, need) = Leveling.progress(vm.xp)
                val quests = vm.todaysQuests.count { it.id in vm.questDone }
                val open = vm.tasks.count { !it.done }
                SystemPanel("${vm.playerName} · Level $level", trailing = "Rank ${Leveling.rank(level)}") {
                    XpBar(into.toFloat() / need, height = 10)
                    Spacer(Modifier.height(8.dp))
                    Text("Quests $quests/${vm.todaysQuests.size}  ·  streak ${vm.streak}  ·  $open task${if (open == 1) "" else "s"} open",
                        color = Sys.Text, fontSize = 14.sp)
                    vm.agenda?.firstOrNull()?.let { e ->
                        Spacer(Modifier.height(6.dp))
                        Text("Next: ${e.title} (${e.time})", color = Sys.Dim, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
            if (style == "FOCUS") {
                Text("“${Directives.today(LocalDate.now())}”", color = Sys.Text, fontSize = 20.sp, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium, style = shadow)
                vm.tasks.firstOrNull { !it.done }?.let { t ->
                    Spacer(Modifier.height(18.dp))
                    Text("First thing: ${t.text}", color = Sys.Cyan, fontSize = 15.sp, textAlign = TextAlign.Center, style = shadow)
                }
            }
        }
        Text("Tap or swipe up to enter", color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 13.sp, style = shadow,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }
}
