package com.dele.ascend.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.dele.ascend.AppEntry

/** The colour palette: deep space blue with a holographic cyan/violet glow. */
object Sys {
    val Bg = Color(0xFF02060F)
    val Panel = Color(0xD9071226)
    val Cyan = Color(0xFF4FC3FF)
    val CyanDim = Color(0x554FC3FF)
    val Violet = Color(0xFF8B5CF6)
    val Text = Color(0xFFDCEBFF)
    val Dim = Color(0xFF7A93B5)
    val Ok = Color(0xFF34E3A1)
    val Warn = Color(0xFFFFB454)
    val Mono = FontFamily.Monospace
}

@Composable
fun GridBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 32.dp.toPx()
        val line = Sys.Cyan.copy(alpha = 0.05f)
        var x = 0f
        while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f
        while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += step }
        val c = Offset(size.width * 0.85f, 0f)
        drawCircle(
            Brush.radialGradient(listOf(Sys.Cyan.copy(alpha = 0.16f), Color.Transparent), center = c, radius = size.width),
            radius = size.width, center = c,
        )
        val c2 = Offset(0f, size.height)
        drawCircle(
            Brush.radialGradient(listOf(Sys.Violet.copy(alpha = 0.12f), Color.Transparent), center = c2, radius = size.width),
            radius = size.width, center = c2,
        )
    }
}

/** A holographic "System window". */
@Composable
fun SystemPanel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Sys.Panel)
            .border(1.dp, Brush.linearGradient(listOf(Sys.Cyan, Sys.Violet.copy(alpha = 0.6f), Sys.Cyan.copy(alpha = 0.25f))), shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◆ $title", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (trailing != null) Text(trailing, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun Chip(text: String, highlight: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(4.dp)
    var m = Modifier
        .clip(shape)
        .background(if (highlight) Sys.Cyan.copy(alpha = 0.15f) else Sys.Panel)
        .border(1.dp, if (highlight) Sys.Cyan else Sys.CyanDim, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, color = if (highlight) Sys.Cyan else Sys.Text, fontFamily = Sys.Mono, fontSize = 11.sp, letterSpacing = 1.sp)
    }
}

@Composable
fun Banner(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(color.copy(alpha = 0.10f))
            .border(1.dp, color, shape).clickable { onClick() }.padding(12.dp)
    ) {
        Text("⚠ $title", color = color, fontFamily = Sys.Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(subtitle, color = Sys.Text, fontSize = 13.sp)
    }
}

@Composable
fun XpBar(fraction: Float) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "xp")
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Sys.CyanDim.copy(alpha = 0.2f))) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(f)
                .background(Brush.horizontalGradient(listOf(Sys.Cyan, Sys.Violet)))
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(app: AppEntry, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(54.dp).clip(shape).background(Sys.Cyan.copy(alpha = 0.06f)).border(1.dp, Sys.CyanDim, shape),
            contentAlignment = Alignment.Center,
        ) { Image(app.icon, contentDescription = app.label, modifier = Modifier.size(40.dp)) }
        Text(app.label, color = Sys.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}
