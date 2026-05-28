package com.familychat

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.familychat.ui.FamilyChatNav
import com.familychat.ui.theme.FamilyChatTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

class MainActivity : ComponentActivity() {

    private var deepLinkCode by mutableStateOf<String?>(null)

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        parseDeepLink(intent?.data?.lastPathSegment)

        setContent {
            val permissions = rememberMultiplePermissionsState(
                listOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS,
                ),
            )
            if (!permissions.allPermissionsGranted) {
                permissions.launchMultiplePermissionRequest()
            }

            FamilyChatTheme {
                FamilyChatNav(
                    deepLinkCode = deepLinkCode,
                    onDeepLinkConsumed = { deepLinkCode = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        parseDeepLink(intent.data?.lastPathSegment)
    }

    private fun parseDeepLink(segment: String?) {
        val code = segment?.filter { it.isDigit() }?.take(6)
        if (!code.isNullOrEmpty()) deepLinkCode = code
    }
}
