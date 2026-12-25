package com.klaudjoshkurta.hopwise.ui.tips

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.klaudjoshkurta.hopwise.R

/** Brand accent tint applied to a tutorial tip's badge and callout surfaces. */
enum class TipAccent { Blue, Yellow, Coral }

/**
 * Single tutorial tip shared between the first-launch onboarding walkthrough and the
 * Menu → Tips & Tricks screen.
 */
data class TutorialTip(
    val id: String,
    @param:RawRes val gifRes: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val badgeRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
    @param:StringRes val proTipRes: Int,
    @param:StringRes val mediaDescriptionRes: Int,
    val accent: TipAccent,
)

/** Ordered tutorial walkthrough of Hopwise's core workflows. */
val TutorialTips: List<TutorialTip> = listOf(
    TutorialTip(
        id = "pin_place",
        gifRes = R.raw.tutorial_pin_place,
        icon = R.drawable.ic_marker_map_pin,
        badgeRes = R.string.tip_pin_place_badge,
        titleRes = R.string.tip_pin_place_title,
        bodyRes = R.string.tip_pin_place_body,
        proTipRes = R.string.tip_pin_place_pro,
        mediaDescriptionRes = R.string.tip_pin_place_cd,
        accent = TipAccent.Blue,
    ),
    TutorialTip(
        id = "place_todos",
        gifRes = R.raw.tutorial_place_todos,
        icon = R.drawable.ic_list_todo,
        badgeRes = R.string.tip_place_todos_badge,
        titleRes = R.string.tip_place_todos_title,
        bodyRes = R.string.tip_place_todos_body,
        proTipRes = R.string.tip_place_todos_pro,
        mediaDescriptionRes = R.string.tip_place_todos_cd,
        accent = TipAccent.Yellow,
    ),
    TutorialTip(
        id = "nearby_reminders",
        gifRes = R.raw.tutorial_nearby_reminders,
        icon = R.drawable.ic_bell,
        badgeRes = R.string.tip_nearby_reminders_badge,
        titleRes = R.string.tip_nearby_reminders_title,
        bodyRes = R.string.tip_nearby_reminders_body,
        proTipRes = R.string.tip_nearby_reminders_pro,
        mediaDescriptionRes = R.string.tip_nearby_reminders_cd,
        accent = TipAccent.Coral,
    ),
    TutorialTip(
        id = "general_todos",
        gifRes = R.raw.tutorial_general_todos,
        icon = R.drawable.ic_marker_star,
        badgeRes = R.string.tip_general_todos_badge,
        titleRes = R.string.tip_general_todos_title,
        bodyRes = R.string.tip_general_todos_body,
        proTipRes = R.string.tip_general_todos_pro,
        mediaDescriptionRes = R.string.tip_general_todos_cd,
        accent = TipAccent.Blue,
    ),
)
