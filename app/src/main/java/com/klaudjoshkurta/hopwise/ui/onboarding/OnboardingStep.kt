package com.klaudjoshkurta.hopwise.ui.onboarding

/** The onboarding steps, in order. The step dots count [entries]. */
enum class OnboardingStep {
    /** What Hopwise is, with a "Get started" button. */
    Intro,

    /** Why Hopwise wants location, with "Allow location" and "Not now". */
    Location,

    /** Pick a name and an avatar for the local profile. */
    Profile,
}
