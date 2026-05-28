package com.familychat.ui

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.familychat.CallPhase
import com.familychat.CallViewModel
import com.familychat.FamilyChatApp
import com.familychat.ui.screens.ActiveCallScreen
import com.familychat.ui.screens.ConnectingScreen
import com.familychat.ui.screens.HomeScreen
import com.familychat.ui.screens.IncomingCallScreen
import com.familychat.ui.screens.SettingsScreen
import com.familychat.utils.AppSettings

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
}

@Composable
fun FamilyChatNav(
    viewModel: CallViewModel = viewModel(),
    deepLinkCode: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val nav = rememberNavController()
    val context = LocalContext.current
    val settingsFlow = (context.applicationContext as FamilyChatApp).settings.settings
    val settings by settingsFlow.collectAsState(initial = AppSettings())

    if (deepLinkCode != null && state.phase == CallPhase.IDLE) {
        viewModel.joinFromDeepLink(deepLinkCode)
        onDeepLinkConsumed()
    }

    state.error?.let { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        viewModel.clearError()
    }

    val overlay = when (state.phase) {
        CallPhase.CONNECTING, CallPhase.OUTGOING -> "connecting"
        CallPhase.INCOMING -> "incoming"
        CallPhase.ACTIVE -> "active"
        else -> "none"
    }

    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                state = state,
                onCodeChange = viewModel::updateInputCode,
                onCall = { viewModel.joinCall(withVideo = true) },
                onCreate = { viewModel.createCall(withVideo = true) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                initial = settings,
                onSave = { appSettings ->
                    (context.applicationContext as FamilyChatApp).settings.save(appSettings)
                },
                onBack = { nav.popBackStack() },
            )
        }
    }

    Crossfade(targetState = overlay, label = "call_overlay") { mode ->
        when (mode) {
            "connecting" -> ConnectingScreen(
                state = state,
                onCancel = viewModel::cancelCall,
            )
            "incoming" -> IncomingCallScreen(
                state = state,
                onAcceptVideo = { viewModel.acceptIncoming(true) },
                onAcceptAudio = { viewModel.acceptIncoming(false) },
                onDecline = viewModel::rejectIncoming,
            )
            "active" -> ActiveCallScreen(
                state = state,
                eglBase = viewModel.eglBase,
                webRtc = viewModel.webRtcClient,
                onToggleMic = viewModel::toggleMic,
                onToggleCamera = viewModel::toggleCamera,
                onSwitchCamera = viewModel::switchCamera,
                onToggleSpeaker = viewModel::toggleSpeaker,
                onHangup = viewModel::hangup,
            )
        }
    }
}
