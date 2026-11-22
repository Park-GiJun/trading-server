package com.gijun.trading.console.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.Watchlist
import com.gijun.trading.console.api.ApiException
import com.gijun.trading.console.model.Listing
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Button as HtmlButton

private const val AVATAR_TONES = 4

sealed interface Load<out T> {
    data object Loading : Load<Nothing>

    data class Ready<T>(
        val value: T,
    ) : Load<T>

    data class Failed(
        val message: String,
    ) : Load<Nothing>
}

@Composable
fun <T> rememberLoad(
    vararg keys: Any?,
    block: suspend () -> T,
): Load<T> {
    var state by remember(*keys) { mutableStateOf<Load<T>>(Load.Loading) }
    LaunchedEffect(*keys, Backend.version) {
        state =
            try {
                Load.Ready(block())
            } catch (e: ApiException) {
                Load.Failed(e.message)
            }
    }
    return state
}

@Composable
fun <T> LoadView(
    load: Load<T>,
    loadingLabel: String,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        is Load.Loading -> Div({ classes("state") }) { Spinner(loadingLabel) }
        is Load.Failed -> StateBlock("circle-alert", "불러오지 못했습니다", load.message, danger = true)
        is Load.Ready -> content(load.value)
    }
}

@Composable
fun PageHeader(
    title: String,
    sub: String? = null,
    lead: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
) {
    Div({ classes("page-header") }) {
        Div({ classes("page-header-text") }) {
            lead()
            H1({ classes("page-title") }) { Text(title) }
            if (sub != null) P({ classes("page-sub") }) { Text(sub) }
        }
        Div({ classes("page-actions") }) { actions() }
    }
}

@Composable
fun Card(
    title: String? = null,
    vararg classNames: String,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Section({ classes("card", *classNames) }) {
        if (title != null) {
            Div({ classes("card-head") }) {
                H2({ classes("card-title") }) { Text(title) }
                actions()
            }
        }
        content()
    }
}

@Composable
fun Stat(
    label: String,
    value: String,
    note: String? = null,
    direction: Int = 0,
) {
    Div({ classes("stat") }) {
        Div({ classes("stat-label") }) { Text(label) }
        Div({ classes("stat-value", *directionClasses(direction)) }) { Text(value) }
        if (note != null) Div({ classes("stat-note", *directionClasses(direction)) }) { Text(note) }
    }
}

fun directionClasses(direction: Int): Array<String> =
    when {
        direction > 0 -> arrayOf("is-up")
        direction < 0 -> arrayOf("is-down")
        else -> emptyArray()
    }

fun directionClass(value: Long): String =
    when {
        value > 0 -> "is-up"
        value < 0 -> "is-down"
        else -> "is-flat"
    }

enum class ButtonVariant(
    val classNames: List<String>,
) {
    Primary(listOf("ds-button")),
    Secondary(listOf("ds-button", "ds-button-secondary")),
    Ghost(listOf("ds-button", "ds-button-ghost")),
    DangerSoft(listOf("ds-button", "ds-button-danger-soft")),
}

@Composable
fun Button(
    label: String,
    variant: ButtonVariant = ButtonVariant.Secondary,
    icon: String? = null,
    small: Boolean = false,
    large: Boolean = false,
    block: Boolean = false,
    enabled: Boolean = true,
    submit: Boolean = false,
    extraClass: String? = null,
    onClick: () -> Unit = {},
) {
    HtmlButton({
        classes(*variant.classNames.toTypedArray())
        if (small) classes("ds-button-sm")
        if (large) classes("ds-button-lg")
        if (block) classes("ds-button-block")
        if (extraClass != null) classes(extraClass)
        type(if (submit) ButtonType.Submit else ButtonType.Button)
        if (!enabled) disabled()
        if (!submit) onClick { onClick() }
    }) {
        if (icon != null) Icon(icon)
        Span { Text(label) }
    }
}

@Composable
fun IconButton(
    icon: String,
    label: String,
    extraClass: String? = null,
    expanded: Boolean? = null,
    controls: String? = null,
    onClick: () -> Unit,
) {
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon")
        if (extraClass != null) classes(extraClass)
        type(ButtonType.Button)
        attr("aria-label", label)
        if (expanded != null) attr("aria-expanded", expanded.toString())
        if (controls != null) attr("aria-controls", controls)
        onClick { onClick() }
    }) { Icon(icon) }
}

@Composable
fun StarButton(listing: Listing) {
    val starred = Watchlist.contains(listing.symbol)
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon", "star-button")
        type(ButtonType.Button)
        attr("aria-pressed", starred.toString())
        attr("aria-label", "${listing.name} 관심 종목")
        attr("title", if (starred) "관심 종목에서 빼기" else "관심 종목에 넣기")
        onClick { Watchlist.toggle(listing.symbol) }
    }) { Icon("star") }
}

@Composable
fun AppLink(
    url: String,
    vararg classNames: String,
    current: Boolean = false,
    content: @Composable () -> Unit,
) {
    A(href = url, attrs = {
        classes(*classNames)
        if (current) attr("aria-current", "page")
        onClick { event ->
            if (event.ctrlKey || event.metaKey || event.shiftKey || event.button.toInt() != 0) return@onClick
            event.preventDefault()
            Router.go(url)
        }
    }) { content() }
}

@Composable
fun Badge(
    label: String,
    tone: Tone? = null,
) {
    Span({
        classes("ds-badge")
        if (tone != null) classes("ds-badge-${tone.key}")
    }) { Text(label) }
}

@Composable
fun Avatar(
    listing: Listing,
    large: Boolean = false,
    small: Boolean = false,
) {
    Span({
        classes("avatar", "is-tone-" + listing.symbol.sumOf { it.code } % AVATAR_TONES)
        if (large) classes("is-lg")
        if (small) classes("is-sm")
        attr("aria-hidden", "true")
    }) {
        Text(listing.name.take(1))
        val imagePath = listing.imagePath
        if (imagePath != null) {
            Img(src = imagePath, alt = "", attrs = {
                classes("avatar-image")
                attr("loading", "lazy")
                attr("decoding", "async")
                attr("onerror", "this.remove()")
            })
        }
    }
}

@Composable
fun <T> Segmented(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    vararg classNames: String,
    onSelect: (T) -> Unit,
) {
    Div({
        classes("ds-segmented", *classNames)
        attr("role", "group")
        attr("aria-label", label)
    }) {
        options.forEach { (value, text) ->
            HtmlButton({
                classes("ds-segment")
                type(ButtonType.Button)
                attr("aria-pressed", (value == selected).toString())
                onClick { onSelect(value) }
            }) { Text(text) }
        }
    }
}

@Composable
fun Spinner(label: String) {
    Span({
        classes("spinner")
        attr("role", "status")
    }) {
        Icon("loader-circle", "spinner-icon")
        Span { Text(label) }
    }
}

@Composable
fun StateBlock(
    icon: String,
    title: String,
    body: String,
    danger: Boolean = false,
    action: @Composable () -> Unit = {},
) {
    Div({
        classes("state")
        if (danger) classes("is-danger")
        attr("role", if (danger) "alert" else "status")
    }) {
        Icon(icon, "ds-icon-xl", "state-icon")
        P({ classes("state-title") }) { Text(title) }
        P({ classes("state-body") }) { Text(body) }
        action()
    }
}
