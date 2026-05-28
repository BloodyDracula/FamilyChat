package com.familychat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.familychat.CallUiState
import com.familychat.R
import com.familychat.ui.components.AvatarPulse

@Composable
fun IncomingCallScreen(
    state: CallUiState,
    onAcceptVideo: () -> Unit,
    onAcceptAudio: () -> Unit,
    onDecline: () -> Unit,
) {
    val code = state.codeFormatted.ifEmpty { state.inputCode }.ifEmpty { "??" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.incoming_call),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(24.dp))
            AvatarPulse(label = code, size = 120.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.incoming_from, code),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(48.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconButton(
                    onClick = onDecline,
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colorResource(R.color.accent_red),
                    ),
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = stringResource(R.string.decline), tint = Color.White)
                }
                FilledIconButton(
                    onClick = onAcceptVideo,
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colorResource(R.color.accent_green),
                    ),
                ) {
                    Icon(Icons.Default.Call, contentDescription = stringResource(R.string.answer), tint = Color.White)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onAcceptVideo,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.answer_video))
                }
                OutlinedButton(
                    onClick = onAcceptAudio,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.answer_audio))
                }
            }
        }
    }
}
