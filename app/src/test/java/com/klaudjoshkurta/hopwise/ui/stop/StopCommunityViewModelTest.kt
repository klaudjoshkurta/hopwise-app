package com.klaudjoshkurta.hopwise.ui.stop

import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.AmenitySummary
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopAlert
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopCommunityInfoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopDeparturesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ReactToStopLiveReportUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshStopCommunityInfoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SubmitStopLiveReportUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.VoteStopAmenityUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeScheduledDeparturesRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopCommunityRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.FakeTelemetry
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StopCommunityViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val stopCode = "999"
    private val stop = Stop(stopCode, "Σύνταγμα", "Syntagma", GeoPoint(37.9755, 23.7348))
    private val stops = FakeStopsRepository(listOf(stop))
    private val arrivals = FakeArrivalsRepository().apply {
        arrivalsByStop.value = mapOf(
            stopCode to Cached(
                data = listOf(Arrival("r1", "v1", 4, "l1", "040", "Πειραιάς")),
                lastUpdatedMillis = 1_000L,
            ),
        )
    }
    private val schedules = FakeScheduledDeparturesRepository()
    private val favorites = FakeFavoritesRepository()
    private val community = FakeStopCommunityRepository()

    private val initialInfo = StopCommunityInfo(
        stopCode = stopCode,
        amenities = listOf(
            AmenitySummary(StopAmenity.COVERED, yesCount = 1, noCount = 0, status = AmenityStatus.UNVERIFIED_YES, myVote = null),
            AmenitySummary(StopAmenity.SEATING, yesCount = 0, noCount = 0, status = AmenityStatus.UNKNOWN, myVote = null),
        ),
        activeAlerts = listOf(
            StopAlert(
                id = "alert-1",
                issue = StopIssue.STOP_CLOSED,
                createdAtMillis = 1_000L,
                expiresAtMillis = 15_000L,
                confirmCount = 1,
                resolveCount = 0,
                myAction = null,
                isMine = false,
            ),
        ),
    )

    private fun viewModel(): StopViewModel = StopViewModel(
        stopCode = stopCode,
        departures = ObserveStopDeparturesUseCase(GetStopArrivalsUseCase(arrivals), schedules, { 1_000L }),
        observeStop = ObserveStopUseCase(stops),
        observeIsFavorite = ObserveIsFavoriteUseCase(favorites),
        refreshArrivals = RefreshArrivalsUseCase(arrivals, stops),
        toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites, FakeTelemetry()),
        observeCommunity = ObserveStopCommunityInfoUseCase(community),
        refreshCommunity = RefreshStopCommunityInfoUseCase(community),
        voteAmenity = VoteStopAmenityUseCase(community),
        submitLiveReport = SubmitStopLiveReportUseCase(community),
        reactToLiveReport = ReactToStopLiveReportUseCase(community),
    )

    @Test
    fun `optimistic vote reconciles with server response on success`() = runTest(main.dispatcher) {
        community.setInfo(initialInfo)
        val serverInfo = initialInfo.copy(
            amenities = listOf(
                AmenitySummary(StopAmenity.COVERED, yesCount = 3, noCount = 0, status = AmenityStatus.CONFIRMED_YES, myVote = true),
                AmenitySummary(StopAmenity.SEATING, yesCount = 0, noCount = 0, status = AmenityStatus.UNKNOWN, myVote = null),
            ),
        )
        val pending = CompletableDeferred<DataResult<StopCommunityInfo>>()
        community.onVote = { _, _, _ -> pending.await() }

        val vm = viewModel()
        backgroundScope.launch { vm.communityState.collect {} }
        runCurrent()

        vm.onVoteAmenity(StopAmenity.COVERED, true)
        runCurrent()
        assertEquals(2, vm.communityState.value.info!!.amenities.first().yesCount)

        pending.complete(DataResult.Success(serverInfo))
        runCurrent()

        assertFalse(vm.communityState.value.isSubmitting)
        assertEquals(serverInfo, vm.communityState.value.info)
        assertEquals(CommunityMessage.THANKS, vm.communityState.value.message)
    }

    @Test
    fun `optimistic vote updates immediately then rolls back on failure`() = runTest(main.dispatcher) {
        community.setInfo(initialInfo)
        val pending = CompletableDeferred<DataResult<StopCommunityInfo>>()
        community.onVote = { _, _, _ -> pending.await() }

        val vm = viewModel()
        backgroundScope.launch { vm.communityState.collect {} }
        runCurrent()

        vm.onVoteAmenity(StopAmenity.COVERED, true)
        runCurrent()

        val optimisticCovered = vm.communityState.value.info!!.amenities.first { it.amenity == StopAmenity.COVERED }
        assertTrue(vm.communityState.value.isSubmitting)
        assertEquals(true, optimisticCovered.myVote)
        assertEquals(2, optimisticCovered.yesCount)
        assertEquals(AmenityStatus.CONFIRMED_YES, optimisticCovered.status)

        pending.complete(DataResult.Failure(DataError.Network))
        runCurrent()

        val rolledBackCovered = vm.communityState.value.info!!.amenities.first { it.amenity == StopAmenity.COVERED }
        assertFalse(vm.communityState.value.isSubmitting)
        assertNull(rolledBackCovered.myVote)
        assertEquals(1, rolledBackCovered.yesCount)
        assertEquals(AmenityStatus.UNVERIFIED_YES, rolledBackCovered.status)
        assertEquals(CommunityMessage.OFFLINE, vm.communityState.value.message)
    }

    @Test
    fun `rate limited issue report shows rate limited message`() = runTest(main.dispatcher) {
        community.setInfo(initialInfo)
        community.onSubmitIssue = { _, _ -> DataResult.Failure(DataError.RateLimited) }

        val vm = viewModel()
        backgroundScope.launch { vm.communityState.collect {} }
        runCurrent()

        vm.onSubmitIssue(StopIssue.STOP_CLOSED)
        runCurrent()

        assertEquals(CommunityMessage.RATE_LIMITED, vm.communityState.value.message)
        assertEquals(1, vm.communityState.value.info!!.activeAlerts.single().confirmCount)

        vm.onCommunityMessageShown()
        runCurrent()
        assertNull(vm.communityState.value.message)
    }

    @Test
    fun `report not active shows alert ended message and triggers refresh`() = runTest(main.dispatcher) {
        community.setInfo(initialInfo)
        community.onReact = { _, _, _ -> DataResult.Failure(DataError.ReportNotActive) }

        val vm = viewModel()
        backgroundScope.launch { vm.communityState.collect {} }
        runCurrent()
        assertEquals(1, community.refreshCalls)

        vm.onReactToAlert("alert-1", AlertAction.CONFIRM)
        runCurrent()

        assertEquals(CommunityMessage.ALERT_ENDED, vm.communityState.value.message)
        assertEquals(2, community.refreshCalls)
    }

    @Test
    fun `community failure never turns stop arrivals into error`() = runTest(main.dispatcher) {
        community.onRefresh = { DataResult.Failure(DataError.Http(500)) }

        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        backgroundScope.launch { vm.communityState.collect {} }
        runCurrent()

        val stopState = vm.uiState.value
        assertTrue(stopState is StopUiState.Content)
        assertEquals(1, (stopState as StopUiState.Content).arrivals.size)
        assertTrue(vm.communityState.value.loadFailed)
        assertFalse(vm.communityState.value.isOffline)
        assertNull(vm.communityState.value.info)

        community.onRefresh = {
            community.setInfo(initialInfo)
            DataResult.Success(Unit)
        }
        vm.onRetryCommunity()
        runCurrent()

        assertFalse(vm.communityState.value.loadFailed)
        assertEquals(initialInfo, vm.communityState.value.info)
    }
}
