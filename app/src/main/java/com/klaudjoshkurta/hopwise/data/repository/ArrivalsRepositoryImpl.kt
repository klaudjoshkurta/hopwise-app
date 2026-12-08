package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ArrivalsRepositoryImpl(
    private val api: OasaApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ArrivalsRepository {

    override suspend fun getArrivals(stopCode: String): List<Arrival> =
        withContext(ioDispatcher) {
            api.getStopArrivals(stopCode).mapNotNull { it.toDomain() }
        }
}