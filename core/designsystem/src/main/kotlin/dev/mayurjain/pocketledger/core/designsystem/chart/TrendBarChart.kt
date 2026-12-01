package dev.mayurjain.pocketledger.core.designsystem.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.mayurjain.pocketledger.core.domain.money.MoneyFormatter
import dev.mayurjain.pocketledger.core.domain.summary.MonthTotals
import dev.mayurjain.pocketledger.core.model.AppCurrency
import java.time.format.TextStyle
import java.util.Locale

/**
 * Income vs expense per month as paired rounded bars, with a dashed max line
 * and month labels. Drawn by hand on a Canvas.
 */
@Composable
fun TrendBarChart(
    months: List<MonthTotals>,
    currency: AppCurrency,
    incomeColor: Color,
    expenseColor: Color,
    modifier: Modifier = Modifier,
    highlightLast: Boolean = true,
    animate: Boolean = true,
) {
    val grow = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(months) {
        if (animate) {
            grow.snapTo(0f)
            grow.animateTo(1f, tween(800))
        }
    }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val strongLabel = labelStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxValue = months.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) }?.coerceAtLeast(1) ?: 1
    val description = months.joinToString { m ->
        "${m.month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}: " +
            "income ${MoneyFormatter.formatWhole(m.incomeMinor, currency)}, " +
            "spent ${MoneyFormatter.formatWhole(m.expenseMinor, currency)}"
    }

    Canvas(modifier.semantics { contentDescription = description }) {
        val labelHeight = 22.dp.toPx()
        val topPad = 18.dp.toPx()
        val chartHeight = size.height - labelHeight - topPad
        val slot = size.width / months.size.coerceAtLeast(1)
        val barWidth = (slot * 0.26f).coerceAtMost(16.dp.toPx())
        val pairGap = 3.dp.toPx()
        val radius = CornerRadius(barWidth / 2, barWidth / 2)

        // Dashed reference line at the tallest bar, labelled with its value.
        drawLine(
            color = gridColor,
            start = Offset(0f, topPad),
            end = Offset(size.width, topPad),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
        )
        val maxLabel = measurer.measure(MoneyFormatter.formatCompact(maxValue, currency), labelStyle)
        drawText(maxLabel, topLeft = Offset(0f, topPad - maxLabel.size.height - 2.dp.toPx()))
        drawLine(gridColor, Offset(0f, topPad + chartHeight), Offset(size.width, topPad + chartHeight), 1.dp.toPx())

        months.forEachIndexed { index, month ->
            val centerX = slot * index + slot / 2
            val emphasised = !highlightLast || index == months.lastIndex
            val alpha = if (emphasised) 1f else 0.45f
            fun bar(value: Long, left: Float, color: Color) {
                val h = (chartHeight * value / maxValue * grow.value).coerceAtLeast(if (value > 0) barWidth else 0f)
                if (h <= 0f) return
                drawRoundRect(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(left, topPad + chartHeight - h),
                    size = Size(barWidth, h),
                    cornerRadius = radius,
                )
            }
            bar(month.incomeMinor, centerX - barWidth - pairGap / 2, incomeColor)
            bar(month.expenseMinor, centerX + pairGap / 2, expenseColor)

            val name = month.month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            val label = measurer.measure(name, if (index == months.lastIndex) strongLabel else labelStyle)
            drawText(label, topLeft = Offset(centerX - label.size.width / 2, size.height - label.size.height))
        }
    }
}
