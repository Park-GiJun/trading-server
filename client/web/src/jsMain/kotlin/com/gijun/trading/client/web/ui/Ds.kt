package com.gijun.trading.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.js.Promise
import kotlinx.coroutines.await
import org.jetbrains.compose.web.dom.TagElement
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

enum class Tone(
    val key: String,
) {
    Info("info"),
    Success("success"),
    Warning("warning"),
    Danger("danger"),
}

class GridColumn(
    val key: String,
    val label: String,
    val width: Int? = null,
    val numeric: Boolean = false,
    val align: String? = null,
    val render: ((dynamic, dynamic) -> String)? = null,
) {
    fun toJs(): Any {
        val render = this.render
        val renderer: ((dynamic, dynamic) -> String)? = render
        return dsObject(
            "key" to key,
            "label" to label,
            "width" to width,
            "type" to if (numeric) "number" else null,
            "align" to align,
            "render" to renderer,
        )
    }
}

@Composable
fun DsGrid(
    columns: List<GridColumn>,
    rows: List<Any>,
    rowKey: String,
    emptyText: String,
    height: Int? = null,
    onRowClick: ((dynamic) -> Unit)? = null,
    onAction: ((String) -> Unit)? = null,
) {
    var element by remember { mutableStateOf<HTMLElement?>(null) }
    TagElement<HTMLElement>(
        tagName = "ds-grid",
        applyAttrs = {
            attr("empty-text", emptyText)
            if (height != null) attr("height", height.toString())
            if (onRowClick != null) classes("is-clickable")
            ref { mounted ->
                mounted.asDynamic().rowKey = rowKey
                mounted.asDynamic().columns = columns.map { it.toJs() }.toTypedArray()
                val rowListener: (Event) -> Unit = { event -> onRowClick?.invoke(event.asDynamic().detail.row) }
                val actionListener: (Event) -> Unit = { event ->
                    val target = event.target.unsafeCast<Element?>()?.closest("[data-action]")
                    val action = target?.getAttribute("data-action")
                    if (action != null) onAction?.invoke(action)
                }
                mounted.addEventListener("row-click", rowListener)
                mounted.addEventListener("click", actionListener)
                element = mounted
                onDispose {
                    mounted.removeEventListener("row-click", rowListener)
                    mounted.removeEventListener("click", actionListener)
                    element = null
                }
            }
        },
        content = null,
    )
    val mounted = element
    DisposableEffect(mounted, rows) {
        if (mounted != null) applyRows(mounted.asDynamic(), rows.toTypedArray(), rowKey)
        onDispose { }
    }
}

private fun applyRows(
    grid: dynamic,
    next: Array<Any>,
    rowKey: String,
) {
    val signature = JSON.stringify(next)
    if (grid.appliedRows == signature) return
    grid.appliedRows = signature
    val current: Array<dynamic> = grid.rows
    val sameKeys = current.size == next.size && next.indices.all { current[it][rowKey] == next[it].asDynamic()[rowKey] }
    if (sameKeys && next.isNotEmpty()) {
        val assign: dynamic = js("Object.assign")
        next.forEachIndexed { index, row -> assign(current[index], row) }
        grid.resetChanges()
    } else {
        grid.rows = next
    }
}

fun dsObject(vararg pairs: Pair<String, Any?>): Any {
    val target: dynamic = js("({})")
    pairs.forEach { (key, value) -> if (value != null) target[key] = value }
    return target.unsafeCast<Any>()
}

fun escapeHtml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

fun toast(
    message: String,
    tone: Tone = Tone.Info,
) {
    val elements: dynamic = js("globalThis.DsElements")
    elements.toast(message, dsObject("tone" to tone.key))
}

suspend fun confirm(
    title: String,
    message: String,
    confirmText: String,
    tone: Tone = Tone.Info,
): Boolean {
    val elements: dynamic = js("globalThis.DsElements")
    val asked: Promise<Boolean> =
        elements.confirm(dsObject("title" to title, "message" to message, "confirmText" to confirmText, "tone" to tone.key))
    return asked.await()
}
