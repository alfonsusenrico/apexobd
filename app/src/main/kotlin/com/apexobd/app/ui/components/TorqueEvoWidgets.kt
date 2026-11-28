package com.apexobd.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexobd.app.data.prefs.MapCameraMode
import com.apexobd.app.data.prefs.MapCursorStyle
import com.apexobd.app.data.prefs.MapProvider
import com.apexobd.app.data.prefs.MapStylePreset
import com.apexobd.app.platform.GpsSnapshot
import com.apexobd.app.ui.theme.HudVisualPalette
import com.apexobd.app.ui.theme.LocalHudVisualStyle
import com.apexobd.app.ui.theme.TorqueEvoColors
import com.apexobd.core.protocol.DiagnosticReport
import com.apexobd.core.protocol.TripRunCalculator
import com.apexobd.core.scheduler.Timer0100State
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

fun formatTelemetryValue(
    value: Double?,
    min: Double,
    max: Double,
    unit: String = "",
    sensorKey: String = ""
): String {
    if (value == null) return "—"
    val isSpeed = sensorKey in setOf("gps_speed", "obd_speed") || unit in setOf("km/h", "mph")
    if (isSpeed) {
        return floor(maxOf(0.0, value)).toInt().toString()
    }
    val isRpm = sensorKey == "rpm" || unit == "RPM" || max >= 500.0
    if (isRpm) {
        return "${value.roundToInt()}"
    }
    val isFractionalDynamic = (unit == "%" && max <= 100.0) ||
        sensorKey.startsWith("kpl") ||
        unit in setOf("km/L", "L/100km", "mpg", "mi/kWh", "kWh/100km")
    return when {
        max - min <= 5.0 || isFractionalDynamic -> "%.2f".format(value)
        max <= 30.0 -> "%.1f".format(value)
        value >= 100.0 || value == value.roundToInt().toDouble() -> "${value.roundToInt()}"
        else -> "%.1f".format(value)
    }
}

fun formatTelemetryValueAndUnit(
    value: Double?,
    unit: String,
    min: Double,
    max: Double,
    sensorKey: String = ""
): Pair<String, String> {
    if (unit == "mm:ss") {
        return TripRunCalculator.formatDurationClock((value ?: 0.0).roundToLong()) to ""
    }
    return formatTelemetryValue(value, min, max, unit = unit, sensorKey = sensorKey) to unit
}

internal fun fitDigitsFontSizeSp(
    availWidthDp: Float,
    text: String,
    unit: String,
    unitSp: Float,
    minSp: Float = 11f,
    maxSp: Float = 36f
): Float {
    val rawUnitReserve = if (unit.isBlank()) 0f else (unit.length * unitSp * 0.48f + 2.5f)
    // Cap unit reservation so multi-character units (km/L, km/h) sit after the value without crushing digits.
    val unitReserve = rawUnitReserve.coerceAtMost(availWidthDp * 0.28f)
    val availForDigits = (availWidthDp - unitReserve).coerceAtLeast(22f)
    val effectiveChars = text.sumOf { ch ->
        when (ch) {
            '.', ':' -> 0.30
            ',' -> 0.28
            '1' -> 0.52
            else -> 0.58
        }
    }.toFloat().coerceAtLeast(1.5f)
    return (availForDigits / effectiveChars).coerceIn(minSp, maxSp)
}

internal fun fitLabelFontSizeSp(
    availWidthDp: Float,
    label: String,
    minSp: Float = 7.5f,
    maxSp: Float = 13f
): Float {
    // Uppercase bold condensed-width estimate so compact 1x1 HUD labels fit without ellipses.
    val chars = label.uppercase().sumOf { ch ->
        when (ch) {
            ' ', '.', '·', '-' -> 0.40
            'I', '1', 'L', 'T' -> 0.62
            'M', 'W' -> 0.94
            else -> 0.78
        }
    }.toFloat().coerceAtLeast(2f)
    return (availWidthDp / chars).coerceIn(minSp, maxSp)
}

private fun thresholdColor(
    value: Double?,
    warnThreshold: Double?,
    critThreshold: Double?,
    pct: Float,
    baseAccent: Color = TorqueEvoColors.ElectricBlue,
    alertBelow: Boolean = false
): Color {
    return when (evaluateMetricAlert(value, warnThreshold, critThreshold, alertBelow)) {
        MetricAlertLevel.CRITICAL -> TorqueEvoColors.CriticalRed
        MetricAlertLevel.WARN -> TorqueEvoColors.WarnAmber
        MetricAlertLevel.NONE -> if (warnThreshold == null && critThreshold == null && pct > 0.85f) {
            TorqueEvoColors.WarnAmber
        } else {
            baseAccent
        }
    }
}

