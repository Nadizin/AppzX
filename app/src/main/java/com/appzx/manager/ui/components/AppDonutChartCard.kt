package com.appzx.manager.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appzx.manager.data.AppCategory
import com.appzx.manager.ui.CategoryCounts
import com.appzx.manager.ui.theme.BloatwareColor
import com.appzx.manager.ui.theme.PrimaryCyan
import com.appzx.manager.ui.theme.PrimaryIndigo
import com.appzx.manager.ui.theme.SystemAppColor
import com.appzx.manager.ui.theme.UserAppColor
import com.appzx.manager.ui.theme.color

@Composable
fun AppDonutChartCard(
    counts: CategoryCounts,
    hideSystemApps: Boolean,
    selectedCategory: AppCategory?,
    onCategoryClick: (AppCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleTotal = counts.visibleTotal(hideSystemApps)

    val userTarget = if (visibleTotal > 0) counts.user.toFloat() / visibleTotal else 0f
    val bloatTarget = if (visibleTotal > 0) counts.bloatware.toFloat() / visibleTotal else 0f
    val systemTarget = if (!hideSystemApps && visibleTotal > 0) {
        counts.system.toFloat() / visibleTotal
    } else {
        0f
    }

    val animSpec = tween<Float>(durationMillis = 650, easing = FastOutSlowInEasing)
    val userFraction by animateFloatAsState(targetValue = userTarget, animationSpec = animSpec, label = "userSlice")
    val bloatFraction by animateFloatAsState(targetValue = bloatTarget, animationSpec = animSpec, label = "bloatSlice")
    val systemFraction by animateFloatAsState(targetValue = systemTarget, animationSpec = animSpec, label = "systemSlice")

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            PrimaryIndigo.copy(alpha = 0.09f),
                            Color.Transparent,
                            PrimaryCyan.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Donut Chart
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(144.dp)) {
                        val strokeWidth = 17.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(inset, inset)

                        // Background track
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )

                        val slices = buildList {
                            if (userFraction > 0.001f) add(AppCategory.USER to userFraction)
                            if (bloatFraction > 0.001f) add(AppCategory.BLOATWARE to bloatFraction)
                            if (systemFraction > 0.001f) add(AppCategory.SYSTEM to systemFraction)
                        }

                        val gapDegrees = if (slices.size > 1) 7f else 0f
                        var currentStartAngle = -90f

                        slices.forEach { (category, fraction) ->
                            val rawSweep = fraction * 360f
                            val effectiveSweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                            val alpha = if (selectedCategory == null || selectedCategory == category) {
                                1f
                            } else {
                                0.30f
                            }

                            drawArc(
                                color = category.color().copy(alpha = alpha),
                                startAngle = currentStartAngle + gapDegrees / 2f,
                                sweepAngle = effectiveSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            currentStartAngle += rawSweep
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = visibleTotal.toString(),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hideSystemApps) "Visíveis" else "Instalados",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Interactive Legend
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Resumo do aparelho",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    LegendRow(
                        label = AppCategory.USER.label,
                        count = counts.user,
                        percentage = percentOf(counts.user, visibleTotal),
                        color = UserAppColor,
                        isSelected = selectedCategory == AppCategory.USER,
                        isHidden = false,
                        onClick = { onCategoryClick(AppCategory.USER) }
                    )

                    LegendRow(
                        label = AppCategory.BLOATWARE.label,
                        count = counts.bloatware,
                        percentage = percentOf(counts.bloatware, visibleTotal),
                        color = BloatwareColor,
                        isSelected = selectedCategory == AppCategory.BLOATWARE,
                        isHidden = false,
                        onClick = { onCategoryClick(AppCategory.BLOATWARE) }
                    )

                    LegendRow(
                        label = AppCategory.SYSTEM.label,
                        count = counts.system,
                        percentage = if (hideSystemApps) -1 else percentOf(counts.system, visibleTotal),
                        color = SystemAppColor,
                        isSelected = selectedCategory == AppCategory.SYSTEM,
                        isHidden = hideSystemApps,
                        onClick = { onCategoryClick(AppCategory.SYSTEM) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendRow(
    label: String,
    count: Int,
    percentage: Int,
    color: Color,
    isSelected: Boolean,
    isHidden: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) {
        color.copy(alpha = 0.16f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isHidden) 0.45f else 1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(enabled = !isHidden, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (isHidden) {
            Text(
                text = "Oculto",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "($percentage%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun percentOf(value: Int, total: Int): Int {
    if (total <= 0) return 0
    return ((value * 100f) / total).toInt()
}
