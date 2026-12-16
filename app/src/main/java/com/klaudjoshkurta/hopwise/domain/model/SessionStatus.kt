package com.klaudjoshkurta.hopwise.domain.model

sealed interface SessionStatus {
    data object Loading : SessionStatus
    data object SignedIn : SessionStatus
    data object SignedOut : SessionStatus
}