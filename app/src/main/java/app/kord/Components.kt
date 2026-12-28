package app.kord

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Small line icons drawn on a 24 unit grid. */
@Composable fun Glyph(name: String, color: Color, modifier: Modifier = Modifier.size(24.dp), description: String? = null) {
    Canvas(modifier.then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        scale(sx, sy, pivot = Offset.Zero) {
            val stroke = Stroke(2f)
            fun line(x: Float, y: Float, a: Float, b: Float) = drawLine(color, Offset(x,y), Offset(a,b), 2f)
            fun path(vararg points: Pair<Float,Float>) {
                val p = Path(); p.moveTo(points[0].first, points[0].second)
                points.drop(1).forEach { p.lineTo(it.first, it.second) }; drawPath(p, color, style=stroke)
            }
            when (name) {
                "bluetooth" -> { line(12f,3f,12f,21f); path(7f to 7f,17f to 17f,12f to 21f); path(7f to 17f,17f to 7f,12f to 3f) }
                "wave" -> { listOf(5f to 5f, 9f to 12f, 12f to 19f, 15f to 12f, 19f to 5f).forEach { (x,h) -> line(x,12-h/2,x,12+h/2) } }
                "headphones" -> {
                    drawArc(color, 180f, 180f, false, Offset(4f,4f), Size(16f,16f), style=stroke)
                    path(4f to 12f,4f to 19f,8f to 19f,8f to 12f,4f to 12f)
                    path(20f to 12f,20f to 19f,16f to 19f,16f to 12f,20f to 12f)
                }
                "phone" -> { drawRoundRect(color, Offset(6f,2f), Size(12f,20f), androidx.compose.ui.geometry.CornerRadius(2f), style=stroke); line(10f,18f,14f,18f) }
                "speaker" -> { drawRoundRect(color, Offset(5f,2f), Size(14f,20f), androidx.compose.ui.geometry.CornerRadius(2f), style=stroke); drawCircle(color,3.5f,Offset(12f,15f),style=stroke); drawCircle(color,1.5f,Offset(12f,7f)) }
                "play" -> { val p=Path(); p.moveTo(8f,5f); p.lineTo(20f,12f); p.lineTo(8f,19f); p.close(); drawPath(p,color) }
                "pause" -> { drawRect(color,Offset(7f,5f),Size(4f,14f)); drawRect(color,Offset(14f,5f),Size(4f,14f)) }
                "back" -> { line(5f,12f,20f,12f); path(12f to 5f,5f to 12f,12f to 19f) }
                "plus" -> { line(12f,5f,12f,19f); line(5f,12f,19f,12f) }
                "mute", "volume" -> {
                    path(4f to 9f,8f to 9f,13f to 5f,13f to 19f,8f to 15f,4f to 15f,4f to 9f)
                    if (name == "mute") { line(16f,9f,22f,15f); line(22f,9f,16f,15f) }
                    else { drawArc(color,-55f,110f,false,Offset(10f,7f),Size(9f,10f),style=stroke) }
                }
                "layers" -> { path(3f to 9f,12f to 3f,21f to 9f,12f to 15f,3f to 9f); path(3f to 14f,12f to 20f,21f to 14f) }
                "settings" -> { drawCircle(color,8f,Offset(12f,12f),style=stroke); drawCircle(color,3f,Offset(12f,12f),style=stroke); line(12f,1f,12f,5f); line(12f,19f,12f,23f); line(1f,12f,5f,12f); line(19f,12f,23f,12f) }
            }
        }
    }
}

@Composable fun KCard(modifier: Modifier = Modifier, low: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape=RoundedCornerShape(12.dp),
        color=if (low) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest,
        border=androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(8.dp), content=content)
    }
}
@Composable fun Tile(icon: String, large: Boolean = false) {
    val size = if (large) 48.dp else 36.dp
    Box(Modifier.size(size).background(if (large) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerLow,
        RoundedCornerShape(8.dp)), contentAlignment=Alignment.Center) {
        Glyph(icon, MaterialTheme.colorScheme.primary, Modifier.size(if (large) 24.dp else 20.dp))
    }
}
@Composable fun StatusChip(text: String, icon: String? = null, onClick: (() -> Unit)? = null) {
    val base = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
    Row((if (onClick != null) base.then(Modifier) else base).let {
        if (onClick != null) it.clickableChip(onClick) else it
    }.padding(horizontal=12.dp, vertical=6.dp), verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        if (icon != null) Glyph(icon, MaterialTheme.colorScheme.primary, Modifier.size(16.dp))
        Text(text, style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
private fun Modifier.clickableChip(onClick: () -> Unit): Modifier = this.then(
    this.clickable(onClick=onClick)
)

@Composable fun GlyphButton(icon: String, label: String, onClick: () -> Unit, primary: Boolean = false, enabled: Boolean = true) {
    val bg = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(onClick=onClick, enabled=enabled, shape=CircleShape, color=bg, modifier=Modifier.size(48.dp)) {
        Box(contentAlignment=Alignment.Center) { Glyph(icon, fg, Modifier.size(22.dp), label) }
    }
}
@Composable fun SectionTitle(title: String, detail: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style=MaterialTheme.typography.titleMedium)
        if (detail.isNotEmpty()) Text(detail, style=monoStyle, color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
