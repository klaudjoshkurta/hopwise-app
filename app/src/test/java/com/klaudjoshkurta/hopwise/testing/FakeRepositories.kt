package com.klaudjoshkurta.hopwise.testing

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import com.klaudjoshkurta.hopwise.domain.repository.PlaceSearchRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

class FakeLocationRepository : LocationRepository {
    var locationResult: DataResult<GeoPoint> = DataResult.Failure(DataError.LocationUnavailable)
    var updates: Flow<GeoPoint> = emptyFlow()

    override suspend fun currentLocation(): DataResult<GeoPoint> = locationResult
    override fun locationUpdates(): Flow<GeoPoint> = updates
}

class FakeProfileRepository(initial: UserProfile? = null) : ProfileRepository {
    override val profile = MutableStateFlow(initial)
    override suspend fun saveProfile(profile: UserProfile) {
        this.profile.value = profile
    }
}

class FakeConsentRepository(initial: PrivacyConsent? = null) : ConsentRepository {
    override val consent = MutableStateFlow(initial)
    override suspend fun saveConsent(consent: PrivacyConsent) {
        this.consent.value = consent
    }
}

class FakeMarkerRepository : MarkerRepository {
    override val markers = MutableStateFlow<List<SavedMarker>>(emptyList())
    override val generalTodos = MutableStateFlow<List<MarkerTodo>>(emptyList())
    override suspend fun add(marker: SavedMarker) {
        markers.value += marker
    }
    override suspend fun update(markerId: String, name: String, icon: String, color: Int, point: GeoPoint?) {
        markers.value = markers.value.map {
            if (it.id == markerId) {
                it.copy(
                    name = name,
                    icon = icon,
                    color = color,
                    latitude = point?.latitude ?: it.latitude,
                    longitude = point?.longitude ?: it.longitude,
                )
            } else {
                it
            }
        }
    }
    override suspend fun setRemindOnArrival(markerId: String, enabled: Boolean) {
        markers.value = markers.value.map { if (it.id == markerId) it.copy(remindOnArrival = enabled) else it }
    }
    override suspend fun delete(markerId: String) {
        markers.value = markers.value.filterNot { it.id == markerId }
    }
    override suspend fun addTodo(markerId: String, todo: MarkerTodo) = Unit
    override suspend fun toggleTodo(markerId: String, todoId: String) = Unit
    override suspend fun deleteTodo(markerId: String, todoId: String) = Unit
    override suspend fun addGeneralTodo(todo: MarkerTodo) = Unit
    override suspend fun toggleGeneralTodo(todoId: String) = Unit
    override suspend fun deleteGeneralTodo(todoId: String) = Unit
    override suspend fun assignGeneralTodoToMarker(todoId: String, markerId: String) = Unit
    override suspend fun addWithGeneralTodo(marker: SavedMarker, generalTodoId: String) = Unit
}

class FakePlaceSearchRepository : PlaceSearchRepository {
    var searchResult: DataResult<List<PlaceSearchResult>> = DataResult.Success(emptyList())
    override suspend fun search(query: String, bias: GeoPoint?): DataResult<List<PlaceSearchResult>> =
        searchResult
}

class FakeTelemetry : Telemetry {
    var consent: PrivacyConsent? = null
        private set
    val events = mutableListOf<TelemetryEvent>()
    val screens = mutableListOf<TelemetryScreen>()

    override fun applyConsent(consent: PrivacyConsent?) {
        this.consent = consent
    }

    override fun logEvent(event: TelemetryEvent) {
        if (consent?.isCurrent == true && consent?.usageStatistics == true) events += event
    }

    override fun logScreenView(screen: TelemetryScreen) {
        if (consent?.isCurrent == true && consent?.usageStatistics == true) screens += screen
    }

    override suspend fun appInstanceId(): String? =
        if (consent?.isCurrent == true && consent?.usageStatistics == true) "test-instance-id" else null
}
