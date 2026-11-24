package com.gijun.trading.account.domain.account.service

import com.gijun.trading.account.domain.account.model.AccountEventModel
import com.gijun.trading.account.domain.account.model.AccountModel
import com.gijun.trading.account.domain.account.vo.AccountEventSeq
import com.gijun.trading.account.domain.holding.model.HoldingModel
import com.gijun.trading.account.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class SeedGrantResult(
    val account: AccountModel,
    val holdings: List<HoldingModel>,
    val events: List<AccountEventModel>,
)

object SeedGrant {
    fun grant(
        userId: UserId,
        cash: Amount,
        quantityPerListing: Quantity,
        listings: List<ListingCopyModel>,
        now: Instant,
    ): SeedGrantResult {
        require(listings.map { it.symbol }.distinct().size == listings.size) { "종목 사본이 겹친다: ${listings.map { it.symbol }}" }
        val granted = if (quantityPerListing.isPositive()) listings.sortedBy { it.symbol.value } else emptyList()
        val holdings = granted.map { HoldingModel.granted(userId, it.symbol, quantityPerListing, it.referencePrice) }

        val events = mutableListOf<AccountEventModel>()
        var seq = AccountEventSeq.FIRST
        if (!cash.isZero()) {
            events += AccountEventModel.grantCash(userId, seq, cash, now)
            seq = seq.next()
        }
        granted.forEach { listing ->
            events += AccountEventModel.grantHolding(userId, seq, listing.symbol, quantityPerListing, now)
            seq = seq.next()
        }

        return SeedGrantResult(account = AccountModel.open(userId, cash, now), holdings = holdings, events = events)
    }
}
