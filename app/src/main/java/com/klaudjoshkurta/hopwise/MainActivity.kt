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

        setContent {
            HopwiseTheme {
                ArrivalsSpike(api)
            }
        }
    }
}

@Composable
private fun ArrivalsSpike(api: OasaApi) {
    LaunchedEffect(Unit) {
        try {
            val dtos = api.getStopArrivals(stopCode = "400075")
            Log.d("Hopwise", "Raw: $dtos")
            dtos.mapNotNull { it.toDomain() }.forEach { Log.d("Hopwise", it.toString()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Hopwise", "Request failed: $e", e)
        }
    }
}
