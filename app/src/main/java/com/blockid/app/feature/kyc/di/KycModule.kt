package com.blockid.app.feature.kyc.di

import com.blockid.app.feature.kyc.data.repository.DocumentRepositoryImpl
import com.blockid.app.feature.kyc.data.repository.KycRepositoryImpl
import com.blockid.app.feature.kyc.data.repository.SecureUploadRepositoryImpl
import com.blockid.app.feature.kyc.domain.repository.DocumentRepository
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import com.blockid.app.feature.kyc.domain.repository.SecureUploadRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class KycModule {

    @Binds
    @Singleton
    abstract fun bindKycRepository(
        impl: KycRepositoryImpl,
    ): KycRepository

    @Binds
    @Singleton
    abstract fun bindDocumentRepository(
        impl: DocumentRepositoryImpl,
    ): DocumentRepository

    @Binds
    @Singleton
    abstract fun bindSecureUploadRepository(
        impl: SecureUploadRepositoryImpl,
    ): SecureUploadRepository
}
