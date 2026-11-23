package com.gijun.trading.client.core.state

import com.gijun.trading.client.core.text.ErrorText
import kotlin.coroutines.cancellation.CancellationException

sealed interface Load<out T> {
    data object Loading : Load<Nothing>

    data class Ready<T>(
        val value: T,
    ) : Load<T>

    data class Failed(
        val message: String,
        val cause: Throwable,
    ) : Load<Nothing>

    companion object {
        suspend fun <T> of(block: suspend () -> T): Load<T> =
            try {
                Ready(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Failed(ErrorText.of(e), e)
            }
    }
}
