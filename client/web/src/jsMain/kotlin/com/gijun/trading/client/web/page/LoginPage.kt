package com.gijun.trading.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.web.Router
import com.gijun.trading.client.web.Session
import com.gijun.trading.client.web.ui.Button
import com.gijun.trading.client.web.ui.ButtonVariant
import com.gijun.trading.client.web.ui.Card
import com.gijun.trading.client.web.ui.PageHeader
import com.gijun.trading.client.web.ui.Segmented
import com.gijun.trading.client.web.ui.Tone
import com.gijun.trading.client.web.ui.toast
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val EMAIL_ID = "login-email"
private const val PASSWORD_ID = "login-password"
private const val NAME_ID = "login-name"
private const val MIN_PASSWORD_LENGTH = 8
private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

private enum class LoginMode(
    val label: String,
    val submitLabel: String,
) {
    SIGN_IN("로그인", "로그인"),
    SIGN_UP("가입", "가입하고 시작"),
}

@Composable
fun LoginPage() {
    var mode by remember { mutableStateOf(LoginMode.SIGN_IN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    val emailError = if (EMAIL.matches(email.trim())) null else "이메일 형식으로 입력해 주세요"
    val passwordError = if (password.length >= MIN_PASSWORD_LENGTH) null else "비밀번호는 ${MIN_PASSWORD_LENGTH}자 이상이어야 합니다"
    val nameError = if (mode == LoginMode.SIGN_IN || displayName.isNotBlank()) null else "이름을 입력해 주세요"

    PageHeader(mode.label, "주문과 계좌는 로그인한 뒤에 볼 수 있습니다.")
    Card(null, "login-card") {
        Form(attrs = {
            classes("login-form")
            attr("novalidate", "")
            onSubmit { event ->
                event.preventDefault()
                submitted = true
                val invalid =
                    when {
                        emailError != null -> EMAIL_ID
                        nameError != null -> NAME_ID
                        passwordError != null -> PASSWORD_ID
                        else -> null
                    }
                if (invalid != null) {
                    document.getElementById(invalid).unsafeCast<HTMLElement?>()?.focus()
                    return@onSubmit
                }
                Session.signIn(email.trim().lowercase())
                toast(if (mode == LoginMode.SIGN_UP) "가입했습니다. 시드 현금과 주식이 들어 있습니다" else "로그인했습니다", Tone.Success)
                Router.go(Route.MARKET_URL)
            }
        }) {
            Segmented("로그인 또는 가입", LoginMode.entries.map { it to it.label }, mode) {
                mode = it
                submitted = false
            }
            Field(EMAIL_ID, "이메일", InputType.Email, email, emailError.takeIf { submitted }, "username") { email = it }
            if (mode == LoginMode.SIGN_UP) {
                Field(NAME_ID, "이름", InputType.Text, displayName, nameError.takeIf { submitted }, "nickname") { displayName = it }
            }
            Field(
                id = PASSWORD_ID,
                label = "비밀번호",
                type = InputType.Password,
                value = password,
                error = passwordError.takeIf { submitted },
                autocomplete = if (mode == LoginMode.SIGN_UP) "new-password" else "current-password",
            ) { password = it }
            Button(mode.submitLabel, ButtonVariant.Primary, block = true, submit = true)
            P({ classes("login-note") }) {
                Text("더미 로그인입니다. 형식만 맞으면 들어가고, 입력한 값은 이 브라우저 밖으로 나가지 않습니다.")
            }
        }
    }
}

@Composable
private fun Field(
    id: String,
    label: String,
    type: InputType<String>,
    value: String,
    error: String?,
    autocomplete: String,
    onChange: (String) -> Unit,
) {
    Div({ classes("ds-field") }) {
        Label(forId = id, attrs = { classes("ds-field-label") }) { Text(label) }
        Input(type) {
            id(id)
            classes("ds-input")
            attr("autocomplete", autocomplete)
            if (error != null) {
                attr("aria-invalid", "true")
                attr("aria-describedby", "$id-error")
            }
            value(value)
            onInput { onChange(it.value) }
        }
        if (error != null) {
            Span({
                id("$id-error")
                classes("ds-field-error")
            }) { Text(error) }
        }
    }
}
