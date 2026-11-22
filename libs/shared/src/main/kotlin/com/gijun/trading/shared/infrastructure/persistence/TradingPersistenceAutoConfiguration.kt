package com.gijun.trading.shared.infrastructure.persistence

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import io.r2dbc.pool.ConnectionPool
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean

@ConfigurationProperties("trading.db")
data class TradingDbProperties(
    val url: String,
    val username: String,
    val password: String,
    val poolSize: Int = 10,
) {
    init {
        require(url.startsWith("r2dbc:postgresql://")) { "trading.db.url 은 r2dbc:postgresql:// 로 시작해야 한다 (JDBC 금지, ADR-0006)" }
        require(poolSize > 0) { "trading.db.pool-size 는 1 이상이어야 한다: $poolSize" }
    }
}

@AutoConfiguration
@ConditionalOnProperty(prefix = "trading.db", name = ["url"])
@EnableConfigurationProperties(TradingDbProperties::class)
class TradingPersistenceAutoConfiguration {
    @Bean(destroyMethod = "dispose")
    fun tradingConnectionPool(properties: TradingDbProperties): ConnectionPool =
        ExposedDatabases.pool(properties.url, properties.username, properties.password, properties.poolSize)

    @Bean(destroyMethod = "")
    fun tradingR2dbcDatabase(pool: ConnectionPool): R2dbcDatabase = ExposedDatabases.connect(pool)

    @Bean
    fun transactionPort(database: R2dbcDatabase): TransactionPort = ExposedTransactionAdapter(database)

    @Bean
    fun outboxAppender(): OutboxAppender = OutboxAppender()

    @Bean
    fun tradingR2dbcDatabaseUnregister(database: R2dbcDatabase): AutoCloseable =
        AutoCloseable { TransactionManager.closeAndUnregister(database) }
}
