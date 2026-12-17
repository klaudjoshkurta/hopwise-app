package com.klaudjoshkurta.hopwise.ui.stop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.AmenitySummary
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.domain.model.isOffline
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopCommunityInfoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopDeparturesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ReactToStopLiveReportUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshBackoff
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshStopCommunityInfoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SubmitStopLiveReportUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.VoteStopAmenityUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.errorOrNull
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A single stop's arrivals, favourite state, and community reports, used by the stop screen and
 * by the stop sheet on Home. The stop code comes in through assisted injection, so the ViewModel
 * takes it as a plain constructor argument (no SavedStateHandle needed).
 */
@HiltViewModel(assistedFactory = StopViewModel.Factory::class)
class StopViewModel @AssistedInject constructor(
    @Assisted private val stopCode: String,
    departures: ObserveStopDeparturesUseCase,
    observeStop: ObserveStopUseCase,
    observeIsFavorite: ObserveIsFavoriteUseCase,
    private val refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
    observeCommunity: ObserveStopCommunityInfoUseCase,
    private val refreshCommunity: RefreshStopCommunityInfoUseCase,
    private val voteAmenity: VoteStopAmenityUseCase,
    private val submitLiveReport: SubmitStopLiveReportUseCase,
    private val reactToLiveReport: ReactToStopLiveReportUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(stopCode: String): StopViewModel
    }

    private val retryRequests = Channel<Unit>(Channel.CONFLATED)
    private val communityRetryRequests = Channel<Unit>(Channel.CONFLATED)

    private data class CommunityLoadState(
        val isLoading: Boolean = false,
        val isOffline: Boolean = false,
        val loadFailed: Boolean = false,
    )

    private data class CommunityOverlay(
        val optimisticInfo: StopCommunityInfo? = null,
        val pendingWrites: Int = 0,
        val message: CommunityMessage? = null,
        val sheetOpen: Boolean = false,
        val scrollToAlerts: Boolean = false,
    )

    private val communityOverlay = MutableStateFlow(CommunityOverlay())

    /**
     * The refresh loop: refresh, wait (30 s, or longer with backoff after errors), repeat. It's a
     * cold flow inside the `stateIn` below, so it only runs while the UI is collecting, i.e. while
     * the screen is visible: `collectAsStateWithLifecycle` stops collecting in the background and
     * `WhileSubscribed` then cancels the loop. A lifecycle-aware poller without manual start/stop.
     */
    private val refreshStatus = channelFlow {
        send(RefreshStatus.Running)
        val backoff = RefreshBackoff()
        while (true) {
            val result = refreshArrivals(stopCode)
            send(result.toRefreshStatus())
            val retried = withTimeoutOrNull(backoff.nextDelay(result)) { retryRequests.receive() }
            if (retried != null) send(RefreshStatus.Running)
        }
    }

    private val communityLoad = channelFlow {
        while (true) {
            send(CommunityLoadState(isLoading = true))
            val result = refreshCommunity(stopCode)
            send(
                when (result) {
                    is DataResult.Success -> CommunityLoadState()
                    is DataResult.Failure -> CommunityLoadState(
                        isOffline = result.error.isOffline,
                        loadFailed = !result.error.isOffline,
                    )
                },
            )
            communityRetryRequests.receive()
        }
    }

    val uiState: StateFlow<StopUiState> = combine(
        departures(stopCode),
        observeStop(stopCode),
        observeIsFavorite(stopCode),
        refreshStatus,
    ) { input, stop, isFavorite, status ->
        val rows = input.merge(status is RefreshStatus.Failed)
        val cachedArrivals = input.live
        when {
            rows.isEmpty() && cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Running ->
                StopUiState.Loading(stopCode)
            rows.isEmpty() && cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Failed ->
                StopUiState.Error(stopCode, status.error)
            else -> StopUiState.Content(
                stopCode = stopCode,
                stop = stop,
                arrivals = rows,
                validFrom = input.timetable?.validFrom,
                isFavorite = isFavorite,
                lastUpdatedMillis = cachedArrivals.lastUpdatedMillis,
                isOffline = status.isOffline,
                refreshError = status.errorOrNull?.takeUnless { status.isOffline },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopUiState.Loading(stopCode))

    val communityState: StateFlow<StopCommunityUiState> = combine(
        observeCommunity(stopCode),
        communityLoad,
        communityOverlay,
    ) { observed, load, overlay ->
        StopCommunityUiState(
            info = overlay.optimisticInfo ?: observed,
            isLoading = load.isLoading,
            isSubmitting = overlay.pendingWrites > 0,
            isOffline = load.isOffline,
            loadFailed = load.loadFailed,
            message = overlay.message,
            sheetOpen = overlay.sheetOpen,
            scrollToAlerts = overlay.scrollToAlerts,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopCommunityUiState())

    fun onRetry() {
        retryRequests.trySend(Unit)
    }

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }

    fun onOpenReportSheet(scrollToAlerts: Boolean = false) {
        communityOverlay.update {
            it.copy(sheetOpen = true, scrollToAlerts = scrollToAlerts)
        }
    }

    fun onDismissReportSheet() {
        communityOverlay.update {
            it.copy(sheetOpen = false, scrollToAlerts = false, message = null)
        }
    }

    fun onCommunityMessageShown() {
        communityOverlay.update { it.copy(message = null) }
    }

    fun onRetryCommunity() {
        communityRetryRequests.trySend(Unit)
    }

    fun onVoteAmenity(amenity: StopAmenity, value: Boolean) {
        viewModelScope.launch {
            val base = communityOverlay.value.optimisticInfo ?: communityState.value.info
            val optimistic = base?.withOptimisticVote(amenity, value)
            communityOverlay.update {
                it.copy(
                    optimisticInfo = optimistic ?: it.optimisticInfo,
                    pendingWrites = it.pendingWrites + 1,
                    message = null,
                )
            }
            finishCommunityWrite(voteAmenity(stopCode, amenity, value))
        }
    }

    fun onSubmitIssue(issue: StopIssue) {
        viewModelScope.launch {
            val base = communityOverlay.value.optimisticInfo ?: communityState.value.info
            val optimistic = base?.withOptimisticIssue(issue)
            communityOverlay.update {
                it.copy(
                    optimisticInfo = optimistic ?: it.optimisticInfo,
                    pendingWrites = it.pendingWrites + 1,
                    message = null,
                )
            }
            finishCommunityWrite(submitLiveReport(stopCode, issue))
        }
    }

    fun onReactToAlert(reportId: String, action: AlertAction) {
        viewModelScope.launch {
            val base = communityOverlay.value.optimisticInfo ?: communityState.value.info
            val optimistic = base?.withOptimisticReaction(reportId, action)
            communityOverlay.update {
                it.copy(
                    optimisticInfo = optimistic ?: it.optimisticInfo,
                    pendingWrites = it.pendingWrites + 1,
                    message = null,
                )
            }
            finishCommunityWrite(reactToLiveReport(stopCode, reportId, action))
        }
    }

    private fun finishCommunityWrite(result: DataResult<StopCommunityInfo>) {
        val message = when (result) {
            is DataResult.Success -> CommunityMessage.THANKS
            is DataResult.Failure -> result.error.toCommunityMessage()
        }
        communityOverlay.update { current ->
            val remaining = (current.pendingWrites - 1).coerceAtLeast(0)
            current.copy(
                optimisticInfo = if (remaining == 0) null else current.optimisticInfo,
                pendingWrites = remaining,
                message = message,
            )
        }
        if (result is DataResult.Failure && result.error == DataError.ReportNotActive) {
            communityRetryRequests.trySend(Unit)
        }
    }
}

private fun DataError.toCommunityMessage(): CommunityMessage = when (this) {
    DataError.RateLimited -> CommunityMessage.RATE_LIMITED
    DataError.Network -> CommunityMessage.OFFLINE
    DataError.ReportNotActive -> CommunityMessage.ALERT_ENDED
    else -> CommunityMessage.FAILED
}

private fun StopCommunityInfo.withOptimisticVote(
    amenity: StopAmenity,
    value: Boolean,
): StopCommunityInfo {
    val updated = if (amenities.any { it.amenity == amenity }) {
        amenities.map { summary ->
            if (summary.amenity != amenity) summary else summary.withVote(value)
        }
    } else {
        amenities + AmenitySummary(
            amenity = amenity,
            yesCount = if (value) 1 else 0,
            noCount = if (value) 0 else 1,
            status = if (value) AmenityStatus.UNVERIFIED_YES else AmenityStatus.UNVERIFIED_NO,
            myVote = value,
        )
    }
    return copy(amenities = updated)
}

private fun AmenitySummary.withVote(value: Boolean): AmenitySummary {
    val newYes = (yesCount - (if (myVote == true) 1 else 0) + (if (value) 1 else 0)).coerceAtLeast(0)
    val newNo = (noCount - (if (myVote == false) 1 else 0) + (if (!value) 1 else 0)).coerceAtLeast(0)
    val newStatus = when {
        newYes == 0 && newNo == 0 -> AmenityStatus.UNKNOWN
        newYes == 1 && newNo == 0 -> AmenityStatus.UNVERIFIED_YES
        newNo == 1 && newYes == 0 -> AmenityStatus.UNVERIFIED_NO
        newYes >= 2 && newYes > newNo -> AmenityStatus.CONFIRMED_YES
        newNo >= 2 && newNo > newYes -> AmenityStatus.CONFIRMED_NO
        else -> AmenityStatus.CONTESTED
    }
    return copy(yesCount = newYes, noCount = newNo, status = newStatus, myVote = value)
}

private fun StopCommunityInfo.withOptimisticIssue(issue: StopIssue): StopCommunityInfo {
    val existing = activeAlerts.firstOrNull { it.issue == issue } ?: return this
    if (existing.myAction == AlertAction.CONFIRM) return this
    return copy(
        activeAlerts = activeAlerts.map { alert ->
            if (alert.id != existing.id) {
                alert
            } else {
                alert.copy(
                    confirmCount = alert.confirmCount + 1,
                    resolveCount = (alert.resolveCount - if (alert.myAction == AlertAction.RESOLVE) 1 else 0).coerceAtLeast(0),
                    myAction = AlertAction.CONFIRM,
                )
            }
        },
    )
}

private fun StopCommunityInfo.withOptimisticReaction(
    reportId: String,
    action: AlertAction,
): StopCommunityInfo = copy(
    activeAlerts = activeAlerts.mapNotNull { alert ->
        if (alert.id != reportId) {
            alert
        } else {
            when (action) {
                AlertAction.CONFIRM -> {
                    val delta = if (alert.myAction == AlertAction.CONFIRM) 0 else 1
                    val resolveDelta = if (alert.myAction == AlertAction.RESOLVE) -1 else 0
                    alert.copy(
                        confirmCount = alert.confirmCount + delta,
                        resolveCount = (alert.resolveCount + resolveDelta).coerceAtLeast(0),
                        myAction = AlertAction.CONFIRM,
                    )
                }
                AlertAction.RESOLVE -> {
                    val delta = if (alert.myAction == AlertAction.RESOLVE) 0 else 1
                    val newResolveCount = alert.resolveCount + delta
                    if (alert.isMine || newResolveCount >= 2) {
                        null
                    } else {
                        val confirmDelta = if (alert.myAction == AlertAction.CONFIRM) -1 else 0
                        alert.copy(
                            confirmCount = (alert.confirmCount + confirmDelta).coerceAtLeast(0),
                            resolveCount = newResolveCount,
                            myAction = AlertAction.RESOLVE,
                        )
                    }
                }
            }
        }
    },
)