private fun Modifier.hudTelemetryCardChrome(
    palette: HudVisualPalette,
    radiusDp: Dp = 10.dp
): Modifier {
    val clipped = this.clip(RoundedCornerShape(radiusDp))
    if (!palette.showBorders) return clipped
    return clipped.drawBehind {
        val r = radiusDp.toPx()
        val cr = CornerRadius(r, r)
        drawRoundRect(color = palette.cardFill, cornerRadius = cr)
        palette.cardSheen?.let { sheen ->
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(sheen, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.48f
                ),
                cornerRadius = cr
            )
        }
        drawRoundRect(
            color = palette.cardBorder,
            cornerRadius = cr,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun LiveDigitsRow(
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    sensorKey: String,
    availWidthDp: Float,
    unitSp: Float,
    minSp: Float,
    maxSp: Float,
    primaryColor: Color,
    secondaryColor: Color,
    warnThreshold: Double? = null,
    critThreshold: Double? = null,
    alertBelow: Boolean = false,
    tintRedOnCritical: Boolean = false,
    fixedDigitsSp: Float? = null,
    unitBottomPadding: Dp = 1.dp,
    gapDp: Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    val displayUnit = remember(unit, sensorKey) { if (unit == "mm:ss") "" else unit }
    val displayVal by remember(valueProvider, unit, min, max, sensorKey) {
        derivedStateOf {
            formatTelemetryValueAndUnit(valueProvider(), unit, min, max, sensorKey).first
        }
    }
    val alertLevel by remember(valueProvider, warnThreshold, critThreshold, alertBelow, tintRedOnCritical) {
        derivedStateOf {
            if (!tintRedOnCritical) MetricAlertLevel.NONE
            else evaluateMetricAlert(valueProvider(), warnThreshold, critThreshold, alertBelow)
        }
    }
    val digitColor = when (alertLevel) {
        MetricAlertLevel.CRITICAL -> TorqueEvoColors.CriticalRed
        MetricAlertLevel.WARN -> TorqueEvoColors.WarnAmber
        MetricAlertLevel.NONE -> primaryColor
    }
    val valSpFloat = fixedDigitsSp ?: remember(availWidthDp, displayVal, displayUnit, unitSp, minSp, maxSp) {
        fitDigitsFontSizeSp(
            availWidthDp = availWidthDp,
            text = displayVal,
            unit = displayUnit,
            unitSp = unitSp,
            minSp = minSp,
            maxSp = maxSp
        )
    }
    val effectiveUnitSp = remember(availWidthDp, displayVal, displayUnit, valSpFloat, unitSp) {
        if (displayUnit.isBlank()) {
            unitSp
        } else {
            val estDigitW = displayVal.sumOf { ch ->
                when (ch) {
                    '.', ':' -> 0.30
                    ',' -> 0.28
                    '1' -> 0.52
                    else -> 0.58
                }
            }.toFloat() * valSpFloat
            val remainingForUnit = (availWidthDp - estDigitW - gapDp.value).coerceAtLeast(12f)
            val fitUnit = remainingForUnit / (displayUnit.length * 0.50f).coerceAtLeast(1f)
            minOf(unitSp, fitUnit).coerceIn(6.5f, unitSp.coerceAtLeast(6.5f))
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(gapDp)
    ) {
        Text(
            text = displayVal,
            fontSize = valSpFloat.sp,
            fontWeight = FontWeight.Bold,
            color = digitColor,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
        if (displayUnit.isNotBlank()) {
            Text(
                text = displayUnit,
                fontSize = effectiveUnitSp.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryColor,
                modifier = Modifier.padding(bottom = unitBottomPadding),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

/**
 * Uniform component-size-driven label font size so identical-size widgets always share
 * the exact same label typography regardless of whether the label text is short or long.
 */
internal fun proportionalLabelSp(
    availWidthDp: Float,
    availHeightDp: Float,
    heightFraction: Float = 0.19f,
    widthFraction: Float = 0.135f,
    minSp: Float = 7.5f,
    maxSp: Float = 17f
): Float {
    val byHeight = availHeightDp * heightFraction
    val byWidth = availWidthDp * widthFraction
    return minOf(byHeight, byWidth).coerceIn(minSp, maxSp)
}

internal fun proportionalUnitSp(
    availHeightDp: Float,
    heightFraction: Float = 0.16f,
    minSp: Float = 7f,
    maxSp: Float = 13.5f
): Float = (availHeightDp * heightFraction).coerceIn(minSp, maxSp)

@Composable
fun AnalogDialWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    warnThreshold: Double?,
    critThreshold: Double?,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)
    val tickBaseCol = remember { Color(0x30FFFFFF) }
    val tickRedCol = remember { Color(0x66EF4444) }
    val redZoneCol = remember { Color(0x45EF4444) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 12.dp)
    ) {
        val availW = (maxWidth - 8.dp).coerceAtLeast(48.dp)
        val availH = (maxHeight - 8.dp).coerceAtLeast(48.dp)
        // Solve radius directly against the 250-degree arc envelope (height 1.72r vs width 2.12r)
        // and shift center down into symmetrical headroom so rectangular tiles avoid empty bottom slack.
        val rDp = minOf(availW / 2.12f, availH / 1.72f).coerceAtLeast(22.dp)
        val dialD = rDp * 2f
        val cyDp = 4.dp + (availH * 0.5f) + (rDp * 0.20f)
        val labelSp = (dialD.value * 0.080f).coerceIn(10f, 15.5f).sp
        val unitSpVal = (dialD.value * 0.056f).coerceIn(9f, 12.5f)
        val maxValSp = (dialD.value * 0.145f).coerceIn(15f, 28f)

        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val curVal = valueProvider()
            val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
            val accent = thresholdColor(curVal, warnThreshold, critThreshold, pct, palette.accent, alertBelow = alertBelow)

            val r = minOf(size.width / 2.12f, size.height / 1.72f)
            val c = Offset(size.width / 2f, size.height * 0.5f + r * 0.20f)
            val arcTopLeft = Offset(c.x - r, c.y - r)
            val arcSize = Size(r * 2f, r * 2f)

            // Graduated outer ticks
            for (i in 0..24) {
                val deg = 145.0 + (i / 24.0) * 250.0
                val rad = deg * PI / 180.0
                val innerR = if (i % 4 == 0) r * 0.90f else r * 0.95f
                val outerR = r * 1.04f
                drawLine(
                    color = if (i >= 20) tickRedCol else tickBaseCol,
                    start = Offset(c.x + (innerR * cos(rad)).toFloat(), c.y + (innerR * sin(rad)).toFloat()),
                    end = Offset(c.x + (outerR * cos(rad)).toFloat(), c.y + (outerR * sin(rad)).toFloat()),
                    strokeWidth = if (i % 4 == 0) 2.2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // Base track + redline zone
            drawArc(
                color = palette.dialTrack,
                startAngle = 145f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
            drawArc(
                color = redZoneCol,
                startAngle = 350f,
                sweepAngle = 45f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
            if (pct > 0f) {
                drawArc(
                    color = accent,
                    startAngle = 145f,
                    sweepAngle = 250f * pct,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 7.5f, cap = StrokeCap.Round)
                )
            }

            // Crisp tapered needle with dark hub center
            val needleRad = (145.0 + 250.0 * pct) * PI / 180.0
            val tip = Offset(c.x + (r * 0.80f * cos(needleRad)).toFloat(), c.y + (r * 0.80f * sin(needleRad)).toFloat())
            val tail = Offset(c.x - (r * 0.14f * cos(needleRad)).toFloat(), c.y - (r * 0.14f * sin(needleRad)).toFloat())
            drawLine(color = Color.White, start = tail, end = tip, strokeWidth = 4f, cap = StrokeCap.Round)
            drawCircle(color = Color(0xFF090D14), radius = r * 0.13f, center = c)
            drawCircle(color = accent, radius = r * 0.13f, center = c, style = Stroke(width = 2.5f))
        }

        // Upper arc title & lower arc opening readout aligned relative to the circle center/radius
        Text(
            text = shortLabel.uppercase(),
            fontSize = labelSp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = palette.labelColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (cyDp - rDp * 0.56f).coerceAtLeast(6.dp))
        )

        LiveDigitsRow(
            valueProvider = valueProvider,
            unit = unit,
            min = min,
            max = max,
            sensorKey = sensorKey,
            availWidthDp = (dialD * 0.68f).value,
            unitSp = unitSpVal,
            minSp = 13f,
            maxSp = maxValSp,
            primaryColor = palette.textPrimary,
            secondaryColor = palette.textSecondary,
            warnThreshold = warnThreshold,
            critThreshold = critThreshold,
            alertBelow = alertBelow,
            tintRedOnCritical = true,
            unitBottomPadding = 2.dp,
            gapDp = 3.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (cyDp + rDp * 0.34f))
        )
    }
}

@Composable
fun SemiDigitalArcWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    warnThreshold: Double?,
    critThreshold: Double?,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 12.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = shortLabel.uppercase(),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp,
            color = palette.labelColor,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 10.dp)) {
            val curVal = valueProvider()
            val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
            val accent = thresholdColor(curVal, warnThreshold, critThreshold, pct, palette.accent, alertBelow = alertBelow)

            val d = minOf(size.width * 0.88f, size.height * 1.25f)
            val r = d / 2f
            val cx = size.width / 2f
            val cy = size.height * 0.72f
            val topLeft = Offset(cx - r, cy - r)
            val arcSize = Size(r * 2f, r * 2f)

            drawArc(
                color = palette.dialTrack,
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 9f, cap = StrokeCap.Round)
            )
            if (pct > 0f) {
                drawArc(
                    color = accent,
                    startAngle = 175f,
                    sweepAngle = 190f * pct,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 9f, cap = StrokeCap.Round)
                )
            }
        }
        LiveDigitsRow(
            valueProvider = valueProvider,
            unit = unit,
            min = min,
            max = max,
            sensorKey = sensorKey,
            availWidthDp = 120f,
            unitSp = 10f,
            minSp = 18f,
            maxSp = 23f,
            fixedDigitsSp = 23f,
            primaryColor = palette.textPrimary,
            secondaryColor = palette.textSecondary,
            warnThreshold = warnThreshold,
            critThreshold = critThreshold,
            alertBelow = alertBelow,
            tintRedOnCritical = true,
            unitBottomPadding = 3.dp,
            gapDp = 3.dp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${min.roundToInt()}", fontSize = 8.sp, color = palette.textSecondary)
            Text("${max.roundToInt()}", fontSize = 8.sp, color = palette.textSecondary)
        }
    }
}

