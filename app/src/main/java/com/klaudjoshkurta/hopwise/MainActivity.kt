package com.klaudjoshkurta.hopwise

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.data.repository.ArrivalsRepositoryImpl
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // TEMPORARY SPIKE: moves into a repository with Hilt.
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true // lets unquoted numbers decode into the DTO's String fields
        }
        val api = Retrofit.Builder()
            .baseUrl(OasaApi.BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create<OasaApi>()

        // TEMPORARY: Hilt will build these for us soon.
        val repository = ArrivalsRepositoryImpl(api)
        val observeArrivals = ObserveStopArrivalsUseCase(
            getStopArrivals = GetStopArrivalsUseCase(repository),
        )

        setContent {
            HopwiseTheme {
                ArrivalsSpike(observeArrivals)
            }
        }
    }
}

@Composable
private fun ArrivalsSpike(
    observeArrivals: ObserveStopArrivalsUseCase
) {
    LaunchedEffect(Unit) {
        try {
            observeArrivals(stopCode = "400075").collect { arrivals ->
                Log.d("Hopwise", "Update: ${arrivals.size} arrivals")
                arrivals.forEach {
                    Log.d("Hopwise", it.toString())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Hopwise", "Request failed: $e", e)
        }
    }
}
