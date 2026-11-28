package com.gijun.trading.shared.infrastructure.config

import com.gijun.trading.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.shared.infrastructure.metrics.ConnectionPoolMeterBinder
import com.gijun.trading.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.trading.shared.infrastructure.persistence.ExposedTransactionAdapter
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.trading.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import io.micrometer.core.instrument.binder.MeterBinder
import io.r2dbc.pool.ConnectionPool
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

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
    fun processedEventPersistencePort(): ProcessedEventPersistencePort = ProcessedEventPersistenceAdapter()

    @Bean
    fun tradingR2dbcDatabaseUnregister(database: R2dbcDatabase): AutoCloseable =
        AutoCloseable { TransactionManager.closeAndUnregister(database) }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MeterBinder::class)
    class PoolMetrics {
        @Bean
        fun tradingConnectionPoolMetrics(pool: ConnectionPool): ConnectionPoolMeterBinder = ConnectionPoolMeterBinder(pool, POOL_NAME)
    }

    private companion object {
        const val POOL_NAME = "trading"
    }
}
