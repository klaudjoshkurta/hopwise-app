package com.klaudjoshkurta.hopwise.di

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.LocationServices
import com.klaudjoshkurta.hopwise.data.remote.PhotonPlaceSearchRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreConsentRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreProfileRepository
import com.klaudjoshkurta.hopwise.data.repository.DataStoreSettingsRepository
import com.klaudjoshkurta.hopwise.data.repository.FusedLocationRepository
import com.klaudjoshkurta.hopwise.data.repository.LocalMarkerRepository
import com.klaudjoshkurta.hopwise.data.telemetry.FirebaseTelemetry
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import com.klaudjoshkurta.hopwise.domain.repository.PlaceSearchRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Wires domain interfaces to their implementations. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds abstract fun bindsSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
    @Binds abstract fun bindsProfileRepository(impl: DataStoreProfileRepository): ProfileRepository
    @Binds abstract fun bindsLocationRepository(impl: FusedLocationRepository): LocationRepository
    @Binds abstract fun bindsMarkerRepository(repo: LocalMarkerRepository): MarkerRepository
    @Binds abstract fun bindsPlaceSearchRepository(repo: PhotonPlaceSearchRepository): PlaceSearchRepository
    @Binds abstract fun bindsConsentRepository(impl: DataStoreConsentRepository): ConsentRepository
    @Binds abstract fun bindsTelemetry(impl: FirebaseTelemetry): Telemetry

    companion object {
        @Provides
        fun providesTimeProvider(): TimeProvider = TimeProvider { System.currentTimeMillis() }

        @Provides
        fun providesFusedLocationClient(@ApplicationContext context: Context): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)

        @Provides
        fun providesGeofencingClient(@ApplicationContext context: Context): GeofencingClient =
            LocationServices.getGeofencingClient(context)
    }
}
