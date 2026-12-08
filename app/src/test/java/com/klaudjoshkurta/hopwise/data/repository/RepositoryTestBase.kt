package com.klaudjoshkurta.hopwise.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.klaudjoshkurta.hopwise.data.local.HopwiseDatabase
import com.klaudjoshkurta.hopwise.data.remote.EmptyBodyInterceptor
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.di.NetworkModule
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import com.klaudjoshkurta.hopwise.testing.NOW
import com.klaudjoshkurta.hopwise.testing.fixture
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.robolectric.annotation.SQLiteMode

/**
 * Shared setup: a real Retrofit client pointed at a local MockWebServer (never the real OASA API)
 * and an in-memory Room database, both thrown away after each test.
 */
@SQLiteMode(SQLiteMode.Mode.LEGACY)
abstract class RepositoryTestBase {
    protected lateinit var server: MockWebServer
    protected lateinit var db: HopwiseDatabase
    protected lateinit var api: OasaApi
    protected var now = NOW
    protected val time = TimeProvider { now }

    @Before
    fun setUpBase() {
        server = MockWebServer().apply { start() }
        api = NetworkModule.createOasaApi(
            server.url("/").toString(),
            OkHttpClient.Builder().addInterceptor(EmptyBodyInterceptor()).build(),
        )
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), HopwiseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDownBase() {
        db.close()
        server.close()
    }

    protected fun enqueueFixture(name: String) =
        server.enqueue(MockResponse.Builder().code(200).body(fixture(name)).build())

    protected fun enqueueBody(body: String) = server.enqueue(MockResponse.Builder().code(200).body(body).build())

    protected fun enqueueError(code: Int) = server.enqueue(MockResponse.Builder().code(code).body("").build())
}
