package com.familychat.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.familychat.R
import com.familychat.utils.AppSettings
import com.familychat.utils.DefaultCamera
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initial: AppSettings,
    onSave: suspend (AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(initial) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(stringResource(R.string.default_camera))
            RowSwitch(
                labelFront = stringResource(R.string.camera_front),
                labelBack = stringResource(R.string.camera_back),
                isFront = settings.defaultCamera == DefaultCamera.FRONT,
                onToggle = {
                    settings = settings.copy(
                        defaultCamera = if (it) DefaultCamera.FRONT else DefaultCamera.BACK,
                    )
                },
            )
            Spacer(Modifier.height(8.dp))
            RowSwitch(
                labelFront = stringResource(R.string.auto_accept_video),
                labelBack = "",
                isFront = settings.autoAcceptVideo,
                onToggle = { settings = settings.copy(autoAcceptVideo = it) },
                single = true,
            )
            Spacer(Modifier.height(16.dp))
            SettingsField(stringResource(R.string.signal_server), settings.signalUrl) {
                settings = settings.copy(signalUrl = it)
            }
            SettingsField(stringResource(R.string.turn_server), settings.turnUrl) {
                settings = settings.copy(turnUrl = it)
            }
            SettingsField(stringResource(R.string.turn_user), settings.turnUser) {
                settings = settings.copy(turnUser = it)
            }
            SettingsField(stringResource(R.string.turn_pass), settings.turnPass) {
                settings = settings.copy(turnPass = it)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    scope.launch {
                        onSave(settings)
                        Toast.makeText(context, R.string.saved, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun SettingsField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
    )
}

@Composable
private fun RowSwitch(
    labelFront: String,
    labelBack: String,
    isFront: Boolean,
    onToggle: (Boolean) -> Unit,
    single: Boolean = false,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
    ) {
        Text(if (single) labelFront else if (isFront) labelFront else labelBack)
        Switch(checked = isFront, onCheckedChange = onToggle)
    }
}
