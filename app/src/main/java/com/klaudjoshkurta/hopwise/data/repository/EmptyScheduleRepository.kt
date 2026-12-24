package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Timetable
import com.klaudjoshkurta.hopwise.domain.repository.ScheduledDeparturesRepository
import javax.inject.Inject

class EmptyScheduleRepository @Inject constructor() : ScheduledDeparturesRepository {
    override suspend fun getScheduledDepartures(stopCode: String, limit: Int) =
        DataResult.Success(Timetable(emptyList(), emptySet(), null))
}
