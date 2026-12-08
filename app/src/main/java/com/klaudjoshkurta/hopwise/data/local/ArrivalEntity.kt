package com.klaudjoshkurta.hopwise.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "arrivals",
    indices = [Index("stopCode")]
)
data class ArrivalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stopCode: String,
    val routeCode: String,
    val vehicleCode: String,
    val minutes: Int,
    val fetchedAtMillis: Long,
)