@Composable
fun DigitalReadoutWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    warnThreshold: Double?,
    critThreshold: Double?,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
    ) {
        val compact = maxWidth < 105.dp || maxHeight < 82.dp
        val padH = (maxWidth.value * 0.055f).coerceIn(3f, 10f).dp
        val padV = (maxHeight.value * 0.07f).coerceIn(2.5f, 8f).dp
        val availInnerW = (maxWidth.value - padH.value * 2f).coerceAtLeast(24f)
        val availInnerH = (maxHeight.value - padV.value * 2f).coerceAtLeast(22f)
        val unitSpVal = proportionalUnitSp(availInnerH, heightFraction = 0.165f, minSp = 7f, maxSp = 13.5f)
        val labelSp = proportionalLabelSp(
            availWidthDp = availInnerW,
            availHeightDp = availInnerH,
            heightFraction = 0.19f,
            widthFraction = 0.135f,
            minSp = 7.5f,
            maxSp = 17f
        ).sp
        val minValSp = (availInnerH * 0.24f).coerceIn(9.5f, 18f)
        val maxValSp = (availInnerH * 0.48f).coerceIn(minValSp, 44f)
        val unitTextColor = palette.labelColor.copy(alpha = 0.85f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = shortLabel.uppercase(),
                    fontSize = labelSp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (compact) 0.1.sp else 0.4.sp,
                    color = palette.labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 3.dp)
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 3.5.dp else 5.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            val curVal = valueProvider()
                            val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                            drawCircle(thresholdColor(curVal, warnThreshold, critThreshold, pct, palette.accent, alertBelow = alertBelow))
                        }
                )
            }

            LiveDigitsRow(
                valueProvider = valueProvider,
                unit = unit,
                min = min,
                max = max,
                sensorKey = sensorKey,
                availWidthDp = availInnerW,
                unitSp = unitSpVal,
                minSp = minValSp,
                maxSp = maxValSp,
                primaryColor = palette.textPrimary,
                secondaryColor = unitTextColor,
                warnThreshold = warnThreshold,
                critThreshold = critThreshold,
                alertBelow = alertBelow,
                tintRedOnCritical = true,
                unitBottomPadding = 1.5.dp,
                gapDp = 2.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(1.dp))
        }
    }
}

