package com.gijun.trading.console.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.Session
import com.gijun.trading.console.api.ApiException
import com.gijun.trading.console.demo.DemoExchange
import com.gijun.trading.console.format.Format
import com.gijun.trading.console.model.AccountSummary
import com.gijun.trading.console.model.Listing
import com.gijun.trading.console.model.Order
import com.gijun.trading.console.model.OrderRules
import com.gijun.trading.console.model.OrderStatus
import com.gijun.trading.console.model.PlaceOrderRequest
import com.gijun.trading.console.model.Side
import com.gijun.trading.console.nav.Route
import com.gijun.trading.console.ui.Button
import com.gijun.trading.console.ui.ButtonVariant
import com.gijun.trading.console.ui.IconButton
import com.gijun.trading.console.ui.Load
import com.gijun.trading.console.ui.Segmented
import com.gijun.trading.console.ui.StateBlock
import com.gijun.trading.console.ui.Tone
import com.gijun.trading.console.ui.toast
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val PRICE_ID = "order-price"
private const val QUANTITY_ID = "order-quantity"
private const val PRICE_NOTE_ID = "order-price-note"
private const val QUANTITY_NOTE_ID = "order-quantity-note"
private val QUICK_RATIOS = listOf(10 to "10%", 25 to "25%", 50 to "50%", 100 to "최대")

class OrderDraft(
    initialPrice: Long,
) {
    var side by mutableStateOf(Side.BUY)
    var priceText by mutableStateOf(initialPrice.toString())
    var quantityText by mutableStateOf("")

    val price: Long? get() = priceText.toLongOrNull()

    val quantity: Long? get() = quantityText.toLongOrNull()
}

