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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.AppEntry
import com.dele.ascend.AppGroup

/** Soft shadow so labels stay readable on top of any wallpaper. */
@Composable
fun labelStyle(): TextStyle = TextStyle(
    shadow = if (Sys.theme.light) null else Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 5f)
)

@Composable
fun GridBackground() {
    val a = Sys.Cyan
    val b = Sys.Violet
    Canvas(Modifier.fillMaxSize()) {
        val step = 32.dp.toPx()
        val line = a.copy(alpha = 0.06f)
        var x = 0f
        while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f
        while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += step }
        val c1 = Offset(size.width * 0.9f, 0f)
        drawCircle(Brush.radialGradient(listOf(a.copy(alpha = 0.28f), Color.Transparent), center = c1, radius = size.width),
            radius = size.width, center = c1)
        val c2 = Offset(0f, size.height)
        drawCircle(Brush.radialGradient(listOf(b.copy(alpha = 0.24f), Color.Transparent), center = c2, radius = size.width),
            radius = size.width, center = c2)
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
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Sys.Panel.copy(alpha = 0.90f), Sys.Panel.copy(alpha = 0.72f))))
            .border(1.2.dp, Brush.linearGradient(listOf(Sys.Cyan, Sys.Violet, Sys.Cyan.copy(alpha = 0.3f))), shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◆ $title", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (trailing != null) Text(trailing, color = Sys.Violet, fontFamily = Sys.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun SectionTitle(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("◆ $text", color = Sys.Cyan, fontFamily = Sys.Mono, fontSize = 12.sp, letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold, style = labelStyle())
        Spacer(Modifier.weight(1f))
        if (trailing != null) Text(trailing, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 10.sp, style = labelStyle())
    }
}

@Composable
fun Chip(text: String, highlight: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    var m = Modifier
        .clip(shape)
        .background(if (highlight) Sys.Cyan.copy(alpha = 0.22f) else Sys.Panel.copy(alpha = 0.8f))
        .border(1.dp, if (highlight) Sys.Cyan else Sys.CyanDim, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(text, color = if (highlight) Sys.Cyan else Sys.Text, fontFamily = Sys.Mono, fontSize = 11.sp,
            letterSpacing = 1.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun Banner(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Sys.Panel.copy(alpha = 0.9f))
            .border(1.2.dp, color, shape).clickable { onClick() }.padding(12.dp)
    ) {
        Text("⚠ $title", color = color, fontFamily = Sys.Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(subtitle, color = Sys.Text, fontSize = 13.sp)
    }
}

@Composable
fun XpBar(fraction: Float, height: Int = 8) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "xp")
    Box(Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(50)).background(Sys.Cyan.copy(alpha = 0.18f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(Brush.horizontalGradient(listOf(Sys.Cyan, Sys.Violet))))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Image(app.icon, contentDescription = app.label, modifier = Modifier.size(56.dp))
        if (showLabel) {
            Text(app.label, color = Sys.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, style = labelStyle(), modifier = Modifier.fillMaxWidth())
        }
    }
}

/** A folder: a glass tile with a 2 x 2 preview of what is inside. */
@Composable
fun FolderTile(group: AppGroup, apps: List<AppEntry>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Column(
            Modifier.size(60.dp).clip(shape).background(Sys.Panel.copy(alpha = 0.62f))
                .border(1.dp, Sys.CyanDim, shape).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            apps.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { Image(it.icon, contentDescription = null, modifier = Modifier.size(22.dp)) }
                }
            }
        }
        Text("${group.title} ${apps.size}", color = Sys.Text, fontSize = 10.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, style = labelStyle(),
            modifier = Modifier.fillMaxWidth())
    }
}