/** Previous sleek continuous gradient bar style (`WidgetDisplayType.BAR`). */
@Composable
fun BarGaugeWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    warnThreshold: Double?,
    critThreshold: Double?,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 8.dp)
    ) {
        val compact = maxWidth < 155.dp
        val padH = (maxWidth.value * 0.05f).coerceIn(3.5f, 10f).dp
        val padV = (maxHeight.value * 0.06f).coerceIn(2.5f, 6f).dp
        val innerW = (maxWidth.value - 3f - padH.value * 2f).coerceAtLeast(24f)
        val innerH = (maxHeight.value - padV.value * 2f).coerceAtLeast(22f)
        val unitSpVal = proportionalUnitSp(innerH, heightFraction = 0.16f, minSp = 7f, maxSp = 13f)
        val unitTextColor = palette.labelColor.copy(alpha = 0.85f)
        val barLabelSp = proportionalLabelSp(innerW, innerH, heightFraction = 0.19f, widthFraction = 0.135f, minSp = 7.5f, maxSp = 16.5f).sp
        val barMinValSp = (innerH * 0.22f).coerceIn(9.5f, 18f)
        val barMaxValSp = (innerH * 0.40f).coerceIn(barMinValSp, 32f)

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .drawBehind {
                        val curVal = valueProvider()
                        val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                        drawRect(thresholdColor(curVal, warnThreshold, critThreshold, pct, palette.accent, alertBelow = alertBelow))
                    }
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = padH, vertical = padV),
                verticalArrangement = if (compact) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                if (compact) {
                    Text(
                        text = shortLabel.uppercase(),
                        fontSize = barLabelSp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.1.sp,
                        color = palette.labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    LiveDigitsRow(
                        valueProvider = valueProvider,
                        unit = unit,
                        min = min,
                        max = max,
                        sensorKey = sensorKey,
                        availWidthDp = innerW,
                        unitSp = unitSpVal,
                        minSp = barMinValSp,
                        maxSp = barMaxValSp,
                        primaryColor = palette.textPrimary,
                        secondaryColor = unitTextColor,
                        warnThreshold = warnThreshold,
                        critThreshold = critThreshold,
                        alertBelow = alertBelow,
                        tintRedOnCritical = true,
                        unitBottomPadding = 1.dp,
                        gapDp = 2.dp
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = shortLabel.uppercase(),
                            fontSize = barLabelSp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.45.sp,
                            color = palette.labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        LiveDigitsRow(
                            valueProvider = valueProvider,
                            unit = unit,
                            min = min,
                            max = max,
                            sensorKey = sensorKey,
                            availWidthDp = innerW * 0.48f,
                            unitSp = unitSpVal,
                            minSp = barMinValSp,
                            maxSp = barMaxValSp,
                            primaryColor = palette.textPrimary,
                            secondaryColor = unitTextColor,
                            warnThreshold = warnThreshold,
                            critThreshold = critThreshold,
                            alertBelow = alertBelow,
                            tintRedOnCritical = true,
                            unitBottomPadding = 2.dp,
                            gapDp = 2.5.dp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = palette.dialTrack, cornerRadius = corner)
                    val curVal = valueProvider()
                    val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                    if (pct > 0f) {
                        val accent = thresholdColor(curVal, warnThreshold, critThreshold, pct, palette.accent, alertBelow = alertBelow)
                        val fillW = size.width * pct
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(accent.copy(alpha = 0.7f), accent),
                                startX = 0f,
                                endX = fillW.coerceAtLeast(1f)
                            ),
                            size = Size(fillW, size.height),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }
    }
}

/** Smooth Blue -> Green -> Yellow (mid) -> Orange -> Red spectrum for discrete boxed LED bars. */
internal fun segmentedSpectrumColor(fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    val cBlue = Color(0xFF00A8FF)
    val cGreen = Color(0xFF22C55E)
    val cYellow = Color(0xFFFACC15)
    val cOrange = Color(0xFFF97316)
    val cRed = Color(0xFFEF4444)
    return when {
        t <= 0.25f -> lerp(cBlue, cGreen, t / 0.25f)
        t <= 0.50f -> lerp(cGreen, cYellow, (t - 0.25f) / 0.25f)
        t <= 0.75f -> lerp(cYellow, cOrange, (t - 0.50f) / 0.25f)
        else -> lerp(cOrange, cRed, (t - 0.75f) / 0.25f)
    }
}

