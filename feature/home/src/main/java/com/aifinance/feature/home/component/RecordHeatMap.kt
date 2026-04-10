package com.aifinance.feature.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    // 关键修改：Map<日期(天), 活动状态>
    monthActivity: Map<Int, DayActivity>,
    onDateClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val daysInMonth = today.lengthOfMonth()

    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "${today.year}年${today.monthValue}月",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // 调整为 10 列以匹配你的设计稿
        LazyVerticalGrid(
            columns = GridCells.Fixed(10),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(max = 240.dp),
            userScrollEnabled = false // 侧边栏建议禁用滑动以提升交互感
        ) {
            items(daysInMonth) { index ->
                val day = index + 1
                val activity = monthActivity[day] ?: DayActivity.None
                val isToday = day == today.dayOfMonth

                HeatMapSquare(
                    activity = activity,
                    isToday = isToday,
                    onClick = { onDateClick(day) }
                )
            }
        }
    }
}

