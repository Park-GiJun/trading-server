package com.gijun.trading.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.trading.client.contract.OrderStatus
import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.api.ApiException
import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.Order
import com.gijun.trading.client.core.model.isActive
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.core.text.label
import com.gijun.trading.client.web.Backend
import com.gijun.trading.client.web.Router
import com.gijun.trading.client.web.ui.Card
import com.gijun.trading.client.web.ui.DsGrid
import com.gijun.trading.client.web.ui.GridColumn
import com.gijun.trading.client.web.ui.LoadView
import com.gijun.trading.client.web.ui.PageHeader
import com.gijun.trading.client.web.ui.Segmented
import com.gijun.trading.client.web.ui.Tone
import com.gijun.trading.client.web.ui.confirm
import com.gijun.trading.client.web.ui.dsObject
import com.gijun.trading.client.web.ui.rememberLoad
import com.gijun.trading.client.web.ui.toast
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLElement

private enum class OrderFilter(
    val label: String,
) {
    ALL("전체"),
    ACTIVE("미체결"),
    FILLED("체결"),
    CLOSED("취소 · 거절"),
    ;

    fun accepts(order: Order): Boolean =
        when (this) {
            ALL -> true
            ACTIVE -> order.status.isActive
            FILLED -> order.status == OrderStatus.FILLED
            CLOSED -> order.status == OrderStatus.CANCELLED || order.status == OrderStatus.REJECTED
        }

    val emptyText: String
        get() =
            when (this) {
                ALL -> "아직 낸 주문이 없습니다. 종목 화면에서 주문해 보세요"
                ACTIVE -> "미체결 주문이 없습니다"
                FILLED -> "체결된 주문이 없습니다"
                CLOSED -> "취소되거나 거절된 주문이 없습니다"
            }
}

private val COLUMNS =
    listOf(
        GridColumn("createdAtText", "주문 시각", width = 150),
        GridColumn("symbol", "종목", width = 90),
        GridColumn("sideLabel", "구분", width = 70, render = { value, row -> "<span class=\"${row.sideClass}\">$value</span>" }),
        GridColumn("price", "가격", width = 110, numeric = true),
        GridColumn("quantity", "수량", width = 90, numeric = true),
        GridColumn("filledQuantity", "체결", width = 90, numeric = true),
        GridColumn("remainingQuantity", "미체결", width = 90, numeric = true),
        GridColumn("statusLabel", "상태", width = 110, render = { value, row ->
            "<span class=\"${row.statusClass}\" title=\"${row.statusNote}\">$value</span>"
        }),
        GridColumn("action", "취소", width = 90, align = "center", render = { _, row ->
            if (row.active == true) {
                "<button type=\"button\" class=\"ds-button ds-button-danger-soft ds-button-sm\" data-action=\"${row.orderId}\">취소</button>"
            } else {
                ""
            }
        }),
    )

@Composable
fun OrdersPage() {
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(OrderFilter.ALL) }
    val orders = rememberLoad { Backend.api.orders() }

    PageHeader("주문 내역", "내가 낸 주문과 체결 상태입니다.")
    Card {
        Segmented("주문 상태", OrderFilter.entries.map { it to it.label }, filter) { filter = it }
        LoadView(orders, "주문을 불러오는 중") { all ->
            DsGrid(
                columns = COLUMNS,
                rows = all.filter(filter::accepts).map(::toRow),
                rowKey = "orderId",
                emptyText = filter.emptyText,
                onRowClick = { row -> Router.go(Route.stockUrl(row.symbol.unsafeCast<String>())) },
                onAction = { orderId ->
                    val order = all.firstOrNull { it.orderId == orderId } ?: return@DsGrid
                    scope.launch {
                        val agreed =
                            confirm(
                                title = "주문 취소",
                                message =
                                    "${order.symbol} ${order.side.label} ${Format.won(order.price)}, " +
                                        "미체결 ${Format.quantity(order.remainingQuantity)}를 취소합니다. 이미 체결된 수량은 되돌리지 않습니다.",
                                confirmText = "주문 취소",
                                tone = Tone.Danger,
                            )
                        if (!agreed) return@launch
                        try {
                            Backend.api.cancelOrder(orderId)
                            toast("주문을 취소했습니다", Tone.Success)
                            document.querySelector(".ds-grid-viewport").unsafeCast<HTMLElement?>()?.focus()
                        } catch (e: ApiException) {
                            toast(e.message, Tone.Danger)
                        }
                    }
                },
            )
        }
    }
}

private fun toRow(order: Order): Any =
    dsObject(
        "orderId" to order.orderId,
        "createdAtText" to Format.dateTime(order.createdAt),
        "symbol" to order.symbol,
        "sideLabel" to order.side.label,
        "sideClass" to if (order.side == Side.BUY) "is-up" else "is-down",
        "price" to order.price.toDouble(),
        "quantity" to order.quantity.toDouble(),
        "filledQuantity" to order.filledQuantity.toDouble(),
        "remainingQuantity" to order.remainingQuantity.toDouble(),
        "statusLabel" to order.status.label,
        "statusClass" to statusClass(order.status),
        "statusNote" to if (order.status == OrderStatus.REJECTED) rejectMessage(order.rejectReason) else "",
        "active" to order.status.isActive,
    )

private fun statusClass(status: OrderStatus): String =
    when (status) {
        OrderStatus.FILLED -> "ds-badge ds-badge-success"
        OrderStatus.OPEN, OrderStatus.PARTIALLY_FILLED -> "ds-badge ds-badge-info"
        OrderStatus.REJECTED -> "ds-badge ds-badge-danger"
        OrderStatus.PENDING, OrderStatus.CANCEL_REQUESTED -> "ds-badge ds-badge-warning"
        OrderStatus.CANCELLED -> "ds-badge"
    }
