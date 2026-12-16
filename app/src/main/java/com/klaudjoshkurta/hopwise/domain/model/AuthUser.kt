package com.klaudjoshkurta.hopwise.domain.model

/** The signed-in user, as the domain sees it. No supabase-kt types here. */
data class AuthUser(
    val id: String,
    /** display_name / full_name / name from the auth user's metadata, else the email before the @ */
    val suggestedName: String?,
)