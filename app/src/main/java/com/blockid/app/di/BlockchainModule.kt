package com.blockid.app.di

import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BlockchainModule {

    @Binds
    @Singleton
    abstract fun bindBlockchainRepository(
        impl: BlockchainRepositoryImpl,
    ): BlockchainRepository
}
