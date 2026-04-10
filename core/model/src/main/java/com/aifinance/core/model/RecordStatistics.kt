package com.aifinance.core.model

import java.time.LocalDate

/**
 * 记账统计数据模型
 * 放置在 core:model 模块中，以便 domain 层计算后交给 UI 层展示
 */
data class RecordStatistics(
    val totalDaysRecorded: Int,       // 坚持记录(天)：去重后的有记录天数
    val totalTransactions: Int,       // 总记录(条)：数据库中交易记录总数
    val currentStreak: Int,           // 连续记录(天)：截至今日的最长连续天数
    val recordedDates: Set<LocalDate> // 用于日历打点：所有有记录的日期集合
)