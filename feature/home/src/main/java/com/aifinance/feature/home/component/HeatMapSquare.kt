package com.aifinance.feature.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

// 建议将此枚举定义在 core:model 或当前组件包下
enum class DayActivity { None, ExpenseOnly, WithIncome }

@Composable
fun HeatMapSquare(
    activity: DayActivity, // 修改：从 Boolean 改为枚举状态
    isToday: Boolean,
    onClick: () -> Unit
) {
    // 1. 定义颜色逻辑
    val backgroundColor = when (activity) {
        DayActivity.WithIncome -> Color(0xFFFF9800)   // 有收入：橙色
        DayActivity.ExpenseOnly -> Color(0xFFA1B9F8) // 仅支出：蓝色
        DayActivity.None -> Color(0xFFF0F1F4)        // 无记录：淡灰色
    }

    val contentColor = if (activity != DayActivity.None) Color.White else Color(0xFF8E8E93)
    val todayPrimaryColor = Color(0xFF2E5FE6) // 今天的品牌蓝色

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp)) // 稍微调小圆角，更符合热力图质感
            .background(backgroundColor)
            .then(
                // 2. 增强“今天”的视觉引导：增加一个细边框
                if (isToday) Modifier.border(1.5.dp, todayPrimaryColor, RoundedCornerShape(6.dp))
                else Modifier
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // 3. 内部文字逻辑
        if (isToday) {
            Text(
                text = "今",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (activity == DayActivity.None) todayPrimaryColor else Color.White
            )
        }
    }
}