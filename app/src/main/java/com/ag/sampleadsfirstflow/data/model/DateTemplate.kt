package com.ag.sampleadsfirstflow.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Các kiểu ngày hiện cạnh giờ; thứ tự = `dateTemplateIndex` đã lưu. */
enum class DateTemplate(private val pattern: String) {
    WEEKDAY_MONTH_DAY("EEE, MMM d"),
    MONTH_DAY("MMM d"),
    WEEKDAY_DAY("EEE d"),
    DAY_MONTH_NUMBER("dd/MM"),
    WEEKDAY("EEEE"),
    DAY_MONTH("d MMM"),
    ;

    fun format(date: Date, locale: Locale = Locale.getDefault()): String = SimpleDateFormat(pattern, locale).format(date)

    companion object {
        /** Index ngoài danh sách thì về kiểu đầu tiên. */
        fun of(index: Int): DateTemplate = entries.getOrElse(index) { entries.first() }
    }
}
