package com.gijun.trading.console.ui

import androidx.compose.runtime.Composable
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.Session
import com.gijun.trading.console.Theme
import com.gijun.trading.console.nav.MenuItem
import com.gijun.trading.console.nav.Route
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Footer
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val APP_NAME = "모의 거래"

@Composable
fun Shell(
    route: Route,
    content: @Composable () -> Unit,
) {
    Div({ classes("shell") }) {
        Header({ classes("shell-top") }) {
            Div({ classes("shell-top-inner") }) {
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
                Div({ classes("shell-actions") }) {
                    IconButton(
                        icon = if (Theme.isDark) "sun" else "moon",
                        label = if (Theme.isDark) "밝은 화면으로 바꾸기" else "어두운 화면으로 바꾸기",
                    ) { Theme.toggle() }
                    val email = Session.email
                    if (email != null) {
                        Span({
                            classes("shell-user")
                            attr("title", email)
                        }) { Text(email) }
                        Button("로그아웃", ButtonVariant.Secondary, icon = "log-out") {
                            Session.signOut()
                            Router.go(Route.MARKET_URL)
                        }
                    } else {
                        Button("로그인", ButtonVariant.Primary, icon = "log-in") { Router.go(Route.LOGIN_URL) }
                    }
                }
            }
        }
        Main({ classes("shell-main") }) {
            Div({ classes("page") }) { content() }
        }
        if (Backend.DEMO_MODE) {
            Footer({ classes("shell-foot") }) {
                P({ classes("shell-note") }) { Text("더미 데이터로 동작합니다. 새로고침하면 처음 상태로 돌아갑니다.") }
            }
        }
    }
}
