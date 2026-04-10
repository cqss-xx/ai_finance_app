package com.aifinance.feature.add_transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aifinance.core.data.repository.AccountRepository
import com.aifinance.core.data.repository.CategoryRepository
import com.aifinance.core.data.repository.TransactionRepository
import com.aifinance.core.model.Category
import com.aifinance.core.model.CategoryCatalog
import com.aifinance.core.model.Transaction
import com.aifinance.core.model.TransactionSourceType
import com.aifinance.core.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class AddTransactionUiState(
    val amount: String = "",
    val title: String = "",
    val categoryId: UUID? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val amountError: String? = null,
    val categoryError: String? = null
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {


    private val _uiState = MutableStateFlow(
        AddTransactionUiState(
            date = savedStateHandle.get<String>("date")?.let {
                try { LocalDate.parse(it) } catch (e: Exception) { LocalDate.now() }
            } ?: LocalDate.now(),
            categoryId = CategoryCatalog.fallback(TransactionType.EXPENSE).id
        )
    )
    val uiState: StateFlow<AddTransactionUiState> = _uiState.asStateFlow()

    val categories: StateFlow<List<Category>> = combine(
        _uiState,
        categoryRepository.getAllCategories()
    ) { state, customCategories ->
        mergeCategories(state.type, customCategories)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CategoryCatalog.categoriesForType(TransactionType.EXPENSE)
    )

    fun onAmountChanged(amount: String) {
        val filtered = amount.filter { it.isDigit() || it == '.' }
        val decimalCount = filtered.count { it == '.' }
        val finalAmount = if (decimalCount > 1) {
            val firstDecimal = filtered.indexOf('.')
            filtered.filterIndexed { index, c -> c != '.' || index == firstDecimal }
        } else filtered

        val parts = finalAmount.split(".")
        val limitedAmount = if (parts.size == 2 && parts[1].length > 2) {
            "${parts[0]}.${parts[1].take(2)}"
        } else finalAmount

        _uiState.update { it.copy(amount = limitedAmount, amountError = null) }
    }

    fun onTitleChanged(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onCategorySelected(categoryId: UUID) {
        _uiState.update { it.copy(categoryId = categoryId, categoryError = null) }
    }

    fun onTypeChanged(type: TransactionType) {
        _uiState.update { currentState ->
            val categoryIdForType = currentState.categoryId
                ?.takeIf { selectedId ->
                    CategoryCatalog.categoriesForType(type).any { it.id == selectedId }
                } ?: CategoryCatalog.fallback(type).id

            currentState.copy(type = type, categoryId = categoryIdForType, categoryError = null)
        }
    }

    fun onDateChanged(date: LocalDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun saveTransaction(onSuccess: () -> Unit) {
        val currentState = _uiState.value
        val amountValue = try { BigDecimal(currentState.amount.ifEmpty { "0" }) } catch (e: Exception) { BigDecimal.ZERO }

        if (amountValue <= BigDecimal.ZERO) {
            _uiState.update { it.copy(amountError = "金额必须大于0") }
            return
        }
        if (currentState.categoryId == null) {
            _uiState.update { it.copy(categoryError = "请选择分类") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val defaultAccountId = accountRepository.getDefaultIncomeExpenseAccount()?.id
                    ?: accountRepository.getFirstActiveAccount()?.id
                    ?: UUID.randomUUID()

                val transaction = Transaction(
                    accountId = defaultAccountId,
                    categoryId = currentState.categoryId!!,
                    type = currentState.type,
                    amount = amountValue,
                    currency = com.aifinance.core.model.CurrencyCode.CNY,
                    title = currentState.title.takeIf { it.isNotBlank() } ?: CategoryCatalog.findById(currentState.categoryId)?.name ?: "未分类",
                    description = currentState.note.takeIf { it.isNotBlank() },
                    date = currentState.date,
                    sourceType = TransactionSourceType.MANUAL,
                    userConfirmed = true
                )
                transactionRepository.insertTransaction(transaction)
                onSuccess()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, amountError = "保存失败") }
            }
        }
    }
}

private fun mergeCategories(type: TransactionType, customCategories: List<Category>): List<Category> {
    return CategoryCatalog.categoriesForType(type) + customCategories.filter { it.type == type && !it.isDefault }
}