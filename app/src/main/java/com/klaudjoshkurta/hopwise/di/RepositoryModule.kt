package com.klaudjoshkurta.hopwise.di

import com.klaudjoshkurta.hopwise.data.repository.DefaultProfileRepository
import com.klaudjoshkurta.hopwise.data.repository.SupabaseAuthRepository
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: SupabaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: DefaultProfileRepository): ProfileRepository
}