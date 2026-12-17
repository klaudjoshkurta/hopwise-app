package com.klaudjoshkurta.hopwise.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.klaudjoshkurta.hopwise.data.local.HopwiseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesDatabase(@ApplicationContext context: Context): HopwiseDatabase =
        Room.databaseBuilder(context, HopwiseDatabase::class.java, HopwiseDatabase.NAME)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun providesStopDao(db: HopwiseDatabase) = db.stopDao()
    @Provides fun providesLineDao(db: HopwiseDatabase) = db.lineDao()
    @Provides fun providesRouteDao(db: HopwiseDatabase) = db.routeDao()
    @Provides fun providesArrivalDao(db: HopwiseDatabase) = db.arrivalDao()
    @Provides fun providesFavoriteDao(db: HopwiseDatabase) = db.favoriteDao()
    @Provides fun providesSyncStateDao(db: HopwiseDatabase) = db.syncStateDao()

    @Provides
    @Singleton
    fun providesPreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}
