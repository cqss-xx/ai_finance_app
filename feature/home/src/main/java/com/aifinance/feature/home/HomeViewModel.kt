package com.aifinance.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aifinance.core.data.repository.AccountRepository
import com.aifinance.core.data.repository.CategoryRepository
import com.aifinance.core.data.repository.TransactionRepository
import com.aifinance.core.model.Account
import com.aifinance.core.model.AccountType
import com.aifinance.core.model.Category
import com.aifinance.core.model.CategoryCatalog
import com.aifinance.core.model.Transaction
import com.aifinance.core.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository, // 确保此处为私有构造注入
) : ViewModel() {

    // 1. 类别映射表
    val categoriesById: StateFlow<Map<UUID, Category>> =
        categoryRepository.getAllCategories()
            .map { customCategories ->
                buildMap {
                    CategoryCatalog.all.forEach { put(it.id, it.asCategory()) }
                    customCategories.forEach { put(it.id, it) }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap(),
            )

    // 2. 本月交易记录 (用于热力图和列表)
    val recentTransactions: StateFlow<List<Transaction>> =
        transactionRepository.getAllTransactions()
            .map { list ->
                val now = LocalDate.now()
                list.filter { it.date.year == now.year && it.date.monthValue == now.monthValue }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    // 3. 账户映射表 (修复 UI 中 accountsById 的引用报错)
    val accountsById: StateFlow<Map<UUID, Account>> =
        accountRepository.getActiveAccounts()
            .map { accounts -> accounts.associateBy { it.id } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap(),
            )

    // 4. 记账统计
    val recordStats: StateFlow<HomeRecordStats> =
        transactionRepository.getAllTransactions()
            .map { transactions ->
                val dates = transactions.map { it.date }.toSet()
                HomeRecordStats(
                    totalDaysRecorded = dates.size,
                    currentStreak = calculateStreak(dates),
                    recordedDates = dates
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = HomeRecordStats()
            )

    // 5. 资产总额
    val totalBalance: StateFlow<TotalBalance> =
        accountRepository.getActiveAccounts()
            .map { accounts ->
                val totalAssets = accounts
                    .filter { it.includeInTotalAssets && it.type != AccountType.CREDIT_CARD }
                    .fold(BigDecimal.ZERO) { acc, account -> acc + account.currentBalance }

                val totalLiabilities = accounts
                    .filter { it.includeInTotalAssets && it.type == AccountType.CREDIT_CARD }
                    .fold(BigDecimal.ZERO) { acc, account -> acc + account.currentBalance.abs() }

                TotalBalance(
                    balance = totalAssets - totalLiabilities,
                    currency = "CNY",
                    assets = totalAssets,
                    liabilities = totalLiabilities,
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = TotalBalance(BigDecimal.ZERO, "CNY", BigDecimal.ZERO, BigDecimal.ZERO)
            )

    // 6. AI 每周洞察 (修复 UI 中 weeklyInsight 的引用报错)
    val weeklyInsight: StateFlow<WeeklyInsight?> =
        transactionRepository.getAllTransactions()
            .map { transactions ->
                // 这里暂时调用一个简单的本地逻辑，防止 UI 逻辑空跑
                if (transactions.isEmpty()) null
                else WeeklyInsight("支出分析", "本周消费较上周持平", AlertLevel.NORMAL)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    // --- 数据操作方法 ---

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { transactionRepository.deleteTransaction(transaction) }
    }

    // 修复 UI 中修改分类的引用报错
    fun updateTransactionCategory(
        transaction: Transaction,
        categoryId: UUID,
        categoryName: String? = null,
    ) {
        viewModelScope.launch {
            transactionRepository.updateTransaction(
                transaction.copy(
                    categoryId = categoryId,
                    title = categoryName?.takeIf { it.isNotBlank() } ?: transaction.title,
                )
            )
        }
    }

    fun updateTransactionDetails(transaction: Transaction, fields: HomeTransactionEditedFields) {
        viewModelScope.launch {
            transactionRepository.updateTransaction(
                transaction.copy(
                    amount = fields.amount,
                    accountId = fields.accountId,
                    date = fields.date,
                    type = fields.type,
                    title = fields.title?.takeIf { it.isNotBlank() } ?: transaction.title,
                    description = fields.description ?: transaction.description,
                    isPending = !fields.includeInExpense
                )
            )
        }
    }

    private fun calculateStreak(recordedDates: Set<LocalDate>): Int {
        if (recordedDates.isEmpty()) return 0
        var streak = 0
        var checkDate = LocalDate.now()
        if (!recordedDates.contains(checkDate)) {
            checkDate = checkDate.minusDays(1)
        }
        while (recordedDates.contains(checkDate)) {
            streak++
            checkDate = checkDate.minusDays(1)
        }
        return streak
    }
}

// --- 数据模型定义 (放在文件末尾或对应 Model 文件中) ---

data class HomeRecordStats(
    val totalDaysRecorded: Int = 0,
    val currentStreak: Int = 0,
    val recordedDates: Set<LocalDate> = emptySet()
)

data class TotalBalance(
    val balance: BigDecimal,
    val currency: String,
    val assets: BigDecimal,
    val liabilities: BigDecimal
)

data class HomeTransactionEditedFields(
    val amount: BigDecimal,
    val accountId: UUID,
    val date: LocalDate,
    val type: TransactionType,
    val includeInExpense: Boolean,
    val title: String? = null,
    val description: String? = null
)

// 修复 UI 报错的核心枚举和数据类
enum class AlertLevel {
    NORMAL, WARNING, CRITICAL
}

data class WeeklyInsight(
    val title: String,
    val subtitle: String,
    val alertLevel: AlertLevel
)