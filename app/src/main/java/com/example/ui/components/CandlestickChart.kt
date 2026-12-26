package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatAssetPrice
import com.example.data.model.Candle
import com.example.data.model.Trade
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderSubtle
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun CandlestickChart(
    symbol: String,
    candles: List<Candle>,
    currentPrice: Double,
    activeTrades: List<Trade>,
    isLiveConnected: Boolean,
    sourceLabel: String,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    var crosshairX by remember { mutableStateOf<Float?>(null) }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }

    Surface(
        color = NovaBgDeep,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NovaBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Chart top HUD strip (OHLC crosshair readout OR feed indicator)
            val inspectedCandle = remember(crosshairX, candles) {
                val x = crosshairX
                if (x == null || candles.isEmpty()) null
                else {
                    val idx = x.toInt().coerceIn(0, candles.lastIndex)
                    candles[idx]
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (inspectedCandle != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudOhlc("O", formatAssetPrice(inspectedCandle.open, symbol), NovaText)
                        HudOhlc("H", formatAssetPrice(inspectedCandle.high, symbol), NovaGreen)
                        HudOhlc("L", formatAssetPrice(inspectedCandle.low, symbol), NovaRed)
                        HudOhlc("C", formatAssetPrice(inspectedCandle.close, symbol), NovaGold)
                    }
                } else {
                    Text(
                        text = sourceLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (isLiveConnected) NovaGreen else NovaGold,
                    )
                }

                if (inspectedCandle != null) {
                    Text(
                        text = timeFormat.format(Date(inspectedCandle.timeMs)),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = NovaTextMuted,
                    )
                } else {
                    Text(
                        text = "Hold to inspect",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = NovaTextMuted,
                    )
                }
            }

            if (candles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Loading market candles…",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = NovaTextMuted,
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                        .pointerInput(candles.size) {
                            detectTapGestures(
                                onTap = { crosshairX = null },
                            )
                        }
                        .pointerInput(candles.size) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val chartW = (size.width - 68.dp.toPx()).coerceAtLeast(1f)
                                    val visible = candles.takeLast(42).size.coerceAtLeast(1)
                                    val ratio = (offset.x / chartW).coerceIn(0f, 0.999f)
                                    crosshairX = (candles.size - visible + ratio * visible)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val chartW = (size.width - 68.dp.toPx()).coerceAtLeast(1f)
                                    val visible = candles.takeLast(42).size.coerceAtLeast(1)
                                    val ratio = (change.position.x / chartW).coerceIn(0f, 0.999f)
                                    crosshairX = (candles.size - visible + ratio * visible)
                                },
                                onDragEnd = { crosshairX = null },
                                onDragCancel = { crosshairX = null },
                            )
                        },
                ) {
                    val visibleCandles = candles.takeLast(42)
                    val axisWidth = 66.dp.toPx()
                    val timeAxisHeight = 20.dp.toPx()
                    val chartWidth = (size.width - axisWidth).coerceAtLeast(40f)
                    val chartHeight = (size.height - timeAxisHeight).coerceAtLeast(40f)

                    // Subtle atmospheric background gradient
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(NovaPanel.copy(alpha = 0.25f), Color.Transparent),
                            startY = 0f,
                            endY = chartHeight,
                        ),
                        size = Size(chartWidth, chartHeight),
                    )

                    var minPrice = visibleCandles.minOf { it.low }
                    var maxPrice = visibleCandles.maxOf { it.high }
                    activeTrades.filter { it.assetSymbol == symbol }.forEach { t ->
                        minPrice = min(minPrice, t.entryPrice)
                        maxPrice = max(maxPrice, t.entryPrice)
                    }
                    minPrice = min(minPrice, currentPrice)
                    maxPrice = max(maxPrice, currentPrice)
                    val span = (maxPrice - minPrice).takeIf { it > 0.0 } ?: (currentPrice * 0.002)
                    val pad = span * 0.14
                    val plotMin = minPrice - pad
                    val plotMax = maxPrice + pad
                    val plotRange = (plotMax - plotMin).coerceAtLeast(1e-6)

                    fun priceToY(p: Double): Float {
                        val norm = ((p - plotMin) / plotRange).toFloat().coerceIn(0f, 1f)
                        return chartHeight * (1f - norm)
                    }

                    // Horizontal grid lines + price labels
                    val gridRows = 4
                    val axisStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = NovaTextMuted,
                    )
                    for (r in 0..gridRows) {
                        val y = (chartHeight / gridRows) * r
                        drawLine(
                            color = NovaBorderSubtle,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                        val levelPrice = plotMax - (plotRange * r / gridRows)
                        val label = formatAssetPrice(levelPrice, symbol)
                        val measured = textMeasurer.measure(label, axisStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(chartWidth + 6.dp.toPx(), (y - measured.size.height / 2f).coerceAtLeast(0f)),
                        )
                    }

                    // Volume bars at bottom 18%
                    val maxVol = visibleCandles.maxOf { it.volume }.coerceAtLeast(1.0)
                    val slotW = chartWidth / visibleCandles.size.coerceAtLeast(1)
                    val bodyW = (slotW * 0.62f).coerceIn(3f, 18f)

                    visibleCandles.forEachIndexed { idx, candle ->
                        val cx = idx * slotW + slotW / 2f
                        val isBull = candle.close >= candle.open
                        val color = if (isBull) NovaGreen else NovaRed

                        // Volume histogram
                        val volH = ((candle.volume / maxVol) * (chartHeight * 0.16f)).toFloat()
                        drawRect(
                            color = color.copy(alpha = 0.15f),
                            topLeft = Offset(cx - bodyW / 2f, chartHeight - volH),
                            size = Size(bodyW, volH),
                        )

                        // Wick
                        val yHigh = priceToY(candle.high)
                        val yLow = priceToY(candle.low)
                        drawLine(
                            color = color.copy(alpha = 0.9f),
                            start = Offset(cx, yHigh),
                            end = Offset(cx, yLow),
                            strokeWidth = 1.4.dp.toPx(),
                        )

                        // Body
                        val yOpen = priceToY(candle.open)
                        val yClose = priceToY(candle.close)
                        val top = min(yOpen, yClose)
                        val bodyH = max(abs(yClose - yOpen), 2.dp.toPx())
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(cx - bodyW / 2f, top),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                        )

                        // Bottom time labels every ~10 candles
                        if (idx == 0 || idx % 10 == 0 || idx == visibleCandles.lastIndex) {
                            val tLabel = timeFormat.format(Date(candle.timeMs))
                            val tMeasured = textMeasurer.measure(tLabel, axisStyle)
                            drawText(
                                textLayoutResult = tMeasured,
                                topLeft = Offset(
                                    (cx - tMeasured.size.width / 2f).coerceIn(0f, chartWidth - tMeasured.size.width),
                                    chartHeight + 4.dp.toPx(),
                                ),
                            )
                        }
                    }

                    // Active open trade entry price lines
                    val entryDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    activeTrades.filter { it.assetSymbol == symbol }.forEach { trade ->
                        val ey = priceToY(trade.entryPrice)
                        val tColor = if (trade.direction == "BUY") NovaGreen else NovaRed
                        drawLine(
                            color = tColor.copy(alpha = 0.85f),
                            start = Offset(0f, ey),
                            end = Offset(chartWidth, ey),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = entryDash,
                        )
                        drawCircle(
                            color = tColor,
                            radius = 4.dp.toPx(),
                            center = Offset(10.dp.toPx(), ey),
                        )
                        val tagStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            color = NovaBgDeep,
                        )
                        val tagText = "${if (trade.direction == "BUY") "▲" else "▼"} ${formatAssetPrice(trade.entryPrice, symbol)}"
                        val tagMeas = textMeasurer.measure(tagText, tagStyle)
                        val pillW = tagMeas.size.width + 10.dp.toPx()
                        val pillH = tagMeas.size.height + 4.dp.toPx()
                        drawRoundRect(
                            color = tColor,
                            topLeft = Offset(18.dp.toPx(), ey - pillH / 2f),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        drawText(
                            textLayoutResult = tagMeas,
                            topLeft = Offset(23.dp.toPx(), ey - tagMeas.size.height / 2f),
                        )
                    }

                    // Live price dashed horizontal line + right-axis glowing badge
                    val liveY = priceToY(currentPrice)
                    drawLine(
                        color = NovaGold.copy(alpha = 0.9f),
                        start = Offset(0f, liveY),
                        end = Offset(chartWidth, liveY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                    )
                    val liveText = formatAssetPrice(currentPrice, symbol)
                    val liveStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = NovaBgDeep,
                    )
                    val liveMeasured = textMeasurer.measure(liveText, liveStyle)
                    val badgeH = liveMeasured.size.height + 6.dp.toPx()
                    drawRoundRect(
                        color = NovaGold,
                        topLeft = Offset(chartWidth + 2.dp.toPx(), (liveY - badgeH / 2f).coerceIn(0f, chartHeight - badgeH)),
                        size = Size(axisWidth - 4.dp.toPx(), badgeH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    drawText(
                        textLayoutResult = liveMeasured,
                        topLeft = Offset(
                            chartWidth + 6.dp.toPx(),
                            (liveY - liveMeasured.size.height / 2f).coerceIn(3f, chartHeight - liveMeasured.size.height - 3f),
                        ),
                    )

                    // Crosshair vertical line if user drags
                    val cIdxRaw = crosshairX
                    if (cIdxRaw != null) {
                        val visibleStart = candles.size - visibleCandles.size
                        val localIdx = (cIdxRaw.toInt() - visibleStart).coerceIn(0, visibleCandles.lastIndex)
                        val cx = localIdx * slotW + slotW / 2f
                        drawLine(
                            color = NovaText.copy(alpha = 0.5f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, chartHeight),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudOhlc(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = NovaTextMuted,
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = color,
        )
    }
}
