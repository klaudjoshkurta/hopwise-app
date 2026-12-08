package com.klaudjoshkurta.hopwise.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.OfflineBanner
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.component.WithCurrentTime
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.DataError

/** Show Greek stop/line names when the app runs in Greek, English (with Greek fallback) otherwise. */
@Composable
fun preferGreekNames(): Boolean = LocalConfiguration.current.locales[0].language == "el"

@Composable
fun minutesText(minutes: Int): String =
    if (minutes <= 0) stringResource(R.string.arrival_now)
    else pluralStringResource(R.plurals.minutes_short, minutes, minutes)

@Composable
fun agoText(lastUpdatedMillis: Long, nowMillis: Long): String {
    val minutes = ((nowMillis - lastUpdatedMillis) / 60_000).toInt().coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.ago_just_now)
        minutes < 60 -> pluralStringResource(R.plurals.ago_minutes, minutes, minutes)
        else -> (minutes / 60).let { hours -> pluralStringResource(R.plurals.ago_hours, hours, hours) }
    }
}

@Composable
fun errorMessage(error: DataError): String = when (error) {
    DataError.Network -> stringResource(R.string.error_network)
    DataError.RateLimited -> stringResource(R.string.error_rate_limited)
    is DataError.Http -> stringResource(R.string.error_server, error.code)
    DataError.Parse -> stringResource(R.string.error_parse)
    DataError.LocationPermissionMissing -> stringResource(R.string.nearby_denied_body)
    DataError.LocationUnavailable -> stringResource(R.string.nearby_location_unavailable)
    is DataError.Unknown -> stringResource(R.string.error_unknown)
}

@Composable
fun distanceText(meters: Int): String =
    if (meters < 1_000) stringResource(R.string.distance_meters, meters)
    else stringResource(
        R.string.distance_kilometers,
        String.format(LocalConfiguration.current.locales[0], "%.1f", meters / 1_000.0),
    )

@Composable
fun arrivalContentDescription(arrival: Arrival, preferGreek: Boolean): String {
    val line = arrival.lineId ?: stringResource(R.string.unknown_line)
    val minutes = minutesText(arrival.minutesUntilArrival)
    val direction = arrival.localizedRouteName(preferGreek)
    return if (direction != null) stringResource(R.string.cd_arrival_with_direction, line, direction, minutes)
    else stringResource(R.string.cd_arrival, line, minutes)
}

/**
 * Shows how fresh cached data is: the offline banner when the last refresh failed for lack of
 * connection, otherwise a quiet "Updated X ago" line.
 */
@Composable
fun FreshnessIndicator(lastUpdatedMillis: Long?, isOffline: Boolean, modifier: Modifier = Modifier) {
    WithCurrentTime { now ->
        when {
            isOffline && lastUpdatedMillis != null ->
                OfflineBanner(stringResource(R.string.offline_updated_ago, agoText(lastUpdatedMillis, now)), modifier)
            isOffline -> OfflineBanner(stringResource(R.string.offline_no_data), modifier)
            lastUpdatedMillis != null -> AppText(
                text = stringResource(R.string.updated_ago, agoText(lastUpdatedMillis, now)),
                emphasis = TextEmphasis.Secondary,
                modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}
