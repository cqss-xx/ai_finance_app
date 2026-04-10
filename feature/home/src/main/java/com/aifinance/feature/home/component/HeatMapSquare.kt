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

fun HeatMapSquare(
    isRecorded: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f) // 保持正方形
            .clip(RoundedCornerShape(8.dp)) // 圆角设计
            .background(
                when {
                    isRecorded -> MaterialTheme.colorScheme.primary // 已记账：深色
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) // 今天：浅色提醒
                    else -> Color(0xFFF3F4F8) // 未记录：淡灰色
                }
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isToday) {
            Text(
                text = "今",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isRecorded) Color.White else MaterialTheme.colorScheme.primary
            )
        }
    }
}