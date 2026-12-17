package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import kotlinx.coroutines.flow.Flow

/**
 * Anonymous community-reported stop amenities and short-lived live alerts.
 * Follows the `observe…`/`refresh…` convention: [observeStopCommunityInfo] is cache-backed and
 * never fails, while writes and refreshes update the cache on success and return a [DataResult].
 */
interface StopCommunityRepository {
    fun observeStopCommunityInfo(stopCode: String): Flow<StopCommunityInfo?>

    suspend fun refreshStopCommunityInfo(stopCode: String): DataResult<Unit>

    suspend fun voteAmenity(stopCode: String, amenity: StopAmenity, value: Boolean): DataResult<StopCommunityInfo>

    suspend fun submitLiveReport(stopCode: String, issue: StopIssue): DataResult<StopCommunityInfo>

    suspend fun reactToLiveReport(stopCode: String, reportId: String, action: AlertAction): DataResult<StopCommunityInfo>
}
