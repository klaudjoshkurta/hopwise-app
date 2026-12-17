package com.klaudjoshkurta.hopwise.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.klaudjoshkurta.hopwise.R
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
    DataError.MissingTransitConfiguration -> stringResource(R.string.transit_config_missing)
    DataError.Network -> stringResource(R.string.error_network)
    DataError.RateLimited -> stringResource(R.string.error_rate_limited)
    DataError.ReportNotActive -> stringResource(R.string.community_alert_ended)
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
