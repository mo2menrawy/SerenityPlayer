package com.serenity.player.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * شريط تقدم على شكل موجة صوتية (أعمدة رأسية بأطوال متفاوتة).
 *
 * ملاحظة مهمة: الموجة هنا زخرفية وثابتة لكل أغنية (تُولَّد من معرّف الأغنية)،
 * ولا تمثل مستوى الصوت الحقيقي للملف لأن الصوت لا يُحلَّل فعليًا.
 * أما موضع التقدم والسحب والتقديم والتأخير فحقيقية ودقيقة.
 *
 * واجهته مشابهة لـ Slider، فيمكن استبداله به مباشرة.
 * الموجة تُعرض دائمًا من اليسار لليمين لأنها خط زمني.
 */
@Composable
fun WaveformSeekBar(
    seed: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    barCount: Int = 64,
    barWidth: Dp = 3.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
) {
    val bars = remember(seed, barCount) { decorativeBars(seed, barCount) }
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val currentRange by rememberUpdatedState(valueRange)
    var dragging by remember { mutableStateOf(false) }

    val span = valueRange.endInclusive - valueRange.start
    val target = if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = if (dragging) snap() else tween(durationMillis = 350, easing = LinearEasing),
        label = "waveformProgress"
    )

    fun fractionToValue(fraction: Float): Float {
        val range = currentRange
        return range.start + fraction.coerceIn(0f, 1f) * (range.endInclusive - range.start)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = modifier
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                    setProgress { requested ->
                        currentOnChange(requested.coerceIn(valueRange.start, valueRange.endInclusive))
                        currentOnFinished()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            currentOnChange(fractionToValue(offset.x / size.width))
                            currentOnFinished()
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            if (size.width > 0) currentOnChange(fractionToValue(offset.x / size.width))
                        },
                        onDragEnd = {
                            dragging = false
                            currentOnFinished()
                        },
                        onDragCancel = {
                            dragging = false
                            currentOnFinished()
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (size.width > 0) currentOnChange(fractionToValue(change.position.x / size.width))
                        }
                    )
                }
        ) {
            val slot = size.width / bars.size
            val bw = min(barWidth.toPx(), slot * 0.72f)
            val corner = CornerRadius(bw / 2f, bw / 2f)

            fun drawAllBars(color: Color) {
                bars.forEachIndexed { index, fraction ->
                    val barHeight = max(size.height * fraction, bw)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(slot * index + (slot - bw) / 2f, (size.height - barHeight) / 2f),
                        size = Size(bw, barHeight),
                        cornerRadius = corner
                    )
                }
            }

            drawAllBars(inactiveColor)
            val playedX = size.width * progress
            clipRect(right = playedX) { drawAllBars(activeColor) }
            // مؤشر التشغيل
            drawRoundRect(
                color = activeColor,
                topLeft = Offset((playedX - bw / 2f).coerceIn(0f, size.width - bw), 0f),
                size = Size(bw, size.height),
                cornerRadius = corner
            )
        }
    }
}

/** أطوال أعمدة ثابتة ومتوازنة بصريًا، تُشتق من معرّف الأغنية. */
private fun decorativeBars(seed: String, count: Int): FloatArray {
    val random = java.util.Random(seed.hashCode().toLong())
    val phaseA = random.nextFloat() * 6.2832f
    val phaseB = random.nextFloat() * 6.2832f
    return FloatArray(count) { index ->
        val t = index / count.toFloat()
        val envelope = 0.58f + 0.24f * sin(t * 6.2832f * 1.5f + phaseA) +
            0.12f * sin(t * 6.2832f * 3.7f + phaseB)
        val jitter = 0.65f + 0.35f * random.nextFloat()
        (envelope * jitter).coerceIn(0.18f, 1f)
    }
}
