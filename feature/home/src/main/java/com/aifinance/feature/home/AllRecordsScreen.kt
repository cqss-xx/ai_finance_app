package com.aifinance.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aifinance.core.designsystem.theme.IcokieTextStyles
import com.aifinance.core.model.AppDateTime
import com.aifinance.core.model.CategoryCatalog
import com.aifinance.core.model.Transaction
import com.aifinance.core.model.TransactionType
import com.aifinance.feature.home.component.CategoryPickerBottomSheet
import com.aifinance.feature.home.component.toOption
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllRecordsScreen(
    onBackClick: () -> Unit,
    onNavigateToCreateRecord: (LocalDate) -> Unit,
    onNavigateToTransactionDetail: (UUID) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var categoryPickerTransaction by remember { mutableStateOf<Transaction?>(null) }

    val transactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val accountsById by viewModel.accountsById.collectAsStateWithLifecycle()
    val categoriesById by viewModel.categoriesById.collectAsStateWithLifecycle()

    val selectedDayTransactions = remember(selectedDate, transactions) {
        transactions.filter { it.date == selectedDate }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("全部记录", style = IcokieTextStyles.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF7F8FA))
            )
        },
        containerColor = Color(0xFFF7F8FA),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToCreateRecord(selectedDate) },
                containerColor = Color(0xFF2E5FE6),
                contentColor = Color.White,
                shape = CircleShape
            ) { Icon(Icons.Default.Add, "补账") }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                item {
                    MonthNavigator(
                        currentMonth = currentMonth,
                        onMonthChange = { currentMonth = it }
                    )
                }

                item {
                    CalendarCard(
                        currentMonth = currentMonth,
                        selectedDate = selectedDate,
                        transactions = transactions,
                        onDateSelected = { selectedDate = it }
                    )
                }

                item {
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 (E)")),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                    )
                }

                if (selectedDayTransactions.isEmpty()) {
                    item { EmptyStateView() }
                } else {
                    items(selectedDayTransactions) { transaction ->

                        val categoryName = categoriesById[transaction.categoryId]?.name ?: ""
                        val visual = transaction.resolveCategoryVisual(categoryName)

                        TransactionItemCard(
                            transaction = transaction,
                            visual = visual,
                            accountName = accountsById[transaction.accountId]?.name,
                            onClick = { onNavigateToTransactionDetail(transaction.id) },
                            onCategoryClick = { categoryPickerTransaction = transaction }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }

            categoryPickerTransaction?.let { transaction ->
                val categoriesForPicker = remember(categoriesById, transaction.type) {
                    val defaults = CategoryCatalog.forType(transaction.type).map { it.toOption() }
                    val customForType = categoriesById.values
                        .filter { it.type == transaction.type && !it.isDefault }
                        .sortedBy { it.order }
                        .map { it.toOption() }
                    defaults + customForType
                }

                CategoryPickerBottomSheet(
                    selectedCategoryId = transaction.categoryId,
                    categories = categoriesForPicker,
                    onDismiss = { categoryPickerTransaction = null },
                    onSelect = { categoryId ->
                        val selectedCategory = categoriesById[categoryId]
                        viewModel.updateTransactionCategory(
                            transaction = transaction,
                            categoryId = categoryId,
                            categoryName = selectedCategory?.name,
                        )
                        categoryPickerTransaction = null
                    },
                )
            }
        }
    }
}



@Composable
private fun MonthNavigator(
    currentMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onMonthChange(currentMonth.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBackIos, null, Modifier.size(16.dp))
        }
        Text(
            text = currentMonth.format(DateTimeFormatter.ofPattern("yyyy年MM月")),
            style = IcokieTextStyles.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        IconButton(onClick = { onMonthChange(currentMonth.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CalendarCard(
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    transactions: List<Transaction>,
    onDateSelected: (LocalDate) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = Color(0xFF9AA0B1))
                }
            }
            CalendarGrid(currentMonth, selectedDate, transactions, onDateSelected)
        }
    }
}

@Composable
private fun CalendarGrid(
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    transactions: List<Transaction>,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstDay = currentMonth.atDay(1)
    val firstDayOfWeek = firstDay.dayOfWeek.value
    val daysInMonth = currentMonth.lengthOfMonth()
    val totalGridCells = 42

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.height(280.dp),
        userScrollEnabled = false
    ) {
        items(totalGridCells) { index ->
            val dayNumber = index - (firstDayOfWeek - 1) + 1
            if (dayNumber in 1..daysInMonth) {
                val date = currentMonth.atDay(dayNumber)
                val isSelected = date == selectedDate
                val dailyAmount = transactions.filter { it.date == date }
                    .fold(BigDecimal.ZERO) { acc, t ->
                        if (t.type == TransactionType.EXPENSE) acc.subtract(t.amount) else acc.add(t.amount)
                    }
                CalendarDayCell(date, isSelected, dailyAmount) { onDateSelected(date) }
            } else {
                Box(Modifier.size(40.dp))
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    amount: BigDecimal,
    onClick: () -> Unit
) {
    val isToday = date == LocalDate.now()
    Column(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFFFFD147) else Color.Transparent)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isToday) "今" else date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color.Black else if (isToday) Color(0xFF2E5FE6) else Color.Unspecified
        )
        if (amount != BigDecimal.ZERO) {
            Text(
                text = amount.toInt().toString(),
                style = TextStyle(fontSize = 8.sp),
                color = if (amount < BigDecimal.ZERO) Color(0xFF2F67DE) else Color(0xFFB85B06)
            )
        }
    }
}

