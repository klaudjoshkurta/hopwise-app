package com.klaudjoshkurta.hopwise.di

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.klaudjoshkurta.hopwise.data.repository.DataStoreConsentRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreProfileRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreRecentStopsRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreSettingsRepository
import com.klaudjoshkurta.hopwise.data.repository.FusedLocationRepository
import com.klaudjoshkurta.hopwise.data.repository.NetworkStore
import com.klaudjoshkurta.hopwise.data.repository.OfflineFirstArrivalsRepository
import com.klaudjoshkurta.hopwise.data.repository.OfflineFirstLinesRepository
import com.klaudjoshkurta.hopwise.data.repository.OfflineFirstStopsRepository
import com.klaudjoshkurta.hopwise.data.repository.RoomFavoritesRepository
import com.klaudjoshkurta.hopwise.data.repository.RoomNetworkStore
import com.klaudjoshkurta.hopwise.data.repository.RoomScheduleStore
import com.klaudjoshkurta.hopwise.data.repository.ScheduleStore
import com.klaudjoshkurta.hopwise.data.repository.SupabaseScheduledDeparturesRepository
import com.klaudjoshkurta.hopwise.data.repository.SupabaseStopCommunityRepository
import com.klaudjoshkurta.hopwise.data.repository.SupabaseTransitSyncRepository
import com.klaudjoshkurta.hopwise.data.telemetry.FirebaseTelemetry
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.RecentStopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.ScheduledDeparturesRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopCommunityRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import com.klaudjoshkurta.hopwise.domain.repository.TransitSyncRepository
import com.klaudjoshkurta.hopwise.widget.GlanceWidgetUpdater
import com.klaudjoshkurta.hopwise.work.WidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/**
 * Wires domain interfaces to their implementations. `@Binds` is like registering a provider
 * for an interface token in a DI container: whoever asks for ArrivalsRepository gets the impl.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds abstract fun scheduleStore(store: RoomScheduleStore): ScheduleStore
    @Binds abstract fun schedules(repo: SupabaseScheduledDeparturesRepository): ScheduledDeparturesRepository
    @Binds abstract fun networkStore(store: RoomNetworkStore): NetworkStore
    @Binds abstract fun transitSync(repo: SupabaseTransitSyncRepository): TransitSyncRepository
    @Binds abstract fun stopCommunity(repo: SupabaseStopCommunityRepository): StopCommunityRepository

    @Binds abstract fun bindsArrivalsRepository(impl: OfflineFirstArrivalsRepository): ArrivalsRepository
    @Binds abstract fun bindsStopsRepository(impl: OfflineFirstStopsRepository): StopsRepository
    @Binds abstract fun bindsLinesRepository(impl: OfflineFirstLinesRepository): LinesRepository
    @Binds abstract fun bindsFavoritesRepository(impl: RoomFavoritesRepository): FavoritesRepository
    @Binds abstract fun bindsSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
    @Binds abstract fun bindsProfileRepository(impl: DataStoreProfileRepository): ProfileRepository
    @Binds abstract fun bindsRecentStopsRepository(impl: DataStoreRecentStopsRepository): RecentStopsRepository
    @Binds abstract fun bindsLocationRepository(impl: FusedLocationRepository): LocationRepository
    @Binds abstract fun bindsWidgetUpdater(impl: GlanceWidgetUpdater): WidgetUpdater
    @Binds abstract fun bindsConsentRepository(impl: DataStoreConsentRepository): ConsentRepository
    @Binds abstract fun bindsTelemetry(impl: FirebaseTelemetry): Telemetry

    companion object {
        @Provides
        fun providesTimeProvider(): TimeProvider = TimeProvider { System.currentTimeMillis() }

        @Provides
        fun providesFusedLocationClient(@ApplicationContext context: Context): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
    }
}