/** Returns the 0..1 filled fraction for segment [segmentIndex] so wide scales animate smoothly per pixel. */
internal fun segmentedBoxFillFraction(
    pct: Float,
    segmentIndex: Int,
    segmentCount: Int
): Float {
    if (segmentCount <= 0 || pct <= 0.002f) return 0f
    val exactSegments = pct.coerceIn(0f, 1f) * segmentCount.toFloat()
    return (exactSegments - segmentIndex.toFloat()).coerceIn(0f, 1f)
}

/** Discrete boxed LED segmented bar style (`WidgetDisplayType.SEGMENTED_BAR`) — empty neutral boxes until lit. */
@Composable
fun SegmentedBarGaugeWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    warnThreshold: Double?,
    critThreshold: Double?,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)
    val segEmptyBg = remember { Color(0x14FFFFFF) }
    val segEmptyBorder = remember { Color(0x1EFFFFFF) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 8.dp)
    ) {
        val compact = maxWidth < 155.dp
        val segments = if (compact) 12 else 18
        val paletteColors = remember(segments) {
            val lastIdx = (segments - 1).coerceAtLeast(1)
            Array(segments) { idx -> segmentedSpectrumColor(idx.toFloat() / lastIdx.toFloat()) }
        }
        val padH = (maxWidth.value * 0.05f).coerceIn(3.5f, 10f).dp
        val padV = (maxHeight.value * 0.06f).coerceIn(2.5f, 6f).dp
        val innerW = (maxWidth.value - 3f - padH.value * 2f).coerceAtLeast(24f)
        val innerH = (maxHeight.value - padV.value * 2f).coerceAtLeast(22f)
        val unitSpVal = proportionalUnitSp(innerH, heightFraction = 0.17f, minSp = 6.5f, maxSp = 14f)
        val unitTextColor = palette.labelColor.copy(alpha = 0.88f)
        val segLabelSp = proportionalLabelSp(
            availWidthDp = innerW,
            availHeightDp = innerH,
            heightFraction = 0.19f,
            widthFraction = 0.135f,
            minSp = 7.5f,
            maxSp = 16.5f
        ).sp
        val segMinValSp = (innerH * 0.20f).coerceIn(9f, 16f)
        val segMaxValSp = (innerH * 0.34f).coerceIn(segMinValSp, 26f)
        val isHighRedMax by remember(valueProvider, min, span) {
            derivedStateOf {
                val v = valueProvider()
                val pct = v?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                v != null && pct > 0.85f
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .drawBehind {
                        val curVal = valueProvider()
                        val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                        val active = curVal != null && pct > 0.002f
                        val stripColor = if (!active) {
                            palette.dialTrack
                        } else {
                            thresholdColor(curVal, warnThreshold, critThreshold, pct, segmentedSpectrumColor(pct), alertBelow = alertBelow)
                        }
                        drawRect(stripColor)
                    }
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = if (compact) 4.dp else 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shortLabel.uppercase(),
                        fontSize = segLabelSp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (compact) 0.1.sp else 0.35.sp,
                        color = palette.labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 4.dp)
                    )
                    LiveDigitsRow(
                        valueProvider = valueProvider,
                        unit = unit,
                        min = min,
                        max = max,
                        sensorKey = sensorKey,
                        availWidthDp = if (compact) innerW * 0.52f else innerW * 0.44f,
                        unitSp = unitSpVal,
                        minSp = segMinValSp,
                        maxSp = segMaxValSp,
                        primaryColor = palette.textPrimary,
                        secondaryColor = unitTextColor,
                        warnThreshold = warnThreshold,
                        critThreshold = critThreshold,
                        alertBelow = alertBelow,
                        tintRedOnCritical = true,
                        unitBottomPadding = 1.dp,
                        gapDp = 2.dp
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 10.dp else 13.dp)
                ) {
                    val gapPx = (if (compact) 2.dp else 3.dp).toPx()
                    val segW = ((size.width - gapPx * (segments - 1)) / segments.toFloat()).coerceAtLeast(1f)
                    val segH = size.height
                    val cornerPx = 2.5.dp.toPx()
                    val corner = CornerRadius(cornerPx, cornerPx)
                    val borderPx = 0.6.dp.toPx()

                    val curVal = valueProvider()
                    val pct = curVal?.let { ((it - min) / span).toFloat().coerceIn(0f, 1f) } ?: 0f
                    for (idx in 0 until segments) {
                        val left = idx * (segW + gapPx)
                        val boxFill = if (curVal == null) 0f else segmentedBoxFillFraction(pct, idx, segments)
                        val topLeft = Offset(left, 0f)
                        val segSize = Size(segW, segH)
                        if (boxFill >= 0.99f) {
                            drawRoundRect(
                                color = paletteColors[idx],
                                topLeft = topLeft,
                                size = segSize,
                                cornerRadius = corner
                            )
                        } else {
                            drawRoundRect(
                                color = segEmptyBg,
                                topLeft = topLeft,
                                size = segSize,
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = segEmptyBorder,
                                topLeft = topLeft,
                                size = segSize,
                                cornerRadius = corner,
                                style = Stroke(width = borderPx)
                            )
                            if (boxFill > 0.01f) {
                                clipRect(left = left, top = 0f, right = left + segW * boxFill, bottom = segH) {
                                    drawRoundRect(
                                        color = paletteColors[idx],
                                        topLeft = topLeft,
                                        size = segSize,
                                        cornerRadius = corner
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val mid = (min + max) / 2.0
                    Text("${min.roundToInt()}", fontSize = 8.sp, color = palette.textSecondary)
                    if (!compact && unit != "mm:ss") {
                        Text("${mid.roundToInt()}", fontSize = 8.sp, color = palette.textSecondary)
                    }
                    Text(
                        text = if (unit == "mm:ss") "3h" else "${max.roundToInt()}",
                        fontSize = 8.sp,
                        color = if (isHighRedMax) TorqueEvoColors.CriticalRed else palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun SparklineChartWidget(
    shortLabel: String,
    valueProvider: () -> Double?,
    unit: String,
    min: Double,
    max: Double,
    historyProvider: () -> List<Double>,
    modifier: Modifier = Modifier,
    sensorKey: String = "",
    warnThreshold: Double? = null,
    critThreshold: Double? = null,
    alertBelow: Boolean = false
) {
    val palette = LocalHudVisualStyle.current
    val span = (max - min).coerceAtLeast(1.0)
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
    val fillBrush = remember(palette.accent) {
        Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.32f), Color.Transparent))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
    ) {
        val padH = (maxWidth.value * 0.05f).coerceIn(4f, 9f).dp
        val padV = (maxHeight.value * 0.06f).coerceIn(3f, 7f).dp
        val innerW = (maxWidth.value - padH.value * 2f).coerceAtLeast(28f)
        val innerH = (maxHeight.value - padV.value * 2f).coerceAtLeast(24f)
        val chartLabelSp = proportionalLabelSp(innerW, innerH, heightFraction = 0.18f, widthFraction = 0.135f, minSp = 7.5f, maxSp = 16.5f).sp
        val chartUnitSp = proportionalUnitSp(innerH, heightFraction = 0.16f, minSp = 6.5f, maxSp = 13f)
        val chartMinValSp = (innerH * 0.18f).coerceIn(9f, 16f)
        val chartMaxValSp = (innerH * 0.30f).coerceIn(chartMinValSp, 24f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = shortLabel.uppercase(),
                    fontSize = chartLabelSp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.35.sp,
                    color = palette.labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                )
                LiveDigitsRow(
                    valueProvider = valueProvider,
                    unit = unit,
                    min = min,
                    max = max,
                    sensorKey = sensorKey,
                    availWidthDp = innerW * 0.48f,
                    unitSp = chartUnitSp,
                    minSp = chartMinValSp,
                    maxSp = chartMaxValSp,
                    primaryColor = palette.textPrimary,
                    secondaryColor = palette.labelColor.copy(alpha = 0.88f),
                    warnThreshold = warnThreshold,
                    critThreshold = critThreshold,
                    alertBelow = alertBelow,
                    tintRedOnCritical = true,
                    unitBottomPadding = 1.dp,
                    gapDp = 2.5.dp
                )
            }

            Canvas(modifier = Modifier.fillMaxSize().padding(top = 4.dp)) {
            drawLine(
                color = palette.dialTrack.copy(alpha = 0.65f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1f,
                pathEffect = dashEffect
            )
            val hist = historyProvider()
            val curVal = valueProvider()
            val pts = if (hist.size >= 2) hist else listOf(min, curVal ?: min)
            linePath.reset()
            fillPath.reset()
            var lastPt = Offset(0f, size.height)

            pts.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
                val p = ((v - min) / span).toFloat().coerceIn(0f, 1f)
                val y = size.height - (p * (size.height - 8f)) - 4f
                val offset = Offset(x, y)
                lastPt = offset
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(lastPt.x, size.height)
            fillPath.close()

            drawPath(path = fillPath, brush = fillBrush)
            drawPath(
                path = linePath,
                color = palette.accent,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
            drawCircle(color = Color.White, radius = 4.5f, center = lastPt)
            drawCircle(color = palette.accent, radius = 4.5f, center = lastPt, style = Stroke(2.2f))
        }
        }
    }
}

@Composable
fun MiniMapWidget(
    gps: GpsSnapshot,
    mapProvider: MapProvider,
    activePmtilesPath: String? = null,
    mapStylePreset: MapStylePreset = MapStylePreset.DARK_CONTRAST,
    mapCameraMode: MapCameraMode = MapCameraMode.NAV_3D_45,
    mapCursorStyle: MapCursorStyle = MapCursorStyle.SPORT_ARROW,
    highContrastRoads: Boolean = true,
    isRecording: Boolean,
    isPaused: Boolean = false,
    canRecord: Boolean = true,
    recordingStatusLabel: String? = null,
    onToggleRecord: () -> Unit,
    onTogglePauseResume: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isGpsEnabled: Boolean = true,
    onEnableGps: (() -> Unit)? = null
) {
    val palette = LocalHudVisualStyle.current
    val baseMod = modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(12.dp))
        .background(Color(mapStylePreset.bgHex))
    Box(
        modifier = if (palette.showBorders) {
            baseMod.border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
        } else {
            baseMod
        }
    ) {
        DualMapCanvas(
            mapProvider = mapProvider,
            latitude = gps.latitude,
            longitude = gps.longitude,
            trail = if (isRecording) gps.trail else emptyList(),
            activePmtilesPath = activePmtilesPath,
            bearingDeg = gps.bearingDeg,
            speedKmh = gps.speedKmh,
            fixTimeMs = gps.fixTimeMs,
            followNavigation = true,
            mapStylePreset = mapStylePreset,
            mapCameraMode = mapCameraMode,
            mapCursorStyle = mapCursorStyle,
            highContrastRoads = highContrastRoads,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    when {
                        !isGpsEnabled -> Color(0xE8381E05)
                        isRecording && isPaused -> Color(0xDC261704)
                        isRecording -> Color(0xCC1A0808)
                        else -> Color(0xBF000000)
                    }
                )
                .then(
                    if (!isGpsEnabled && onEnableGps != null) {
                        Modifier
                            .border(1.dp, TorqueEvoColors.WarnAmber, RoundedCornerShape(6.dp))
                            .clickable { onEnableGps() }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isGpsEnabled) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TorqueEvoColors.WarnAmber)
                )
            } else if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPaused) TorqueEvoColors.WarnAmber else Color(0xFFEF4444))
                )
            }
            Text(
                text = when {
                    !isGpsEnabled -> if (onEnableGps != null) "GPS OFF · Tap to Enable" else "GPS OFF"
                    isRecording -> recordingStatusLabel ?: if (isPaused) "PAUSED" else "REC"
                    !gps.hasRealFix -> "Searching GPS..."
                    else -> "Live GPS"
                },
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    !isGpsEnabled -> TorqueEvoColors.WarnAmber
                    isRecording && isPaused -> Color(0xFFFCD34D)
                    isRecording -> Color(0xFFFCA5A5)
                    else -> TorqueEvoColors.TextPrimary
                }
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRecording && onTogglePauseResume != null) {
                val resumeBlocked = isPaused && !canRecord
                val pauseColor = when {
                    resumeBlocked -> Color(0xFF64748B)
                    isPaused -> palette.accent
                    else -> TorqueEvoColors.WarnAmber
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                resumeBlocked -> Color(0xCC0A0D14)
                                isPaused -> Color(0xE0091D30)
                                else -> Color(0xE01F1405)
                            }
                        )
                        .border(width = 2.dp, color = pauseColor, shape = CircleShape)
                        .semantics {
                            contentDescription = if (isPaused) "Resume Run" else "Pause Run"
                        }
                        .clickable(role = Role.Button, onClick = onTogglePauseResume),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPaused) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                            val p = Path().apply {
                                moveTo(size.width * 0.25f, size.height * 0.14f)
                                lineTo(size.width * 0.25f, size.height * 0.86f)
                                lineTo(size.width * 0.88f, size.height * 0.50f)
                                close()
                            }
                            drawPath(p, pauseColor)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(width = 3.5.dp, height = 12.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(TorqueEvoColors.WarnAmber)
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 3.5.dp, height = 12.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(TorqueEvoColors.WarnAmber)
                            )
                        }
                    }
                }
            }

            val startBlocked = !isRecording && !canRecord
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isRecording -> Color(0xE0180909)
                            startBlocked -> Color(0xB00A0D14)
                            else -> Color(0xD90A0D14)
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            isRecording -> Color(0xFFEF4444)
                            startBlocked -> Color(0x55FFFFFF)
                            else -> Color(0xE6FFFFFF)
                        },
                        shape = CircleShape
                    )
                    .semantics {
                        contentDescription = when {
                            isRecording -> "End Recording"
                            startBlocked -> "Connect OBD-II Adapter to Record"
                            else -> "Record Run"
                        }
                    }
                    .clickable(role = Role.Button, onClick = onToggleRecord),
                contentAlignment = Alignment.Center
            ) {
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFEF4444))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (startBlocked) Color(0xFF64748B) else Color(0xFFEF4444))
                    )
                }
            }
        }
    }
}

