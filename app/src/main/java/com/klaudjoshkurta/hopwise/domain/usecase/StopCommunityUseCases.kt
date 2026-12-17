package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.domain.repository.StopCommunityRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveStopCommunityInfoUseCase @Inject constructor(
    private val repository: StopCommunityRepository,
) {
    operator fun invoke(stopCode: String): Flow<StopCommunityInfo?> =
        repository.observeStopCommunityInfo(stopCode)
}

class RefreshStopCommunityInfoUseCase @Inject constructor(
    private val repository: StopCommunityRepository,
) {
    suspend operator fun invoke(stopCode: String): DataResult<Unit> =
        repository.refreshStopCommunityInfo(stopCode)
}

class VoteStopAmenityUseCase @Inject constructor(
    private val repository: StopCommunityRepository,
) {
    suspend operator fun invoke(
        stopCode: String,
        amenity: StopAmenity,
        value: Boolean,
    ): DataResult<StopCommunityInfo> = repository.voteAmenity(stopCode, amenity, value)
}

class SubmitStopLiveReportUseCase @Inject constructor(
    private val repository: StopCommunityRepository,
) {
    suspend operator fun invoke(
        stopCode: String,
        issue: StopIssue,
    ): DataResult<StopCommunityInfo> = repository.submitLiveReport(stopCode, issue)
}

class ReactToStopLiveReportUseCase @Inject constructor(
    private val repository: StopCommunityRepository,
) {
    suspend operator fun invoke(
        stopCode: String,
        reportId: String,
        action: AlertAction,
    ): DataResult<StopCommunityInfo> = repository.reactToLiveReport(stopCode, reportId, action)
}
