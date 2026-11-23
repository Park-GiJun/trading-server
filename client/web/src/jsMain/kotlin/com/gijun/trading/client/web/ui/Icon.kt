package com.gijun.trading.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.ExperimentalComposeWebSvgApi
import org.jetbrains.compose.web.svg.Svg
import org.jetbrains.compose.web.svg.Use

private const val SPRITE = "/ds/icons/sprite.svg"

@OptIn(ExperimentalComposeWebSvgApi::class)
@Composable
fun Icon(
    name: String,
    vararg classNames: String,
) {
    Svg(attrs = {
        classes("ds-icon", *classNames)
        attr("aria-hidden", "true")
        attr("focusable", "false")
    }) {
        Use("$SPRITE#ds-$name")
    }
}
