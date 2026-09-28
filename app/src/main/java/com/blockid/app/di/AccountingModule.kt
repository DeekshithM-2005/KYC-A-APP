package com.blockid.app.di

import com.blockid.app.feature.accounting.data.repository.AccountingRepositoryImpl
import com.blockid.app.feature.accounting.domain.repository.AccountingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AccountingModule {

    @Binds
    @Singleton
    abstract fun bindAccountingRepository(
        impl: AccountingRepositoryImpl,
    ): AccountingRepository
}
