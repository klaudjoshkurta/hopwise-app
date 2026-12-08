package com.klaudjoshkurta.hopwise.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.designsystem.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.location.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.location.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.HomeTopBar
import com.klaudjoshkurta.hopwise.ui.stops.HomeViewModel
import com.klaudjoshkurta.hopwise.ui.stops.NearbyState

@Composable
fun HomeScreen(
    onOpenStop: (stopCode: String) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    /** Tracks coarse location permission state and forwards system dialog results to the ViewModel. */
    val permission = rememberLocationPermissionState { status ->
        when (status) {
            LocationPermissionStatus.Granted -> viewModel.onLoadNearby()
            LocationPermissionStatus.Denied -> viewModel.onLocationPermissionDenied(permanently = false)
            LocationPermissionStatus.PermanentlyDenied -> viewModel.onLocationPermissionDenied(permanently = true)
            LocationPermissionStatus.NotRequested -> Unit
        }
    }

    /** Permission may change in system settings while we're in the background. */
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose {  }
    }

    /** Already granted earlier → show nearby stops straight away. */
    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.nearby is NearbyState.Idle) {
            viewModel.onLoadNearby()
        }
    }

    Scaffold(
        topBar = {
            HomeTopBar()
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding)
        ) { }
    }
}