@Composable
fun TransactionItemCard(
    transaction: Transaction,
    visual: TimelineCategoryVisual,
    accountName: String?,
    onClick: () -> Unit,
    onCategoryClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                Text(
                    text = transaction.time.atZone(AppDateTime.zoneId).format(DateTimeFormatter.ofPattern("HH:mm")),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = visual.chipBackground,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp).clickable { onCategoryClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = visual.emoji, fontSize = 16.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = visual.chipBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable { onCategoryClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = visual.label, style = IcokieTextStyles.labelSmall, color = visual.chipText)
                        Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, Modifier.size(8.dp).padding(start = 2.dp), tint = visual.chipText)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = transaction.description?.takeIf { it.isNotBlank() } ?: transaction.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wallet, null, Modifier.size(12.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = accountName ?: "默认账户", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }

            Text(
                text = transaction.prettyAmount(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = visual.amountColor
            )
        }
    }
}

@Composable
private fun EmptyStateView() {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Text("当日暂无记录", color = Color.Gray)
    }
}



private val CategoryFoodId = UUID.fromString("11111111-1111-1111-1111-111111111111")
private val CategoryShoppingId = UUID.fromString("22222222-2222-2222-2222-222222222222")
private val CategoryTransportId = UUID.fromString("33333333-3333-3333-3333-333333333333")
private val CategoryHousingId = UUID.fromString("55555555-5555-5555-5555-555555555555")
private val CategoryCommunicationId = UUID.fromString("66666666-6666-6666-6666-666666666666")
private val CategoryMedicalId = UUID.fromString("77777777-7777-7777-7777-777777777777")
private val CategoryEducationId = UUID.fromString("88888888-8888-8888-8888-888888888888")
private val CategoryEntertainmentId = UUID.fromString("99999999-9999-9999-9999-999999999999")
private val CategoryIncomeId = UUID.fromString("44444444-4444-4444-4444-444444444444")

private fun Transaction.resolveCategoryVisual(categoryName: String): TimelineCategoryVisual {
    val expenseVisual = TimelineCategoryVisual(
        label = "支出", emoji = "🧾",
        chipBackground = Color(0xFFE5EEFF), chipText = Color(0xFF2F67DE), amountColor = Color(0xFF2F67DE)
    )

    return when {

        categoryId == CategoryFoodId || categoryName == "餐饮" -> expenseVisual.copy(label = "餐饮", emoji = "🍜")


        categoryId == CategoryShoppingId || categoryName == "购物" -> expenseVisual.copy(label = "购物", emoji = "🛍️")


        categoryId == CategoryTransportId || categoryName == "交通" -> expenseVisual.copy(label = "交通", emoji = "🚗")


        categoryId == CategoryHousingId || categoryName == "住房" -> expenseVisual.copy(label = "住房", emoji = "🏠")


        categoryId == CategoryCommunicationId || categoryName == "通讯" -> expenseVisual.copy(label = "通讯", emoji = "📱")


        categoryId == CategoryMedicalId || categoryName == "医疗" -> expenseVisual.copy(label = "医疗", emoji = "💊")


        categoryId == CategoryEducationId || categoryName == "教育" -> expenseVisual.copy(label = "教育", emoji = "📚")


        categoryId == CategoryEntertainmentId || categoryName == "娱乐" -> expenseVisual.copy(label = "娱乐", emoji = "🎮")


        categoryId == CategoryIncomeId || type == TransactionType.INCOME || categoryName == "收入" -> TimelineCategoryVisual(
            label = "收入", emoji = "📦",
            chipBackground = Color(0xFFFCE8D4), chipText = Color(0xFFB85B06), amountColor = Color(0xFFB85B06)
        )


        type == TransactionType.TRANSFER || categoryName == "转账" -> TimelineCategoryVisual(
            label = "转账", emoji = "💸",
            chipBackground = Color(0xFFE9EEF8), chipText = Color(0xFF54627A), amountColor = Color(0xFF2B3345)
        )

        else -> expenseVisual
    }
}

private fun Transaction.prettyAmount(): String {
    val value = amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
    return when (type) {
        TransactionType.INCOME -> "+¥$value"
        TransactionType.EXPENSE -> "-¥$value"
        TransactionType.TRANSFER -> "¥$value"
    }
}