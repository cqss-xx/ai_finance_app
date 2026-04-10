package com.aifinance.core.data.repository

import android.util.Log
import com.aifinance.core.database.dao.AccountDao
import com.aifinance.core.database.dao.TransactionDao
import com.aifinance.core.database.entity.TransactionEntity
import com.aifinance.core.model.CurrencyCode
import com.aifinance.core.model.Transaction
import com.aifinance.core.model.TransactionSourceType
import com.aifinance.core.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
) : TransactionRepository {

    override fun getAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getRecentTransactions(limit: Int): Flow<List<Transaction>> {
        return transactionDao.getRecentTransactions(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<Transaction>> =
        transactionDao.getTransactionsBetween(startDate, endDate).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun insertTransaction(transaction: Transaction) {
        transactionDao.insert(transaction.toEntity())
        applyBalanceImpact(transaction, direction = 1)
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        val oldTransaction = transactionDao.getTransactionById(transaction.id)?.toDomain()
        if (oldTransaction != null) {
            applyBalanceImpact(oldTransaction, direction = -1)
        }
        transactionDao.update(transaction.toEntity())
        applyBalanceImpact(transaction, direction = 1)
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        val existing = transactionDao.getTransactionById(transaction.id)?.toDomain() ?: transaction
        transactionDao.delete(existing.toEntity())
        applyBalanceImpact(existing, direction = -1)
    }

    override suspend fun getTransactionById(id: UUID): Transaction? {
        return transactionDao.getTransactionById(id)?.toDomain()
    }

    override fun getTransactionsByAccount(accountId: UUID): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByAccount(accountId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    /**
     * 计算交易对账户余额的影响
     */
    private suspend fun applyBalanceImpact(transaction: Transaction, direction: Int) {
        val baseDelta = when (transaction.type) {
            TransactionType.INCOME -> transaction.amount
            TransactionType.EXPENSE -> transaction.amount.negate()
            TransactionType.TRANSFER -> {
                // 如果标题包含“转入”，视为余额增加；否则视为余额扣减（转出）
                if (transaction.title.contains("转入")) transaction.amount
                else transaction.amount.negate()
            }
        }

        if (baseDelta.compareTo(BigDecimal.ZERO) != 0) {
            val signedDelta = baseDelta.multiply(BigDecimal.valueOf(direction.toLong()))
            Log.d("TransactionRepo", "Adjusting balance: $signedDelta for account: ${transaction.accountId}")
            accountDao.adjustCurrentBalance(transaction.accountId, signedDelta)
        }
    }
}

/**
 * 实体类转领域模型：增加严格的枚举保护
 */
private fun TransactionEntity.toDomain(): Transaction {
    return Transaction(
        id = id,
        accountId = accountId,
        categoryId = categoryId,

        // 核心修复：防止数据库字符串大小写不匹配或为空导致 Flow 崩溃
        type = runCatching { TransactionType.valueOf(type.uppercase()) }
            .getOrDefault(TransactionType.EXPENSE),
        amount = amount,
        currency = runCatching { CurrencyCode.valueOf(currency.uppercase()) }
            .getOrDefault(CurrencyCode.CNY),
        title = title,
        description = description,
        date = date,
        time = time,
        isPending = isPending,
        sourceType = runCatching { TransactionSourceType.valueOf(sourceType.uppercase()) }
            .getOrDefault(TransactionSourceType.MANUAL),
        createdAt = createdAt,
        updatedAt = updatedAt,
                receiptImagePath = receiptImagePath,
        importBatchId = importBatchId,
        rawText = rawText,
        aiCategory = aiCategory,
        aiConfidence = aiConfidence,
        userConfirmed = userConfirmed,
        ocrSourceId = ocrSourceId,
        paymentMethod = paymentMethod,
        paymentAccount = paymentAccount
    )
}

/**
 * 领域模型转实体类
 */
private fun Transaction.toEntity(): TransactionEntity {
    return TransactionEntity(
        id = id,
        accountId = accountId,
        categoryId = categoryId,
        type = type.name,
        amount = amount,
        currency = currency.name,
        title = title,
        description = description,
        date = date,
        time = time,
        isPending = isPending,
        sourceType = sourceType.name,
        createdAt = createdAt,
        updatedAt = updatedAt,
        // --- 以下是补充缺少的字段 ---
        receiptImagePath = receiptImagePath,
        importBatchId = importBatchId,
        rawText = rawText,
        aiCategory = aiCategory,
        aiConfidence = aiConfidence,
        userConfirmed = userConfirmed,
        ocrSourceId = ocrSourceId,
        paymentMethod = paymentMethod,
        paymentAccount = paymentAccount
    )
}