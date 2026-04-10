package com.aifinance.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aifinance.core.model.CurrencyCode
import com.aifinance.core.model.Transaction
import com.aifinance.core.model.TransactionSourceType
import com.aifinance.core.model.TransactionType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey
    val id: UUID,
    val accountId: UUID,
    val categoryId: UUID?,
    val type: String,
    val amount: BigDecimal,
    val currency: String,
    val title: String,
    val description: String?,
    val date: LocalDate,
    val time: Instant,
    val isPending: Boolean,
    val receiptImagePath: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val sourceType: String,
    val importBatchId: UUID?,
    val rawText: String?,
    val aiCategory: UUID?,
    val aiConfidence: Float?,
    val userConfirmed: Boolean,
    val ocrSourceId: UUID?,
    val paymentMethod: String? = null,
    val paymentAccount: String? = null,
)
// 将数据库实体转换为业务模型 (External Model)
fun TransactionEntity.asExternalModel() = Transaction(
    id = id,
    accountId = accountId,
    categoryId = categoryId,
    type = TransactionType.valueOf(type), // 假设数据库存的是 String
    amount = amount,
    currency = CurrencyCode.valueOf(currency),
    title = title,
    description = description,
    date = date,
    time = time,
    isPending = isPending,
    receiptImagePath = receiptImagePath,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sourceType = TransactionSourceType.valueOf(sourceType),
    importBatchId = importBatchId,
    rawText = rawText,
    aiCategory = aiCategory,
    aiConfidence = aiConfidence,
    userConfirmed = userConfirmed,
    ocrSourceId = ocrSourceId,
    paymentMethod = paymentMethod,
    paymentAccount = paymentAccount
)

// 将业务模型转换为数据库实体 (用于写入)
fun com.aifinance.core.model.Transaction.asEntity() = TransactionEntity(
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
    receiptImagePath = receiptImagePath,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sourceType = sourceType.name,
    importBatchId = importBatchId,
    rawText = rawText,
    aiCategory = aiCategory,
    aiConfidence = aiConfidence,
    userConfirmed = userConfirmed,
    ocrSourceId = ocrSourceId,
    paymentMethod = paymentMethod,
    paymentAccount = paymentAccount
)