@Composable
fun FuelControlWidget(
    kplProvider: () -> Double?,
    kplUnit: String,
    paused: Boolean,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudVisualStyle.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
    ) {
        val compact = maxHeight < 72.dp || maxWidth < 155.dp
        val padH = if (compact) 7.dp else 10.dp
        val padV = if (compact) 4.dp else 8.dp
        val btnSize = if (compact) 30.dp else 36.dp
        val btnGap = 6.dp
        val textMaxW = (maxWidth.value - padH.value * 2f - btnSize.value - btnGap.value).coerceAtLeast(44f)
        val labelSpVal = fitLabelFontSizeSp(textMaxW, "KPL · AVG", minSp = 8.5f, maxSp = if (compact) 10.5f else 12f)
        val unitSpVal = if (compact) 8.5f else 10.5f
        val heightBoundMaxSp = ((maxHeight.value - padV.value * 2f - labelSpVal * 1.3f) * 0.72f)
            .coerceIn(13f, if (compact) 20f else 24f)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = btnGap),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "KPL · AVG",
                    fontSize = labelSpVal.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (compact) 0.2.sp else 0.6.sp,
                    color = palette.labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                LiveDigitsRow(
                    valueProvider = kplProvider,
                    unit = kplUnit,
                    min = 0.0,
                    max = 30.0,
                    sensorKey = "kpl_road_avg",
                    availWidthDp = textMaxW,
                    unitSp = unitSpVal,
                    minSp = 13f,
                    maxSp = heightBoundMaxSp,
                    primaryColor = if (paused) palette.textSecondary else palette.textPrimary,
                    secondaryColor = palette.textSecondary,
                    unitBottomPadding = if (compact) 1.dp else 2.dp,
                    gapDp = 2.5.dp
                )
            }

            val ringColor = if (paused) TorqueEvoColors.WarnAmber else palette.accent
            Box(
                modifier = Modifier
                    .align(Alignment.Bottom)
                    .size(btnSize)
                    .clip(CircleShape)
                    .background(if (paused) Color(0xE01A1205) else Color(0xD90A0D14))
                    .border(width = 2.dp, color = ringColor, shape = CircleShape)
                    .semantics {
                        contentDescription = if (paused) "Resume KPL Tracking" else "Pause Idle KPL"
                    }
                    .clickable(role = Role.Button, onClick = onTogglePause),
                contentAlignment = Alignment.Center
            ) {
                if (paused) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = if (compact) 3.dp else 4.dp, height = if (compact) 10.dp else 13.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(TorqueEvoColors.WarnAmber)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = if (compact) 3.dp else 4.dp, height = if (compact) 10.dp else 13.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(TorqueEvoColors.WarnAmber)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 11.dp else 14.dp)
                            .clip(CircleShape)
                            .background(ringColor)
                    )
                }
            }
        }
    }
}

