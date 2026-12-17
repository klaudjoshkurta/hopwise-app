package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.ui.stop.CommunityMessage

@Composable
internal fun StopAmenity.positiveLabel(): String = stringResource(
    when (this) {
        StopAmenity.COVERED -> R.string.amenity_covered
        StopAmenity.SEATING -> R.string.amenity_seating
        StopAmenity.LIT_AT_NIGHT -> R.string.amenity_lit_at_night
        StopAmenity.ACCESSIBLE -> R.string.amenity_accessible
        StopAmenity.ELECTRONIC_BOARD -> R.string.amenity_electronic_board
    },
)

@Composable
internal fun StopAmenity.negativeLabel(): String = stringResource(
    when (this) {
        StopAmenity.COVERED -> R.string.amenity_no_covered
        StopAmenity.SEATING -> R.string.amenity_no_seating
        StopAmenity.LIT_AT_NIGHT -> R.string.amenity_no_lit_at_night
        StopAmenity.ACCESSIBLE -> R.string.amenity_no_accessible
        StopAmenity.ELECTRONIC_BOARD -> R.string.amenity_no_electronic_board
    },
)

@Composable
internal fun StopIssue.label(): String = stringResource(
    when (this) {
        StopIssue.STOP_CLOSED -> R.string.issue_stop_closed
        StopIssue.VERY_CROWDED -> R.string.issue_very_crowded
        StopIssue.BOARD_BROKEN -> R.string.issue_board_broken
    },
)

@Composable
internal fun CommunityMessage.text(): String = stringResource(
    when (this) {
        CommunityMessage.RATE_LIMITED -> R.string.community_rate_limited
        CommunityMessage.OFFLINE -> R.string.community_offline
        CommunityMessage.FAILED -> R.string.community_failed
        CommunityMessage.ALERT_ENDED -> R.string.community_alert_ended
        CommunityMessage.THANKS -> R.string.community_thanks
    },
)
