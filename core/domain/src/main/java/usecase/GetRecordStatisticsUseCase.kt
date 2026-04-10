package com.aifinance.core.domain

import com.aifinance.core.data.repository.TransactionRepository
import com.aifinance.core.model.RecordStatistics
import com.aifinance.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class GetRecordStatisticsUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(): Flow<RecordStatistics> = repository.getAllTransactions().map { transactions ->
        val dates: Set<LocalDate> = transactions.map { it.date }.toSet()

        RecordStatistics(
            totalDaysRecorded = dates.size,
            totalTransactions = transactions.size,

            currentStreak = calculateStreak(dates),
            recordedDates = dates
        )
    }

    private fun calculateStreak(recordedDates: Set<LocalDate>): Int {
        if (recordedDates.isEmpty()) return 0

        // 内部进行排序处理
        val sortedDates = recordedDates.toList().sortedDescending()
        var streak = 0
        var currentDate = LocalDate.now()

        if (!recordedDates.contains(currentDate)) {
            currentDate = currentDate.minusDays(1)
        }

        for (date in sortedDates) {
            if (date == currentDate) {
                streak++
                currentDate = currentDate.minusDays(1)
            } else if (date.isBefore(currentDate)) {
                break
            }
        }
        return streak
    }
}