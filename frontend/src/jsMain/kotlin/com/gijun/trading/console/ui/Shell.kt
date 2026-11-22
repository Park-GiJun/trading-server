package com.gijun.trading.console.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.Session
import com.gijun.trading.console.Theme
import com.gijun.trading.console.nav.MenuItem
import com.gijun.trading.console.nav.Route
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Button as HtmlButton

private const val APP_NAME = "모의 거래"
private const val SIDE_ID = "shell-side"

@Composable
fun Shell(
    route: Route,
    content: @Composable () -> Unit,
) {
    var navOpen by remember { mutableStateOf(false) }
    LaunchedEffect(route) { navOpen = false }

    Div({
        classes("shell")
        if (navOpen) classes("is-nav-open")
    }) {
        Header({ classes("shell-topbar") }) {
            HtmlButton({
                type(ButtonType.Button)
                classes("ds-button", "ds-button-ghost", "ds-button-icon")
                attr("aria-label", if (navOpen) "메뉴 닫기" else "메뉴 열기")
                attr("aria-expanded", navOpen.toString())
                attr("aria-controls", SIDE_ID)
                onClick { navOpen = !navOpen }
            }) { Icon(if (navOpen) "x" else "menu") }
            Span({ classes("shell-topbar-title") }) { Text(APP_NAME) }
        }
        HtmlButton({
            type(ButtonType.Button)
            classes("shell-backdrop")
            attr("aria-label", "메뉴 닫기")
            attr("tabindex", "-1")
            onClick { navOpen = false }
        })
        Aside({
            id(SIDE_ID)
            classes("shell-side")
        }) {
            AppLink(Route.MARKET_URL, "shell-brand") {
                Span({ classes("shell-brand-mark") }) { Icon("chart-line") }
                Span { Text(APP_NAME) }
            }
            Nav({
                classes("shell-nav")
                attr("aria-label", "주 메뉴")
            }) {
                MenuItem.entries.forEach { item ->
                    AppLink(item.url, "shell-nav-item", current = item.isActive(route)) {
                        Icon(item.icon)
                        Span { Text(item.label) }
                    }
                }
            }
            Div({ classes("shell-side-foot") }) {
                if (Backend.DEMO_MODE) {
                    P({ classes("shell-note") }) { Text("더미 데이터로 동작합니다. 새로고침하면 처음 상태로 돌아갑니다.") }
                }
                val email = Session.email
                if (email != null) {
                    P({
                        classes("shell-user")
                        attr("title", email)
                    }) { Text(email) }
                    Button("로그아웃", ButtonVariant.Ghost, icon = "log-out") {
                        Session.signOut()
                        Router.go(Route.MARKET_URL)
                    }
                } else {
                    Button("로그인", ButtonVariant.Ghost, icon = "log-in") { Router.go(Route.LOGIN_URL) }
                }
                Button(
                    label = if (Theme.isDark) "밝은 화면" else "어두운 화면",
                    variant = ButtonVariant.Ghost,
                    icon = if (Theme.isDark) "sun" else "moon",
                ) { Theme.toggle() }
            }
        }
        Main({ classes("shell-main") }) {
            Div({ classes("page") }) { content() }
        }
    }
}
