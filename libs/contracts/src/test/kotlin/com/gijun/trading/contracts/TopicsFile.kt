package com.gijun.trading.contracts

import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.writeText

object TopicsFile {
    const val REGENERATE = "./gradlew :libs:contracts:generateTopics"

    private val HEADER =
        listOf(
            "# libs/contracts 의 TradingTopics 에서 만든 파일이다. 손으로 고치지 않는다.",
            "# 다시 만들기: $REGENERATE",
            "# 형식: <토픽> <파티션 수>. 토픽마다 DLT 를 원본과 같은 파티션 수로 둔다. infra/kafka/create-topics.sh 가 읽는다.",
        )

    fun render(): String {
        val topics =
            TradingTopics.PARTITIONS.keys
                .flatMap { TradingTopics.withDlt(it).entries }
                .map { (topic, partitions) -> "$topic $partitions" }
        return (HEADER + topics).joinToString(separator = "\n", postfix = "\n")
    }

    fun path(): Path =
        generateSequence(Path.of("").toAbsolutePath()) { it.parent }
            .map { it.resolve("infra").resolve("kafka") }
            .firstOrNull { it.isDirectory() }
            ?.resolve("topics.txt")
            ?: error("infra/kafka 를 찾지 못했다")
}

fun main() {
    val path = TopicsFile.path()
    path.writeText(TopicsFile.render())
    println("wrote $path")
}
