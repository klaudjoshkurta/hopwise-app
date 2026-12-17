package com.klaudjoshkurta.hopwise.data.repository

import androidx.room.withTransaction
import com.klaudjoshkurta.hopwise.data.local.HopwiseDatabase
import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.mapper.NetworkSnapshot
import com.klaudjoshkurta.hopwise.data.mapper.mapSnapshot
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.data.remote.supabase.SupabaseTransitApi
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.SnapshotRequest
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface NetworkStore {
    suspend fun version(): Int?
    suspend fun replace(snapshot: NetworkSnapshot)
}

class RoomNetworkStore @Inject constructor(
    private val db: HopwiseDatabase,
    private val time: TimeProvider,
) : NetworkStore {
    override suspend fun version() = db.transitDao().meta()?.version

    override suspend fun replace(snapshot: NetworkSnapshot) = db.withTransaction {
        with(db.transitDao()) {
            clearSchedule()
            clearRouteStops()
            clearRoutes()
            clearShapes()
            clearLines()
            clearStops()
            db.stopDao().upsert(snapshot.stops)
            db.lineDao().upsert(snapshot.lines)
            db.routeDao().upsert(snapshot.routes)
            db.routeDao().insertRouteStops(snapshot.positions)
            insertShapes(snapshot.shapes)
            save(snapshot.meta)
            db.syncStateDao().markSuccess(SyncKeys.LINES, time)
        }
    }
}

@Singleton
class SupabaseTransitSyncRepository @Inject constructor(
    private val api: SupabaseTransitApi,
    private val store: NetworkStore,
) : TransitSyncRepository {
    @Volatile private var generation = 0L
    private val lock = Mutex()
    private val mutableState = MutableStateFlow<TransitState>(TransitState.NotSynced)
    override val state = mutableState.asStateFlow()

    override suspend fun checkVersion(): DataResult<Unit> =
        when (val result = safeApiCall { api.currentVersion().id != store.version() }) {
            is DataResult.Failure -> result
            is DataResult.Success -> if (result.data) sync(force = true) else UNIT_SUCCESS
        }

    override suspend fun sync(force: Boolean): DataResult<Unit> {
        if (!force && state.value is TransitState.Ready) return UNIT_SUCCESS
        val before = generation
        return lock.withLock {
            // A request that completed while this caller waited already checked the server.
            if (before != generation || (!force && state.value is TransitState.Ready)) {
                val failed = state.value as? TransitState.Failed
                if (failed != null) return@withLock DataResult.Failure(failed.error)
                if (state.value is TransitState.Ready) return@withLock UNIT_SUCCESS
            }
            // Reading an already installed network must never wait for the launch check.
            var local: Int? = null
            val result = safeApiCall {
                local = store.version()
                mutableState.value = local?.let { TransitState.Ready(it) } ?: TransitState.Syncing
                if (local == null || force) {
                    val body = api.networkSnapshot(SnapshotRequest(local))
                    val snapshot = withContext(Dispatchers.Default) { mapSnapshot(body) }
                    if (snapshot != null) {
                        store.replace(snapshot)
                        local = snapshot.meta.version
                    }
                }
                requireNotNull(local)
                Unit
            }
            mutableState.value = when (result) {
                is DataResult.Success -> TransitState.Ready(requireNotNull(local))
                is DataResult.Failure -> TransitState.Failed(result.error, local != null)
            }
            generation++
            result
        }
    }
}
