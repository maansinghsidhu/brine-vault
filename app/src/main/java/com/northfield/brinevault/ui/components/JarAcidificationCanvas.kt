package com.northfield.brinevault.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.domain.CurvePoint
import com.northfield.brinevault.domain.PhSafetyMonitor
import com.northfield.brinevault.ui.theme.TabularMetricStyle
import java.util.Locale
import kotlin.math.roundToInt

private data class CanvasPalette(
    val safe: Color,
    val caution: Color,
    val tertiary: Color,
    val outline: Color,
    val onSurface: Color,
)

@Composable
fun JarAcidificationCanvas(
    curvePoints: List<CurvePoint>,
    currentDay: Int,
    salinityPercent: Double,
    measuredDays: Set<Int>,
    modifier: Modifier = Modifier,
) {
    if (curvePoints.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val clampedCurrentDay = currentDay.coerceIn(0, curvePoints.lastIndex)
    var inspectedIndex by remember(curvePoints.size, clampedCurrentDay) {
        mutableIntStateOf(clampedCurrentDay)
    }
    val palette = CanvasPalette(
        safe = MaterialTheme.colorScheme.primary,
        caution = MaterialTheme.colorScheme.secondary,
        tertiary = MaterialTheme.colorScheme.tertiary,
        outline = MaterialTheme.colorScheme.outline,
        onSurface = MaterialTheme.colorScheme.onSurface,
    )
    val cdText = stringResource(R.string.cd_jar_canvas)
    val selectedPoint = curvePoints[inspectedIndex.coerceIn(curvePoints.indices)]
    val co2Percent = (selectedPoint.co2Activity * 100f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(16.dp),
    ) {
        CanvasHeaderReadout(selectedPoint, co2Percent, salinityPercent, palette)
        Spacer(modifier = Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .testTag("jar_acidification_canvas")
                .semantics { contentDescription = cdText }
                .pointerInput(curvePoints) {
                    detectTapGestures { offset ->
                        val nextIdx = mapTouchXToIndex(offset.x, size.width.toFloat(), curvePoints.lastIndex)
                        if (nextIdx != inspectedIndex) {
                            inspectedIndex = nextIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
                .pointerInput(curvePoints) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val nextIdx = mapTouchXToIndex(change.position.x, size.width.toFloat(), curvePoints.lastIndex)
                        if (nextIdx != inspectedIndex) {
                            inspectedIndex = nextIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                },
        ) {
            drawFermentJarVessel(selectedPoint, salinityPercent, palette)
            drawAcidificationChart(curvePoints, inspectedIndex, measuredDays, palette)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasHeaderReadout(
    selectedPoint: CurvePoint,
    co2Percent: Int,
    salinityPercent: Double,
    palette: CanvasPalette,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Day ${selectedPoint.day}",
            style = TabularMetricStyle.copy(color = palette.onSurface),
        )
        Text(
            text = String.format(Locale.US, "pH %.2f", selectedPoint.expectedPh),
            style = TabularMetricStyle.copy(
                color = if (selectedPoint.expectedPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH) {
                    palette.safe
                } else {
                    palette.caution
                },
            ),
        )
        Text(
            text = String.format(Locale.US, "CO2 %d%% · %.1f%%", co2Percent, salinityPercent),
            style = TabularMetricStyle.copy(color = palette.tertiary),
        )
    }
}

private fun mapTouchXToIndex(x: Float, width: Float, lastIndex: Int): Int {
    val chartLeft = width * 0.24f
    val chartWidth = (width - chartLeft).coerceAtLeast(1f)
    val ratio = ((x - chartLeft) / chartWidth).coerceIn(0f, 1f)
    return (ratio * lastIndex).roundToInt()
}

private fun DrawScope.drawFermentJarVessel(
    selectedPoint: CurvePoint,
    salinityPercent: Double,
    palette: CanvasPalette,
) {
    val jarAreaWidth = size.width * 0.20f
    val jarX = 4.dp.toPx()
    val jarW = (jarAreaWidth - 10.dp.toPx()).coerceAtLeast(24.dp.toPx())
    val jarTop = 22.dp.toPx()
    val jarH = size.height - 34.dp.toPx()
    val lidW = jarW * 0.72f
    val lidX = jarX + (jarW - lidW) / 2f

    drawRoundRect(
        color = palette.outline.copy(alpha = 0.75f),
        topLeft = Offset(lidX, jarTop - 10.dp.toPx()),
        size = Size(lidW, 8.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
    drawRoundRect(
        color = palette.outline.copy(alpha = 0.22f),
        topLeft = Offset(jarX, jarTop),
        size = Size(jarW, jarH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = 2.dp.toPx()),
    )

    val fillRatio = (0.72f + (salinityPercent.toFloat() / 20f)).coerceIn(0.68f, 0.86f)
    val brineH = jarH * fillRatio
    val brineTop = jarTop + jarH - brineH
    val isSafe = selectedPoint.expectedPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH
    val tone = if (isSafe) palette.safe else palette.caution
    val brush = Brush.verticalGradient(
        colors = listOf(tone.copy(alpha = 0.45f), tone.copy(alpha = 0.80f)),
        startY = brineTop,
        endY = jarTop + jarH,
    )
    drawRoundRect(
        brush = brush,
        topLeft = Offset(jarX + 3.dp.toPx(), brineTop),
        size = Size(jarW - 6.dp.toPx(), brineH - 3.dp.toPx()),
        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
    )

    val bubbleCount = (selectedPoint.co2Activity * 8f).roundToInt().coerceIn(1, 8)
    for (i in 0 until bubbleCount) {
        val bx = jarX + jarW * (0.25f + ((i * 23) % 50) / 100f)
        val by = brineTop + brineH * (0.15f + ((i * 19) % 70) / 100f)
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = (2.2f + (i % 2)).dp.toPx(),
            center = Offset(bx, by),
        )
    }
}

private fun DrawScope.drawAcidificationChart(
    curvePoints: List<CurvePoint>,
    inspectedIndex: Int,
    measuredDays: Set<Int>,
    palette: CanvasPalette,
) {
    val chartLeft = size.width * 0.25f
    val chartRight = size.width - 8.dp.toPx()
    val chartTop = 10.dp.toPx()
    val chartBottom = size.height - 16.dp.toPx()
    val chartWidth = (chartRight - chartLeft).coerceAtLeast(1f)
    val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)

    fun yForPh(ph: Double): Float {
        val norm = ((6.5 - ph) / (6.5 - 2.8)).toFloat().coerceIn(0f, 1f)
        return chartBottom - norm * chartHeight
    }

    val y46 = yForPh(PhSafetyMonitor.SAFE_ACIDIFIED_PH)
    val y42 = yForPh(PhSafetyMonitor.SHELF_STABLE_PH)

    drawRect(
        color = palette.caution.copy(alpha = 0.11f),
        topLeft = Offset(chartLeft, chartTop),
        size = Size(chartWidth, (y46 - chartTop).coerceAtLeast(0f)),
    )
    drawRect(
        color = palette.safe.copy(alpha = 0.10f),
        topLeft = Offset(chartLeft, y46),
        size = Size(chartWidth, (y42 - y46).coerceAtLeast(0f)),
    )
    drawRect(
        color = palette.safe.copy(alpha = 0.18f),
        topLeft = Offset(chartLeft, y42),
        size = Size(chartWidth, (chartBottom - y42).coerceAtLeast(0f)),
    )
    drawLine(
        color = palette.caution,
        start = Offset(chartLeft, y46),
        end = Offset(chartRight, y46),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
    )

    val barSlot = chartWidth / curvePoints.size.coerceAtLeast(1)
    curvePoints.forEachIndexed { idx, pt ->
        val x = chartLeft + idx * barSlot
        val barH = pt.co2Activity * (chartHeight * 0.28f)
        drawRoundRect(
            color = if (idx == inspectedIndex) palette.tertiary else palette.tertiary.copy(alpha = 0.35f),
            topLeft = Offset(x + 1.dp.toPx(), chartBottom - barH),
            size = Size((barSlot - 2.dp.toPx()).coerceAtLeast(2f), barH),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
    }

    val path = Path()
    curvePoints.forEachIndexed { idx, pt ->
        val x = chartLeft + (idx.toFloat() / curvePoints.lastIndex.coerceAtLeast(1)) * chartWidth
        val y = yForPh(pt.expectedPh)
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        if (pt.day in measuredDays) {
            drawCircle(color = palette.onSurface, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
    }
    drawPath(path = path, color = palette.safe, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

    val selX = chartLeft + (inspectedIndex.toFloat() / curvePoints.lastIndex.coerceAtLeast(1)) * chartWidth
    val selPoint = curvePoints[inspectedIndex.coerceIn(curvePoints.indices)]
    val selY = yForPh(selPoint.expectedPh)
    drawLine(
        color = palette.onSurface.copy(alpha = 0.35f),
        start = Offset(selX, chartTop),
        end = Offset(selX, chartBottom),
        strokeWidth = 1.5.dp.toPx(),
    )
    val dotColor = if (selPoint.expectedPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH) palette.safe else palette.caution
    drawCircle(color = dotColor, radius = 6.dp.toPx(), center = Offset(selX, selY))
}
