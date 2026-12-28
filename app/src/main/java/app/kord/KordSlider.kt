package app.kord

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun KordSlider(value: Float, onValueChange: (Float) -> Unit,
                           modifier: Modifier = Modifier, enabled: Boolean = true,
                           valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
                           steps: Int = 0, accent: Boolean = false, onValueChangeFinished: (() -> Unit)? = null) {
    val active = if (accent) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Slider(value=value, onValueChange=onValueChange, onValueChangeFinished=onValueChangeFinished, modifier=modifier, enabled=enabled,
        valueRange=valueRange, steps=steps,
        thumb={ Box(Modifier.size(16.dp).background(if (enabled) active else MaterialTheme.colorScheme.outline, CircleShape)) },
        track={ state ->
            val range = state.valueRange
            val fraction = ((state.value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(5.dp).background(trackColor, CircleShape)) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight()
                    .background(if (enabled) active else MaterialTheme.colorScheme.outline, CircleShape))
            }
        })
}
