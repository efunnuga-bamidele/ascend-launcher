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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dele.ascend.AppEntry

/** Things only the Activity can do, handed to the screens. */
class HostActions(
    val requestHome: () -> Unit,
    val requestCalendar: () -> Unit,
    val pickImages: () -> Unit,
    val systemWallpaper: () -> Unit,
    val requestLocation: () -> Unit,
)

/** Soft shadow so labels stay readable on top of any wallpaper. */
@Composable
fun labelStyle(): TextStyle = TextStyle(
    shadow = if (Sys.theme.light) null else Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 5f)
)

/** Glow (and, for sci-fi themes, a faint grid) behind everything. */
@Composable
fun Backdrop() {
    val a = Sys.Cyan
    val b = Sys.Violet
    val pro = Sys.theme.pro
    Canvas(Modifier.fillMaxSize()) {
        if (!pro) {
            val step = 32.dp.toPx()
            val line = a.copy(alpha = 0.06f)
            var x = 0f
            while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }
        val strength = if (pro) 0.12f else 0.26f
        val c1 = Offset(size.width * 0.9f, 0f)
        drawCircle(Brush.radialGradient(listOf(a.copy(alpha = strength), Color.Transparent), center = c1, radius = size.width),
            radius = size.width, center = c1)
        val c2 = Offset(0f, size.height)
        drawCircle(Brush.radialGradient(listOf(b.copy(alpha = strength), Color.Transparent), center = c2, radius = size.width),
            radius = size.width, center = c2)
    }
}

