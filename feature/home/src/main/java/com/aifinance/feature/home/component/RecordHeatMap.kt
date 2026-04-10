package com.aifinance.feature.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable

fun RecordHeatMap(
    recordedDates: Set<LocalDate>,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val firstDayOfMonth = today.withDayOfMonth(1)
    val daysInMonth = today.lengthOfMonth()

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "${today.year}年${today.monthValue}月",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 使用 9 列布局
        LazyVerticalGrid(
            columns = GridCells.Fixed(9),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.heightIn(max = 200.dp)
        ) {
            items(daysInMonth) { index ->
                val date = firstDayOfMonth.plusDays(index.toLong())
                val isRecorded = recordedDates.contains(date)
                val isToday = date == today

                HeatMapSquare(
                    isRecorded = isRecorded,
                    isToday = isToday,
                    onClick = { onDateClick(date) }
                )
            }
        }
    }
}