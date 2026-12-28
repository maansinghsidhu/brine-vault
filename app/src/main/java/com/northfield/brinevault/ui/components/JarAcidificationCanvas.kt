package com.northfield.brinevault.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

    val safeColor = MaterialTheme.colorScheme.primary
    val cautionColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val cdText = stringResource(R.string.cd_jar_canvas)

    val selectedPoint = curvePoints[inspectedIndex.coerceIn(curvePoints.indices)]
    val co2Percent = (selectedPoint.co2Activity * 100f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(surfaceHigh)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Day ${selectedPoint.day}",
                style = TabularMetricStyle.copy(color = onSurface),
            )
            Text(
                text = String.format(Locale.US, "pH %.2f", selectedPoint.expectedPh),
                style = TabularMetricStyle.copy(
                    color = if (selectedPoint.expectedPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH) {
                        safeColor
                    } else {
                        cautionColor
                    },
                ),
            )
            Text(
                text = String.format(Locale.US, "CO2 %d%% · %.1f%%", co2Percent, salinityPercent),
                style = TabularMetricStyle.copy(color = tertiaryColor),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .testTag("jar_acidification_canvas")
                .semantics { contentDescription = cdText }
                .pointerInput(curvePoints) {
                    detectTapGestures { offset ->
                        val chartLeft = size.width * 0.24f
                        val chartWidth = (size.width - chartLeft).coerceAtLeast(1f)
                        val ratio = ((offset.x - chartLeft) / chartWidth).coerceIn(0f, 1f)
                        val nextIdx = (ratio * curvePoints.lastIndex).roundToInt()
                        if (nextIdx != inspectedIndex) {
                            inspectedIndex = nextIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
                .pointerInput(curvePoints) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val chartLeft = size.width * 0.24f
                        val chartWidth = (size.width - chartLeft).coerceAtLeast(1f)
                        val ratio = ((change.position.x - chartLeft) / chartWidth).coerceIn(0f, 1f)
                        val nextIdx = (ratio * curvePoints.lastIndex).roundToInt()
                        if (nextIdx != inspectedIndex) {
                            inspectedIndex = nextIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                },
        ) {
            val jarAreaWidth = size.width * 0.20f
            val chartLeft = size.width * 0.25f
            val chartRight = size.width - 8.dp.toPx()
            val chartTop = 10.dp.toPx()
            val chartBottom = size.height - 16.dp.toPx()
            val chartWidth = (chartRight - chartLeft).coerceAtLeast(1f)
            val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)

            // 1. Left Vessel / Jar Fill Visualization
            val jarX = 4.dp.toPx()
            val jarW = (jarAreaWidth - 10.dp.toPx()).coerceAtLeast(24.dp.toPx())
            val jarTop = 22.dp.toPx()
            val jarH = size.height - 34.dp.toPx()
            val lidW = jarW * 0.72f
            val lidX = jarX + (jarW - lidW) / 2f

            drawRoundRect(
                color = outlineColor.copy(alpha = 0.75f),
                topLeft = Offset(lidX, jarTop - 10.dp.toPx()),
                size = Size(lidW, 8.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = outlineColor.copy(alpha = 0.22f),
                topLeft = Offset(jarX, jarTop),
                size = Size(jarW, jarH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )

            val fillRatio = (0.72f + (salinityPercent.toFloat() / 20f)).coerceIn(0.68f, 0.86f)
            val brineH = jarH * fillRatio
            val brineTop = jarTop + jarH - brineH
            val isSafePoint = selectedPoint.expectedPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH
            val fillBrush = Brush.verticalGradient(
                colors = listOf(
                    (if (isSafePoint) safeColor else cautionColor).copy(alpha = 0.45f),
                    (if (isSafePoint) safeColor else cautionColor).copy(alpha = 0.80f),
                ),
                startY = brineTop,
                endY = jarTop + jarH,
            )
            drawRoundRect(
                brush = fillBrush,
                topLeft = Offset(jarX + 3.dp.toPx(), brineTop),
                size = Size(jarW - 6.dp.toPx(), brineH - 3.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )

            // CO2 micro-bubbles inside jar proportional to selected day's CO2 activity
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

            // 2. Right Interactive pH Acidification & CO2 Taper Chart
            val maxPh = 6.5
            val minPh = 2.8
            fun yForPh(ph: Double): Float {
                val norm = ((maxPh - ph) / (maxPh - minPh)).toFloat().coerceIn(0f, 1f)
                return chartBottom - norm * chartHeight
            }

            val y46 = yForPh(PhSafetyMonitor.SAFE_ACIDIFIED_PH)
            val y42 = yForPh(PhSafetyMonitor.SHELF_STABLE_PH)

            // Caution zone >= 4.6 pH
            drawRect(
                color = cautionColor.copy(alpha = 0.11f),
                topLeft = Offset(chartLeft, chartTop),
                size = Size(chartWidth, (y46 - chartTop).coerceAtLeast(0f)),
            )
            // Safe acidified band 4.2..4.6 pH
            drawRect(
                color = safeColor.copy(alpha = 0.10f),
                topLeft = Offset(chartLeft, y46),
                size = Size(chartWidth, (y42 - y46).coerceAtLeast(0f)),
            )
            // Shelf-stable < 4.2 pH zone
            drawRect(
                color = safeColor.copy(alpha = 0.18f),
                topLeft = Offset(chartLeft, y42),
                size = Size(chartWidth, (chartBottom - y42).coerceAtLeast(0f)),
            )

            // Dashed 4.6 pH FDA threshold line
            drawLine(
                color = cautionColor,
                start = Offset(chartLeft, y46),
                end = Offset(chartRight, y46),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )

            // Daily CO2 activity taper bars along chart bottom
            val barSlot = chartWidth / curvePoints.size.coerceAtLeast(1)
            curvePoints.forEachIndexed { idx, pt ->
                val x = chartLeft + idx * barSlot
                val barH = pt.co2Activity * (chartHeight * 0.28f)
                val barColor = if (idx == inspectedIndex) {
                    tertiaryColor
                } else {
                    tertiaryColor.copy(alpha = 0.35f)
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x + 1.dp.toPx(), chartBottom - barH),
                    size = Size((barSlot - 2.dp.toPx()).coerceAtLeast(2f), barH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }

            // pH acidification curve path
            val path = Path()
            curvePoints.forEachIndexed { idx, pt ->
                val x = chartLeft + (idx.toFloat() / curvePoints.lastIndex.coerceAtLeast(1)) * chartWidth
                val y = yForPh(pt.expectedPh)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = safeColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            // Measured pH dots
            curvePoints.forEachIndexed { idx, pt ->
                if (pt.day in measuredDays) {
                    val x = chartLeft + (idx.toFloat() / curvePoints.lastIndex.coerceAtLeast(1)) * chartWidth
                    val y = yForPh(pt.expectedPh)
                    drawCircle(
                        color = onSurface,
                        radius = 4.5.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }

            // Scrub handle indicator
            val selX = chartLeft + (inspectedIndex.toFloat() / curvePoints.lastIndex.coerceAtLeast(1)) * chartWidth
            val selY = yForPh(selectedPoint.expectedPh)
            drawLine(
                color = onSurface.copy(alpha = 0.35f),
                start = Offset(selX, chartTop),
                end = Offset(selX, chartBottom),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawCircle(
                color = if (isSafePoint) safeColor else cautionColor,
                radius = 6.dp.toPx(),
                center = Offset(selX, selY),
            )
        }
    }
}