/** A widget card. Glowing "System window" in sci-fi themes, a calm card in professional ones. */
@Composable
fun SystemPanel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onTrailing: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pro = Sys.theme.pro
    val shape = RoundedCornerShape(if (pro) 20.dp else 14.dp)
    val border = if (pro) SolidColor(Sys.Text.copy(alpha = 0.10f))
    else Brush.linearGradient(listOf(Sys.Cyan, Sys.Violet, Sys.Cyan.copy(alpha = 0.3f)))
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Sys.Panel.copy(alpha = 0.92f), Sys.Panel.copy(alpha = if (pro) 0.84f else 0.72f))))
            .border(if (pro) 1.dp else 1.2.dp, border, shape)
            .padding(if (pro) 16.dp else 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Sys.heading(title), color = if (pro) Sys.Dim else Sys.Cyan, fontFamily = Sys.Mono,
                fontSize = if (pro) 13.sp else 12.sp, letterSpacing = if (pro) 0.3.sp else 2.sp,
                fontWeight = if (pro) FontWeight.SemiBold else FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (trailing != null) {
                var m: Modifier = Modifier
                if (onTrailing != null) m = m.clip(RoundedCornerShape(8.dp)).clickable { onTrailing() }
                Text(trailing, color = if (pro) Sys.Cyan else Sys.Violet, fontFamily = Sys.Mono, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, modifier = m.padding(horizontal = 4.dp, vertical = 2.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun SectionTitle(text: String, trailing: String? = null) {
    val pro = Sys.theme.pro
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Sys.heading(text), color = if (pro) Sys.Text else Sys.Cyan, fontFamily = Sys.Mono,
            fontSize = if (pro) 15.sp else 12.sp, letterSpacing = if (pro) 0.2.sp else 2.sp,
            fontWeight = FontWeight.Bold, style = labelStyle())
        Spacer(Modifier.weight(1f))
        if (trailing != null) Text(trailing, color = Sys.Dim, fontFamily = Sys.Mono, fontSize = 11.sp, style = labelStyle())
    }
}

@Composable
fun Chip(text: String, highlight: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    var m = Modifier
        .clip(shape)
        .background(if (highlight) Sys.Cyan.copy(alpha = 0.20f) else Sys.Panel.copy(alpha = 0.85f))
        .border(1.dp, if (highlight) Sys.Cyan else if (Sys.theme.pro) Sys.Text.copy(alpha = 0.14f) else Sys.CyanDim, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(horizontal = 13.dp, vertical = 8.dp)) {
        Text(text, color = if (highlight) Sys.Cyan else Sys.Text, fontFamily = Sys.Mono, fontSize = 12.sp,
            letterSpacing = if (Sys.theme.pro) 0.sp else 1.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun Banner(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Sys.Panel.copy(alpha = 0.92f))
            .border(1.2.dp, color, shape).clickable { onClick() }.padding(12.dp)
    ) {
        Text(title, color = color, fontFamily = Sys.Mono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Sys.Text, fontSize = 13.sp)
    }
}

@Composable
fun XpBar(fraction: Float, height: Int = 8, color: Color? = null) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "bar")
    val brush = if (color != null) SolidColor(color) else Brush.horizontalGradient(listOf(Sys.Cyan, Sys.Violet))
    Box(Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(50)).background(Sys.Text.copy(alpha = 0.10f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(brush))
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
    size: Int = Sys.iconSize,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Image(app.icon, contentDescription = app.label, modifier = Modifier.size(size.dp))
        if (showLabel) {
            Text(app.label, color = Sys.Text, fontSize = if (size >= 64) 12.sp else 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, style = labelStyle(), modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Rows of app icons (four to a row, or five with small icons). */
@Composable
fun AppGrid(
    apps: List<AppEntry>,
    onClick: (AppEntry) -> Unit,
    onLong: (AppEntry) -> Unit,
    size: Int = Sys.iconSize,
    cols: Int = Sys.columns,
) {
    apps.chunked(cols).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { app ->
                AppTile(app, onClick = { onClick(app) }, onLongClick = { onLong(app) }, modifier = Modifier.weight(1f), size = size)
            }
            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A folder: a glass tile with a 2 x 2 preview of what is inside ("+" tile when [apps] is null). */
@Composable
fun FolderTile(name: String, apps: List<AppEntry>?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Column(
            Modifier.size(60.dp).clip(shape).background(Sys.Panel.copy(alpha = 0.66f))
                .border(1.dp, if (apps == null) Sys.Cyan else Sys.Text.copy(alpha = 0.16f), shape).padding(6.dp),
            verticalArrangement = if (apps == null) Arrangement.Center else Arrangement.spacedBy(4.dp),
            horizontalAlignment = if (apps == null) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (apps == null) Text("+", color = Sys.Cyan, fontSize = 26.sp)
            else apps.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { Image(it.icon, contentDescription = null, modifier = Modifier.size(22.dp)) }
                }
            }
        }
        Text(if (apps == null) name else "$name ${apps.size}", color = Sys.Text, fontSize = 10.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, style = labelStyle(),
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun ActionLine(text: String, color: Color = Sys.Text, onClick: () -> Unit) {
    Text(text, color = color, fontFamily = Sys.Mono, fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(vertical = 9.dp, horizontal = 2.dp))
}

/** A small dialog with one or more text boxes. */
@Composable
fun InputDialog(title: String, labels: List<String>, initial: List<String> = emptyList(), onDone: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val values = remember { mutableStateListOf<String>().apply { labels.indices.forEach { add(initial.getOrElse(it) { "" }) } } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sys.Panel,
        title = { Text(title, color = Sys.Text, fontFamily = Sys.Mono, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                labels.forEachIndexed { i, label ->
                    val shape = RoundedCornerShape(12.dp)
                    Box(Modifier.fillMaxWidth().border(1.dp, Sys.CyanDim, shape).padding(12.dp)) {
                        if (values[i].isEmpty()) Text(label, color = Sys.Dim, fontSize = 15.sp)
                        BasicTextField(values[i], { values[i] = it }, singleLine = true,
                            textStyle = TextStyle(color = Sys.Text, fontSize = 15.sp),
                            cursorBrush = SolidColor(Sys.Cyan), modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(values.toList()) }) { Text("Save", color = Sys.Cyan) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Sys.Dim) } },
    )
}
