package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.repository.TransitSyncRepository
import javax.inject.Inject

class ObserveTransitSyncStateUseCase @Inject constructor(private val repo: TransitSyncRepository) {
    operator fun invoke() = repo.state
}

class SyncTransitNetworkUseCase @Inject constructor(private val repo: TransitSyncRepository) {
    suspend operator fun invoke() = repo.sync(force = true)
}
