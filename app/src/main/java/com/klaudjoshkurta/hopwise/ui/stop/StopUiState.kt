package com.klaudjoshkurta.hopwise.ui.stop

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Departure
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo

/** What the stop screen (and the stop sheet on Home) shows for one stop's arrivals. */
sealed interface StopUiState {
    val stopCode: String

    /** First load, nothing cached yet. */
    data class Loading(override val stopCode: String) : StopUiState

    /** The first refresh failed and there is nothing cached to show. */
    data class Error(override val stopCode: String, val error: DataError) : StopUiState

    /**
     * Cached arrivals (possibly empty → "no upcoming arrivals").
     * [isOffline] shows the offline banner; [refreshError] is a non-offline failure of the latest refresh.
     */
    data class Content(
        override val stopCode: String,
        val stop: Stop?,
        val arrivals: List<Departure>,
        val validFrom: String?,
        val isFavorite: Boolean,
        val lastUpdatedMillis: Long?,
        val isOffline: Boolean = false,
        val refreshError: DataError? = null,
    ) : StopUiState {
        val isEmpty: Boolean get() = arrivals.isEmpty()
    }
}

enum class CommunityMessage { RATE_LIMITED, OFFLINE, FAILED, ALERT_ENDED, THANKS }

/** Independent UI state for anonymous community-reported amenities and live alerts on a stop. */
data class StopCommunityUiState(
    val info: StopCommunityInfo? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isOffline: Boolean = false,
    val loadFailed: Boolean = false,
    val message: CommunityMessage? = null,
    val sheetOpen: Boolean = false,
    val scrollToAlerts: Boolean = false,
)
