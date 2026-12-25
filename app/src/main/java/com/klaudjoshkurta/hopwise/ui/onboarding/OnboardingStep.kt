package com.klaudjoshkurta.hopwise.ui.onboarding

/**
 * The onboarding steps, in order.
 *
 * Onboarding content always comes first ([Intro]), followed by [Location], then privacy [Consent]
 * (included on first launch whenever consent is still needed), and finally the local [Profile].
 */
enum class OnboardingStep {
    /** What Hopwise is, with a "Get started" button. */
    Intro,

    /** Why Hopwise wants location, with "Allow location" and "Not now". */
    Location,

    /** Optional anonymous analytics & crash-report choices. */
    Consent,

    /** Pick a name and an avatar for the local profile. */
    Profile,
}