@Composable
fun OrderForm(
    listing: Listing,
    draft: OrderDraft,
    account: Load<AccountSummary>,
    onPlaced: () -> Unit = {},
) {
    if (!Session.isSignedIn) {
        StateBlock("lock", "로그인하면 주문할 수 있습니다", "종목과 시세는 로그인 없이 볼 수 있습니다.") {
            Button("로그인", ButtonVariant.Primary, icon = "log-in") { Router.go(Route.LOGIN_URL) }
        }
        return
    }
    val scope = rememberCoroutineScope()
    var submitting by remember { mutableStateOf(false) }
    val summary = (account as? Load.Ready)?.value
    val availableCash = summary?.account?.availableCash ?: 0
    val availableQuantity = summary?.holdings?.firstOrNull { it.symbol == listing.symbol }?.availableQuantity ?: 0
    val price = draft.price
    val quantity = draft.quantity
    val priceError = priceError(listing, draft.priceText, price)
    val quantityError = quantityError(draft, listing, price, quantity, availableCash, availableQuantity)
    val maxQuantity =
        when (draft.side) {
            Side.BUY -> if (price != null && price > 0) availableCash / price else 0
            Side.SELL -> availableQuantity
        }
    val canSubmit = !submitting && price != null && quantity != null && priceError == null && quantityError == null

    Form(attrs = {
        classes("order-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            if (!canSubmit || price == null || quantity == null) return@onSubmit
            submitting = true
            scope.launch {
                try {
                    val order = Backend.api.placeOrder(PlaceOrderRequest(listing.symbol, draft.side, price, quantity))
                    announce(order)
                    if (order.status != OrderStatus.REJECTED) {
                        draft.quantityText = ""
                        onPlaced()
                    }
                } catch (e: ApiException) {
                    toast(e.message, Tone.Danger)
                } finally {
                    submitting = false
                }
            }
        }
    }) {
        Segmented(
            label = "주문 구분",
            options = Side.entries.map { it to it.label },
            selected = draft.side,
            "order-side",
            if (draft.side == Side.BUY) "is-buy" else "is-sell",
        ) { draft.side = it }

        Div({ classes("ds-field") }) {
            Label(forId = PRICE_ID, attrs = { classes("ds-field-label") }) { Text("가격 (원)") }
            Div({ classes("order-stepper") }) {
                IconButton("minus", "한 호가 내리기") { step(draft, listing, -1) }
                Input(InputType.Text) {
                    id(PRICE_ID)
                    classes("ds-input", "is-numeric")
                    attr("inputmode", "numeric")
                    attr("autocomplete", "off")
                    attr("aria-describedby", PRICE_NOTE_ID)
                    if (priceError != null) attr("aria-invalid", "true")
                    value(draft.priceText)
                    onInput { draft.priceText = it.value.filter(Char::isDigit) }
                }
                IconButton("plus", "한 호가 올리기") { step(draft, listing, 1) }
            }
            Span({
                id(PRICE_NOTE_ID)
                classes(if (priceError != null) "ds-field-error" else "ds-field-hint")
                attr("aria-live", "polite")
            }) { Text(priceError ?: "호가 단위 ${Format.won(listing.tickSize)}") }
        }

        Div({ classes("ds-field") }) {
            Label(forId = QUANTITY_ID, attrs = { classes("ds-field-label") }) { Text("수량 (주)") }
            Input(InputType.Text) {
                id(QUANTITY_ID)
                classes("ds-input", "is-numeric")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("aria-describedby", QUANTITY_NOTE_ID)
                if (quantityError != null) attr("aria-invalid", "true")
                value(draft.quantityText)
                onInput { draft.quantityText = it.value.filter(Char::isDigit) }
            }
            Div({ classes("order-quick") }) {
                QUICK_RATIOS.forEach { (percent, label) ->
                    Button(label, ButtonVariant.Secondary, small = true, enabled = maxQuantity > 0) {
                        draft.quantityText = (maxQuantity * percent / 100).coerceAtLeast(1).toString()
                    }
                }
            }
            Span({
                id(QUANTITY_NOTE_ID)
                classes(if (quantityError != null) "ds-field-error" else "ds-field-hint")
            }) { Text(quantityError ?: "최대 ${Format.quantity(maxQuantity)}") }
        }

        Div({ classes("order-summary") }) {
            SummaryRow("주문 금액", if (price != null && quantity != null) Format.won(OrderRules.amount(price, quantity)) else "0원")
            when (draft.side) {
                Side.BUY -> SummaryRow("주문 가능 현금", Format.won(availableCash))
                Side.SELL -> SummaryRow("주문 가능 수량", Format.quantity(availableQuantity))
            }
        }

        Button(
            label = if (submitting) "주문 보내는 중" else "${draft.side.label} 주문",
            variant = ButtonVariant.Primary,
            large = true,
            block = true,
            enabled = canSubmit,
            submit = true,
            extraClass = if (draft.side == Side.BUY) "order-submit-buy" else "order-submit-sell",
        )
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
) {
    Div({ classes("order-summary-row") }) {
        Span({ classes("order-summary-label") }) { Text(label) }
        Span({ classes("order-summary-value") }) { Text(value) }
    }
}

private fun step(
    draft: OrderDraft,
    listing: Listing,
    direction: Int,
) {
    val base = OrderRules.snapToTick(listing, draft.price ?: listing.referencePrice)
    draft.priceText = (base + direction * listing.tickSize).coerceAtLeast(listing.tickSize).toString()
}

private fun priceError(
    listing: Listing,
    text: String,
    price: Long?,
): String? =
    when {
        text.isEmpty() -> "가격을 입력해 주세요"
        price == null -> "가격이 너무 큽니다"
        else -> OrderRules.violation(listing, price, 1)
    }

private fun quantityError(
    draft: OrderDraft,
    listing: Listing,
    price: Long?,
    quantity: Long?,
    availableCash: Long,
    availableQuantity: Long,
): String? {
    if (draft.quantityText.isEmpty()) return null
    if (quantity == null) return "수량이 너무 큽니다"
    if (quantity <= 0) return "수량은 1주 이상이어야 합니다"
    if (price == null || price <= 0) return null
    OrderRules.violation(listing, OrderRules.snapToTick(listing, price), quantity)?.let { return it }
    return when (draft.side) {
        Side.BUY -> if (OrderRules.amount(price, quantity) > availableCash) "주문 가능 현금이 부족합니다" else null
        Side.SELL -> if (quantity > availableQuantity) "주문 가능 수량이 부족합니다" else null
    }
}

private fun announce(order: Order) {
    val what = "${order.side.label} ${Format.quantity(order.quantity)}"
    when (order.status) {
        OrderStatus.FILLED -> toast("$what 주문이 전부 체결됐습니다", Tone.Success)
        OrderStatus.PARTIALLY_FILLED ->
            toast("$what 중 ${Format.quantity(order.filledQuantity)}가 체결되고 나머지는 호가창에 남았습니다", Tone.Info)
        OrderStatus.REJECTED -> toast(rejectMessage(order.rejectReason), Tone.Danger)
        else -> toast("$what 주문이 호가창에 올라갔습니다", Tone.Info)
    }
}

fun rejectMessage(reason: String?): String =
    when (reason) {
        DemoExchange.REJECT_INSUFFICIENT_CASH -> "주문 가능 현금이 부족해 주문이 거절됐습니다"
        DemoExchange.REJECT_INSUFFICIENT_QUANTITY -> "주문 가능 수량이 부족해 주문이 거절됐습니다"
        else -> "주문이 거절됐습니다"
    }
