package com.aifinance.feature.home

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aifinance.core.model.TransactionType
import java.time.LocalDate

// --- 颜色配置 (建议使用你截图中的柔和色调) ---
private val DrawerBackground = Color(0xFFF4F5F7)
private val DrawerCard = Color.White
private val TileEmpty = Color(0xFFF0F1F4)          // 无数据：灰色
private val TileExpenseOnly = Color(0xFFA1B9F8)    // 纯支出：蓝色
private val TileHasIncome = Color(0xFFFF9800)      // 有收入：橙色
private val TodayBlue = Color(0xFF2E5FE6)          // 今天边框：深蓝色

private enum class DayActivity { None, ExpenseOnly, WithIncome }

@Composable
fun HomeDrawerContent(
    onNavigateToStatistics: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToAssetManagement: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAllRecords: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    // 1. 获取数据
    val transactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val recordStats by viewModel.recordStats.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    // 2. 诊断日志：每当数据变化时，在 Logcat 打印状态
    LaunchedEffect(transactions) {
        val filtered = transactions.filter {
            it.date.year == today.year && it.date.monthValue == today.monthValue
        }
        Log.d("HEATMAP_DEBUG", "--- 数据刷新报告 ---")
        Log.d("HEATMAP_DEBUG", "ViewModel 传来的总记录数: ${transactions.size}")
        Log.d("HEATMAP_DEBUG", "本月 (月:${today.monthValue}) 过滤后的记录数: ${filtered.size}")
        if (filtered.isNotEmpty()) {
            Log.d("HEATMAP_DEBUG", "本月有数据的日期: ${filtered.map { it.date.dayOfMonth }.toSet()}")
        }
    }

    // 3. 计算热力图映射
    val monthMap = remember(transactions) {
        transactions
            .filter { it.date.year == today.year && it.date.monthValue == today.monthValue }
            .groupBy { it.date.dayOfMonth }
            .mapValues { (_, dayTransactions) ->
                if (dayTransactions.any { it.type == TransactionType.INCOME }) {
                    DayActivity.WithIncome
                } else {
                    DayActivity.ExpenseOnly
                }
            }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxHeight()
            .background(DrawerBackground)
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { UserInfoCard() }

        // --- 热力图卡片 ---
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DrawerCard),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToAllRecords() }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${today.year}年${today.monthValue}月",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // 绘制网格
                    CalendarGrid(monthMap, today)

                    Spacer(modifier = Modifier.height(20.dp))

                    // 统计行
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        DrawerMetricItem("${recordStats.totalDaysRecorded}天", "坚持记录")
                        DrawerMetricItem("${transactions.size}条", "总记录")
                        DrawerMetricItem("${recordStats.currentStreak}天", "连续记录")
                    }
                }
            }
        }

        // --- 功能菜单 ---
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DrawerCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("常用功能", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        DrawerFeature("图表统计", Icons.Default.BarChart, onNavigateToStatistics)
                        DrawerFeature("资产管理", Icons.Default.Wallet, onNavigateToAssetManagement)
                        DrawerFeature("设置", Icons.Default.Settings, onNavigateToSettings)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarGrid(monthMap: Map<Int, DayActivity>, today: LocalDate) {
    val daysInMonth = today.lengthOfMonth()

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val itemSize = (maxWidth - (9 * 4).dp) / 10

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 10
        ) {
            for (day in 1..daysInMonth) {
                val activity = monthMap[day] ?: DayActivity.None
                val isToday = day == today.dayOfMonth

                val color = when (activity) {
                    DayActivity.WithIncome -> TileHasIncome
                    DayActivity.ExpenseOnly -> TileExpenseOnly
                    DayActivity.None -> TileEmpty
                }

                Box(
                    modifier = Modifier
                        .size(itemSize)
                        .background(color, RoundedCornerShape(4.dp))
                        .then(
                            if (isToday) Modifier.border(1.5.dp, TodayBlue, RoundedCornerShape(4.dp))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isToday) {
                        Text("今", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TodayBlue)
                    }
                }
            }
        }
    }
}



@Composable
private fun UserInfoCard() {
    Row(
        modifier = Modifier
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(Color(0xFFFFCC80), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Face, null, modifier = Modifier.size(32.dp), tint = Color.White)
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text("我的账本", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("记账 AI 助理已就绪", fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun DrawerMetricItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF1C1C1E))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFF8E8E93))
    }
}

@Composable
private fun DrawerFeature(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = Color(0xFFF2F4F7)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color(0xFF3A3A3C), modifier = Modifier.size(24.dp))
            }
        }
        Text(label, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}