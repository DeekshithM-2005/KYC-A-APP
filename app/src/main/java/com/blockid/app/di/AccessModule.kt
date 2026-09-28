package com.blockid.app.di

import com.blockid.app.feature.access.data.repository.AccessRepositoryImpl
import com.blockid.app.feature.access.domain.repository.AccessRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AccessModule {

    @Binds
    @Singleton
    abstract fun bindAccessRepository(
        impl: AccessRepositoryImpl,
    ): AccessRepository
}
