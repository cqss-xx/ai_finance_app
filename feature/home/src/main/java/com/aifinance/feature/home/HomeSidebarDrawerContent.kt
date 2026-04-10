package com.aifinance.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aifinance.core.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

// --- 颜色配置 ---
private val IncomeTileColor = Color(0xFFFFA500) // 收入：橙色
private val ExpenseTileColor = Color(0xFF99B8FF) // 支出：浅蓝色
private val EmptyTileColor = Color(0xFFF1F2F6)  // 无记录：浅灰色

@Composable
fun HomeSidebarDrawerContent(
    onNavigateHome: () -> Unit,
    onNavigateStatistics: () -> Unit,
    onNavigateTransactions: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAssetManagement: () -> Unit,
    onNavigateCategoryManagement: () -> Unit,
    onNavigateToAllRecords: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val transactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val currentMonth = remember { YearMonth.now() }
    val monthRecords = remember(transactions, currentMonth) {
        transactions.filter {
            it.date.year == currentMonth.year && it.date.monthValue == currentMonth.monthValue && !it.isPending
        }
    }

    val dayMap = remember(monthRecords) {
        monthRecords.groupBy { it.date.dayOfMonth }
    }

    val recordedDays = remember(dayMap) { dayMap.keys.size }
    val totalRecords = remember(monthRecords) { monthRecords.size }
    val streakDays = remember(dayMap) { longestStreak(dayMap.keys) }

    Surface(
        modifier = modifier.width(328.dp),
        color = Color(0xFFF3F4F8),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LoginHeader(onNavigateHome = onNavigateHome)

            HeatmapCard(
                currentMonth = currentMonth,
                dayMap = dayMap,
                recordedDays = recordedDays,
                totalRecords = totalRecords,
                streakDays = streakDays,
                onCardClick = onNavigateToAllRecords
            )

            FunctionGridCard(
                onNavigateStatistics = onNavigateStatistics,
                onNavigateTransactions = onNavigateTransactions,
                onNavigateAssetManagement = onNavigateAssetManagement,
                onNavigateCategoryManagement = onNavigateCategoryManagement,
            )

            QuickAccountingCard()

            SettingEntryCard(onNavigateSettings = onNavigateSettings)
        }
    }
}

// --- 核心组件：热力图 ---
@Composable
private fun HeatmapCard(
    currentMonth: YearMonth,
    dayMap: Map<Int, List<com.aifinance.core.model.Transaction>>,
    recordedDays: Int,
    totalRecords: Int,
    streakDays: Int,
    onCardClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "${currentMonth.year}年${currentMonth.monthValue}月",
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFF1F2937),
                fontWeight = FontWeight.Bold,
            )

            val today = LocalDate.now()

            // 严格 3行 * 10列 布局
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIndex in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (colIndex in 0 until 10) {
                            val day = rowIndex * 10 + colIndex + 1
                            val isActualDay = day <= currentMonth.lengthOfMonth()
                            val transactionsOfDay = if (isActualDay) dayMap[day].orEmpty() else emptyList()

                            val tileColor = when {
                                !isActualDay -> EmptyTileColor
                                transactionsOfDay.isEmpty() -> EmptyTileColor
                                transactionsOfDay.any { it.type == TransactionType.INCOME } -> IncomeTileColor
                                transactionsOfDay.any { it.type == TransactionType.EXPENSE } -> ExpenseTileColor
                                else -> EmptyTileColor
                            }

                            val isToday = isActualDay && day == today.dayOfMonth &&
                                    currentMonth.monthValue == today.monthValue &&
                                    currentMonth.year == today.year

                            Box(
                                modifier = Modifier
                                    .weight(1f) // 均分宽度，保证 30 号能显示
                                    .size(24.dp)
                                    .background(tileColor, RoundedCornerShape(6.dp))
                                    .then(if (isToday) Modifier.border(1.2.dp, IncomeTileColor, RoundedCornerShape(6.dp)) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isToday) {
                                    Text(
                                        text = "今",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (tileColor == EmptyTileColor) IncomeTileColor else Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else if (isActualDay && (day == 1 || day == 15 || day == 30)) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (tileColor == EmptyTileColor) Color(0xFF9CA3AF) else Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeatmapStatItem("${recordedDays}天", "坚持记录")
                HeatmapStatItem("${totalRecords}条", "总记录")
                HeatmapStatItem("${streakDays}天", "连续记录")
            }
        }
    }
}

// --- 以下内容严格保留 ---

@Composable
private fun LoginHeader(onNavigateHome: () -> Unit) {
    var isLoggedIn by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { if (isLoggedIn) onNavigateHome() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PremiumAvatar(isLoggedIn = isLoggedIn)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isLoggedIn) "用户已登录" else "未登录", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (isLoggedIn) "账号已同步" else "点击登录同步数据", style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B7280))
                }
            }
            LoginChip(label = if (isLoggedIn) "用户中心" else "用户登录", selected = !isLoggedIn, onClick = { isLoggedIn = true })
        }
    }
}

@Composable
private fun PremiumAvatar(isLoggedIn: Boolean) {
    Box(modifier = Modifier.size(56.dp).background(if (isLoggedIn) Color(0xFF2E5FE6) else Color(0xFFBDC3C7), CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.AccountCircle, null, tint = Color.White, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun LoginChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(modifier = Modifier.border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(14.dp)).background(if (selected) Color(0xFFDDEBFF) else Color.White).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(label, color = if (selected) Color(0xFF2E5FE6) else Color(0xFF4B5563), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HeatmapStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
    }
}

@Composable
private fun FunctionGridCard(
    onNavigateStatistics: () -> Unit,
    onNavigateTransactions: () -> Unit,
    onNavigateAssetManagement: () -> Unit,
    onNavigateCategoryManagement: () -> Unit,
) {
    val items = listOf(
        DrawerFunctionItem("图表统计", Icons.Default.PieChart, onNavigateStatistics),
        DrawerFunctionItem("资产管理", Icons.Default.CreditCard, onNavigateAssetManagement),
        DrawerFunctionItem("预算管理", Icons.Default.AutoGraph, {}),
        DrawerFunctionItem("分类管理", Icons.Default.Category, onNavigateCategoryManagement),
    )

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(text = "常用功能", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            items.chunked(3).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    rowItems.forEach { item ->
                        Column(
                            modifier = Modifier.weight(1f).clickable(onClick = item.onClick),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(item.icon, null, tint = Color(0xFF6B7280), modifier = Modifier.size(24.dp))
                            Text(item.label, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun QuickAccountingCard() {
    val items = listOf(
        DrawerFunctionItem("快捷记账", Icons.Default.Sync, {}),
        DrawerFunctionItem("自动记账", Icons.Default.AutoGraph, {}),
        DrawerFunctionItem("定时记账", Icons.Default.CalendarMonth, {}),
    )
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(text = "快捷记账", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                items.forEach { item ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(item.icon, null, tint = Color(0xFF6B7280), modifier = Modifier.size(24.dp))
                        Text(item.label, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingEntryCard(onNavigateSettings: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateSettings),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Settings, null, tint = Color(0xFF6B7280))
                Text(text = "设置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(14.dp))
        }
    }
}

private data class DrawerFunctionItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit,
)

private fun longestStreak(days: Set<Int>): Int {
    if (days.isEmpty()) return 0
    val sortedDays = days.toList().sorted()
    var longest = 1
    var current = 1
    for (i in 1 until sortedDays.size) {
        if (sortedDays[i] == sortedDays[i - 1] + 1) {
            current += 1
            if (current > longest) longest = current
        } else {
            current = 1
        }
    }
    return longest
}