@Composable
fun DtcCheckerWidget(
    report: DiagnosticReport?,
    onScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudVisualStyle.current
    val count = (report?.confirmed?.size ?: 0) + (report?.pending?.size ?: 0)
    Row(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "FAULT CHECK (03/07)",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                color = palette.labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (report == null) "Tap Scan" else if (count == 0) "0 Faults · ECU Ready" else "$count Fault(s) Found",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = when {
                    report == null -> palette.textPrimary
                    count == 0 -> TorqueEvoColors.NominalGreen
                    else -> TorqueEvoColors.CriticalRed
                }
            )
        }
        Text(
            text = "Scan",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                .clickable { onScan() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun PerfTimerWidget(
    timer: Timer0100State,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudVisualStyle.current
    val showSecondsSuffix = timer.running || timer.bestRunSec != null
    Row(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "0–100 KM/H SPRINT",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (timer.running) "%.2f".format(timer.currentSec) else timer.bestRunSec?.let { "%.2f".format(it) } ?: "ARMED",
                    fontSize = if (showSecondsSuffix) 20.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timer.running) palette.accent else palette.textPrimary,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                if (showSecondsSuffix) {
                    Text("s", fontSize = 10.sp, color = palette.textSecondary, modifier = Modifier.padding(bottom = 2.dp))
                }
            }
        }
        Text(
            text = "Reset",
            fontSize = 10.sp,
            color = palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                .clickable { onReset() }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun DataLoggerWidget(
    isRecording: Boolean,
    isPaused: Boolean = false,
    canRecord: Boolean = true,
    segmentCount: Int = 1,
    latestSampleCount: Int,
    onToggleRecord: () -> Unit,
    onTogglePauseResume: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudVisualStyle.current
    val legBadge = if (isRecording && segmentCount > 1) " · Leg $segmentCount" else ""
    Row(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "RUN LOGGER",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    isRecording && isPaused && !canRecord -> "PAUSED · NO OBD"
                    isRecording && isPaused -> "PAUSED$legBadge ($latestSampleCount pts)"
                    isRecording -> "REC$legBadge ($latestSampleCount pts)"
                    !canRecord -> "OBD Required"
                    else -> "Ready"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    isRecording && isPaused -> TorqueEvoColors.WarnAmber
                    isRecording -> TorqueEvoColors.NominalGreen
                    !canRecord -> TorqueEvoColors.TextSecondary
                    else -> palette.textPrimary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isRecording && onTogglePauseResume != null) {
                val resumeBlocked = isPaused && !canRecord
                Text(
                    text = if (isPaused) "Resume" else "Pause",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (resumeBlocked) Color(0xFF94A3B8) else Color.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                resumeBlocked -> Color(0xFF334155)
                                isPaused -> TorqueEvoColors.ElectricBlue
                                else -> TorqueEvoColors.WarnAmber
                            }
                        )
                        .clickable { onTogglePauseResume() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            val startBlocked = !isRecording && !canRecord
            Text(
                text = if (isRecording) "Stop" else "Start Run",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (startBlocked) Color(0xFF94A3B8) else Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when {
                            isRecording -> Color(0xFFDC2626)
                            startBlocked -> Color(0xFF334155)
                            else -> Color(0xFF16A34A)
                        }
                    )
                    .clickable { onToggleRecord() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun QuickRefuelWidget(
    draftCount: Int,
    feedbackText: String?,
    onQuickRefuel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudVisualStyle.current
    val isSaved = feedbackText != null
    val statusText = when {
        feedbackText != null -> feedbackText
        draftCount > 0 -> "$draftCount draft(s)"
        else -> "Ready"
    }
    val statusColor = when {
        isSaved -> TorqueEvoColors.NominalGreen
        draftCount > 0 -> TorqueEvoColors.WarnAmber
        else -> palette.textPrimary
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hudTelemetryCardChrome(palette, radiusDp = 10.dp)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        val narrow = maxWidth < 135.dp
        if (narrow) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "QUICK REFUEL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isSaved) "Saved ✓" else "Refuel",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSaved) TorqueEvoColors.ElectricBlue else Color(0xFF16A34A))
                        .clickable { onQuickRefuel() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
                if (draftCount > 0 || isSaved) {
                    Text(
                        text = statusText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "QUICK REFUEL",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.45.sp,
                        color = palette.labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isSaved) "Saved ✓" else "Refuel",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSaved) TorqueEvoColors.ElectricBlue else Color(0xFF16A34A))
                        .clickable { onQuickRefuel() }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}
