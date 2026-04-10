package com.aifinance.core.data.di

import com.aifinance.core.data.repository.TransactionRepositoryImpl
import com.aifinance.core.data.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface DataModule {


}