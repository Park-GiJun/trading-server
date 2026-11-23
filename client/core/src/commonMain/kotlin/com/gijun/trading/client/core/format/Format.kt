package com.gijun.trading.client.core.format

object Format {
    private const val KST_OFFSET_MILLIS = 9 * 60 * 60 * 1000L
    private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

    fun number(value: Long): String {
        val digits = if (value < 0) (-value).toString() else value.toString()
        val grouped =
            buildString {
                digits.forEachIndexed { index, char ->
                    if (index > 0 && (digits.length - index) % 3 == 0) append(',')
                    append(char)
                }
            }
        return if (value < 0) "-$grouped" else grouped
    }

    fun won(value: Long): String = number(value) + "원"

    fun signed(value: Long): String = if (value > 0) "+" + number(value) else number(value)

    fun signedWon(value: Long): String = signed(value) + "원"

    fun quantity(value: Long): String = number(value) + "주"

    fun rate(basisPoints: Long): String {
        val sign =
            when {
                basisPoints > 0 -> "+"
                basisPoints < 0 -> "-"
                else -> ""
            }
        val absolute = if (basisPoints < 0) -basisPoints else basisPoints
        return sign + number(absolute / 100) + "." + (absolute % 100).toString().padStart(2, '0') + "%"
    }

    fun time(epochMillis: Long): String {
        val seconds = floorMod(epochMillis + KST_OFFSET_MILLIS, DAY_MILLIS) / 1000
        return two(seconds / 3600) + ":" + two(seconds / 60 % 60) + ":" + two(seconds % 60)
    }

    fun minute(epochMillis: Long): String = time(epochMillis).substring(0, 5)

    fun dateTime(epochMillis: Long): String {
        val days = floorDiv(epochMillis + KST_OFFSET_MILLIS, DAY_MILLIS)
        val (_, month, day) = civilFromDays(days)
        return two(month.toLong()) + "-" + two(day.toLong()) + " " + time(epochMillis)
    }

    private fun civilFromDays(days: Long): Triple<Int, Int, Int> {
        val shifted = days + 719_468
        val era = floorDiv(shifted, 146_097)
        val dayOfEra = shifted - era * 146_097
        val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val monthIndex = (5 * dayOfYear + 2) / 153
        val day = (dayOfYear - (153 * monthIndex + 2) / 5 + 1).toInt()
        val month = (if (monthIndex < 10) monthIndex + 3 else monthIndex - 9).toInt()
        val year = (yearOfEra + era * 400 + if (month <= 2) 1 else 0).toInt()
        return Triple(year, month, day)
    }

    private fun two(value: Long): String = value.toString().padStart(2, '0')

    private fun floorDiv(
        value: Long,
        divisor: Long,
    ): Long {
        val quotient = value / divisor
        return if (value % divisor != 0L && (value < 0) != (divisor < 0)) quotient - 1 else quotient
    }

    private fun floorMod(
        value: Long,
        divisor: Long,
    ): Long = value - floorDiv(value, divisor) * divisor
}
