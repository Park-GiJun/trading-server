package com.gijun.trading.client.web.ui

import androidx.compose.runtime.Composable
import com.gijun.trading.client.contract.TickSizes
import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.Candle
import org.jetbrains.compose.web.ExperimentalComposeWebSvgApi
import org.jetbrains.compose.web.svg.Line
import org.jetbrains.compose.web.svg.Rect
import org.jetbrains.compose.web.svg.Svg
import org.jetbrains.compose.web.svg.SvgText

private const val WIDTH = 720
private const val HEIGHT = 280
private const val PRICE_AXIS = 64
private const val TIME_AXIS = 20
private const val TOP_PADDING = 8
private const val VISIBLE_CANDLES = 60
private const val GRID_LINES = 4
private const val TIME_LABELS = 5
private const val MIN_BODY_HEIGHT = 1.0
private const val BODY_RATIO = 0.62

@OptIn(ExperimentalComposeWebSvgApi::class)
@Composable
fun CandleChart(candles: List<Candle>) {
    val visible = candles.takeLast(VISIBLE_CANDLES)
    if (visible.isEmpty()) {
        StateBlock("chart-line", "아직 체결이 없습니다", "첫 체결이 나오면 1분 캔들이 그려집니다.")
        return
    }
    val highest = visible.maxOf { it.high }
    val lowest = visible.minOf { it.low }
    val padding = maxOf(TickSizes.of(lowest.coerceAtLeast(1)), (highest - lowest) / 10)
    val top = highest + padding
    val bottom = (lowest - padding).coerceAtLeast(0)
    val range = (top - bottom).coerceAtLeast(1).toDouble()
    val plotWidth = (WIDTH - PRICE_AXIS).toDouble()
    val plotHeight = (HEIGHT - TIME_AXIS - TOP_PADDING).toDouble()
    val slot = plotWidth / VISIBLE_CANDLES
    val offset = VISIBLE_CANDLES - visible.size

    fun y(price: Long): Double = TOP_PADDING + (top - price) / range * plotHeight

    Svg(viewBox = "0 0 $WIDTH $HEIGHT", attrs = {
        classes("candle-chart")
        attr("role", "img")
        attr("aria-label", "1분 캔들 차트. 최근 ${visible.size}개, 저가 ${Format.won(lowest)}, 고가 ${Format.won(highest)}")
    }) {
        for (index in 0..GRID_LINES) {
            val price = top - (top - bottom) * index / GRID_LINES
            val lineY = y(price)
            Line(0, lineY, plotWidth, lineY, attrs = { classes("candle-grid") })
            SvgText(Format.number(price), plotWidth + 6, lineY + 4, attrs = { classes("candle-axis") })
        }
        visible.forEachIndexed { index, candle ->
            val center = (offset + index + 0.5) * slot
            val rising = candle.close >= candle.open
            val bodyTop = y(maxOf(candle.open, candle.close))
            val bodyBottom = y(minOf(candle.open, candle.close))
            val tone = if (rising) "is-up" else "is-down"
            Line(center, y(candle.high), center, y(candle.low), attrs = { classes("candle-wick", tone) })
            Rect(
                center - slot * BODY_RATIO / 2,
                bodyTop,
                slot * BODY_RATIO,
                (bodyBottom - bodyTop).coerceAtLeast(MIN_BODY_HEIGHT),
                attrs = { classes("candle-body", tone) },
            )
        }
        val step = (visible.size / TIME_LABELS).coerceAtLeast(1)
        visible.forEachIndexed { index, candle ->
            if (index > 0 && index % step == 0) {
                SvgText(
                    Format.minute(candle.bucketStart),
                    (offset + index + 0.5) * slot,
                    HEIGHT - 5,
                    attrs = { classes("candle-axis", "is-time") },
                )
            }
        }
    }
}
