package com.familychat.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.familychat.CallUiState
import com.familychat.R
import com.familychat.ui.components.AudioVisualizer
import org.webrtc.EglBase
import org.webrtc.SurfaceViewRenderer
import kotlin.math.roundToInt

@Composable
fun ActiveCallScreen(
    state: CallUiState,
    eglBase: EglBase?,
    webRtc: com.familychat.webrtc.WebRtcClient?,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onHangup: () -> Unit,
) {
    val showVideo = state.withVideo && state.cameraEnabled
    val pipOffset = remember { mutableStateOf(IntOffset(16, 16)) }
    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(targetState = showVideo, label = "mode") { videoMode ->
            if (videoMode && eglBase != null) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).also { remote ->
                            webRtc?.bindRemote(remote)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    AudioVisualizer()
                }
            }
        }

        if (showVideo && eglBase != null) {
            AndroidView(
                factory = { ctx ->
                    SurfaceViewRenderer(ctx).also { local ->
                        webRtc?.bindLocal(local)
                    }
                },
                modifier = Modifier
                    .offset { pipOffset.value }
                    .size(120.dp, 160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            pipOffset.value = IntOffset(
                                (pipOffset.value.x + drag.x).roundToInt(),
                                (pipOffset.value.y + drag.y).roundToInt(),
                            )
                        }
                    },
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colorResource(R.color.controls_gradient_start),
                            colorResource(R.color.controls_gradient_end),
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlIcon(
                onClick = onToggleMic,
                active = state.micEnabled,
                onIcon = Icons.Default.Mic,
                offIcon = Icons.Default.MicOff,
            )
            if (state.withVideo) {
                ControlIcon(
                    onClick = onToggleCamera,
                    active = state.cameraEnabled,
                    onIcon = Icons.Default.Videocam,
                    offIcon = Icons.Default.VideocamOff,
                )
                FilledIconButton(
                    onClick = onSwitchCamera,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                    ),
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = stringResource(R.string.switch_camera), tint = Color.White)
                }
            }
            ControlIcon(
                onClick = onToggleSpeaker,
                active = state.speakerOn,
                onIcon = Icons.AutoMirrored.Filled.VolumeUp,
                offIcon = Icons.AutoMirrored.Filled.VolumeUp,
            )
            FilledIconButton(
                onClick = onHangup,
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colorResource(R.color.accent_red),
                ),
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = stringResource(R.string.end_call), tint = Color.White)
            }
        }
    }
}

@Composable
private fun ControlIcon(
    onClick: () -> Unit,
    active: Boolean,
    onIcon: androidx.compose.ui.graphics.vector.ImageVector,
    offIcon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (active) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
        ),
    ) {
        Icon(
            imageVector = if (active) onIcon else offIcon,
            contentDescription = null,
            tint = Color.White,
        )
    }
}
