package com.gijun.trading.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.browser.document
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.asList

private const val SCROLL_LOCK_CLASS = "is-sheet-open"
private const val FOCUSABLE =
    "a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), " +
        "[tabindex]:not([tabindex=\"-1\"])"

fun cyclesFocus(
    container: Element,
    backward: Boolean,
): Boolean {
    val focusable =
        container
            .querySelectorAll(FOCUSABLE)
            .asList()
            .map { it.unsafeCast<HTMLElement>() }
            .filter { it.offsetParent != null }
    if (focusable.isEmpty()) return false
    val index = focusable.indexOf(document.activeElement)
    val next =
        when {
            index < 0 -> if (backward) focusable.lastIndex else 0
            backward -> (index - 1 + focusable.size) % focusable.size
            else -> (index + 1) % focusable.size
        }
    focusable[next].focus()
    return true
}

fun focusElement(selector: String) {
    document.querySelector(selector).unsafeCast<HTMLElement?>()?.focus()
}

@Composable
fun ScrollLock(locked: Boolean) {
    DisposableEffect(locked) {
        val root = document.documentElement
        if (locked) root?.classList?.add(SCROLL_LOCK_CLASS)
        onDispose { root?.classList?.remove(SCROLL_LOCK_CLASS) }
    }
}
