package com.klaudjoshkurta.hopwise

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.ui.RootViewModel
import com.klaudjoshkurta.hopwise.ui.navigation.AppNavigation

@Composable
fun HopwiseApp() {
    val rootViewModel: RootViewModel = hiltViewModel()
    val startRoute by rootViewModel.startRoute.collectAsStateWithLifecycle()
    val sessionStatus by rootViewModel.sessionStatus.collectAsStateWithLifecycle()
    val route = startRoute

    if (route == null) {
        // Supabase is still loading the saved session from disk
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }
    else {
        AppNavigation(
            startRoute = route,
            sessionStatus = sessionStatus
        )
    }
}