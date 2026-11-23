package com.gijun.trading.stock.domain.listing.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import java.time.Instant

data class ListingModel(
    val symbol: Symbol,
    val name: String,
    val referencePrice: Price,
    val status: ListingStatus,
    val listedAt: Instant?,
    val imagePath: String? = null,
) {
    init {
        require(name.isNotBlank()) { "name 은 비어 있을 수 없다" }
        require(referencePrice.isOnTick()) { "referencePrice 는 그 가격대 호가 단위의 배수여야 한다: $referencePrice / ${referencePrice.tickSize()}" }
        require((status == ListingStatus.REGISTERED) == (listedAt == null)) { "REGISTERED 종목만 상장 시각이 없다: $status" }
        require(imagePath == null || IMAGE_PATH.matches(imagePath)) { "imagePath 는 /listings/<SYMBOL>.webp 모양이어야 한다: $imagePath" }
    }

    fun list(now: Instant): ListingModel {
        check(status == ListingStatus.REGISTERED) { "REGISTERED 종목만 상장할 수 있다: $symbol $status" }
        return copy(status = ListingStatus.LISTED, listedAt = now)
    }

    fun isTradable(): Boolean = status == ListingStatus.LISTED

    private companion object {
        val IMAGE_PATH = Regex("^/listings/[A-Z0-9]{2,8}\\.webp$")
    }
}
