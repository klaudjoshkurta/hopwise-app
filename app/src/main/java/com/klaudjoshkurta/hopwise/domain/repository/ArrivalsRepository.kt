package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.Arrival

interface ArrivalsRepository {
    /** Returns the upcoming arrivals for the stop with the given [stopCode]. */
    suspend fun getArrivals(stopCode: String): List<Arrival>
}
