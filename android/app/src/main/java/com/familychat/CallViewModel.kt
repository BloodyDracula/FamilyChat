package com.familychat

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familychat.signaling.SignalingClient
import com.familychat.signaling.SignalingListener
import com.familychat.signaling.SignalingMessage
import com.familychat.utils.AppSettings
import com.familychat.utils.CallForegroundService
import com.familychat.utils.CodeFormatter
import com.familychat.utils.SettingsRepository
import com.familychat.utils.SoundPlayer
import com.familychat.webrtc.WebRtcClient
import com.familychat.webrtc.WebRtcListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack

enum class CallPhase {
    IDLE,
    CONNECTING,
    OUTGOING,
    INCOMING,
    ACTIVE,
    ENDED,
}

data class CallUiState(
    val phase: CallPhase = CallPhase.IDLE,
    val roomCode: String = "",
    val codeFormatted: String = "",
    val inviteLink: String = "",
    val inputCode: String = "",
    val isHost: Boolean = false,
    val withVideo: Boolean = true,
    val micEnabled: Boolean = true,
    val cameraEnabled: Boolean = true,
    val speakerOn: Boolean = false,
    val error: String? = null,
    val remoteConnected: Boolean = false,
)

class CallViewModel(app: Application) : AndroidViewModel(app), SignalingListener, WebRtcListener {

    private val settingsRepo: SettingsRepository = (app as FamilyChatApp).settings
    private val sound = SoundPlayer(app)

    private var signaling: SignalingClient? = null
    private var webRtc: WebRtcClient? = null
    private var settings: AppSettings = AppSettings()
    private var isCaller = false
    private var pendingOfferSdp: String? = null

    private val _state = MutableStateFlow(CallUiState())
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    val eglBase get() = webRtc?.eglBase
    val webRtcClient get() = webRtc

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { settings = it }
        }
    }

    fun updateInputCode(text: String) {
        val digits = CodeFormatter.digitsOnly(text)
        _state.update {
            it.copy(inputCode = digits, error = null)
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private suspend fun ensureSignaling(): SignalingClient {
        if (signaling == null) {
            settings = settingsRepo.settings.first()
            signaling = SignalingClient(settings.signalUrl, this).also { it.connect() }
        }
        return signaling!!
    }

    fun createCall(withVideo: Boolean) = viewModelScope.launch {
        try {
            _state.update { it.copy(phase = CallPhase.CONNECTING, withVideo = withVideo, error = null) }
            ensureSignaling()
            signaling?.createRoom()
            isCaller = true
        } catch (e: Exception) {
            fail(getString(R.string.error_connect))
        }
    }

    fun joinCall(withVideo: Boolean) = viewModelScope.launch {
        val code = _state.value.inputCode
        if (code.length != 6) {
            _state.update { it.copy(error = getString(R.string.error_invalid_code)) }
            return@launch
        }
        try {
            _state.update { it.copy(phase = CallPhase.CONNECTING, withVideo = withVideo, error = null) }
            ensureSignaling()
            signaling?.joinRoom(code, withVideo)
            isCaller = false
        } catch (e: Exception) {
            fail(getString(R.string.error_connect))
        }
    }

    fun joinFromDeepLink(code: String, withVideo: Boolean = true) {
        updateInputCode(code)
        joinCall(withVideo)
    }

    fun acceptIncoming(withVideo: Boolean) {
        _state.update { it.copy(withVideo = withVideo, phase = CallPhase.CONNECTING) }
        sound.stopRinging()
        signaling?.sendAccept(withVideo)
        initWebRtc(withVideo)
        pendingOfferSdp?.let { sdp ->
            handleRemoteOffer(sdp, createAnswer = true)
            pendingOfferSdp = null
        }
    }

    fun rejectIncoming() {
        sound.stopRinging()
        signaling?.sendReject()
        endCall()
    }

    fun cancelCall() = endCall()

    fun toggleMic() = _state.update { it.copy(micEnabled = !it.micEnabled) }.also {
        webRtc?.setMicEnabled(_state.value.micEnabled)
    }

    fun toggleCamera() = _state.update { it.copy(cameraEnabled = !it.cameraEnabled) }.also {
        webRtc?.setCameraEnabled(_state.value.cameraEnabled)
    }

    fun toggleSpeaker() = _state.update { it.copy(speakerOn = !it.speakerOn) }

    fun switchCamera() = webRtc?.switchCamera()

    fun hangup() {
        signaling?.sendHangup()
        endCall()
    }

    private fun initWebRtc(video: Boolean) {
        if (webRtc != null) return
        viewModelScope.launch {
            settings = settingsRepo.settings.first()
            val client = WebRtcClient(getApplication(), settings, this@CallViewModel)
            client.init()
            client.createPeerConnection()
            client.startLocalMedia(video)
            webRtc = client
            CallForegroundService.start(getApplication())
        }
    }

    private fun handleRemoteOffer(sdp: String, createAnswer: Boolean) {
        val desc = SessionDescription(SessionDescription.Type.OFFER, sdp)
        webRtc?.setRemoteDescription(desc) {
            if (createAnswer) {
                webRtc?.createAnswer { answer ->
                    signaling?.sendAnswer(answer.description)
                }
            }
        }
    }

    override fun onConnected() {}

    override fun onMessage(message: SignalingMessage) {
        when (message.type) {
            "created" -> {
                val code = message.optString("code") ?: return
                val formatted = message.optString("codeFormatted") ?: CodeFormatter.formatDisplay(code)
                val link = message.optString("deepLink") ?: CodeFormatter.deepLink(code)
                _state.update {
                    it.copy(
                        phase = CallPhase.OUTGOING,
                        roomCode = code,
                        codeFormatted = formatted,
                        inviteLink = link,
                        isHost = true,
                    )
                }
                sound.playRinging()
            }
            "joined" -> {
                val code = message.optString("code") ?: _state.value.inputCode
                _state.update {
                    it.copy(
                        phase = CallPhase.OUTGOING,
                        roomCode = code,
                        codeFormatted = message.optString("codeFormatted") ?: CodeFormatter.formatDisplay(code),
                    )
                }
                initWebRtc(_state.value.withVideo)
            }
            "peer-joined" -> {
                sound.stopRinging()
                _state.update { it.copy(phase = CallPhase.ACTIVE, remoteConnected = true) }
                initWebRtc(_state.value.withVideo)
                if (isCaller) {
                    webRtc?.createOffer { offer ->
                        signaling?.sendOffer(offer.description)
                    }
                }
            }
            "peer-present" -> {
                // second peer already in room
            }
            "offer" -> {
                val sdp = message.optString("sdp") ?: return
                if (_state.value.phase == CallPhase.INCOMING || _state.value.phase == CallPhase.OUTGOING) {
                    if (webRtc == null) {
                        pendingOfferSdp = sdp
                        _state.update { it.copy(phase = CallPhase.INCOMING) }
                        sound.playRinging()
                    } else {
                        handleRemoteOffer(sdp, createAnswer = true)
                    }
                }
            }
            "answer" -> {
                val sdp = message.optString("sdp") ?: return
                val desc = SessionDescription(SessionDescription.Type.ANSWER, sdp)
                webRtc?.setRemoteDescription(desc)
                sound.stopRinging()
                sound.playConnected()
                _state.update { it.copy(phase = CallPhase.ACTIVE, remoteConnected = true) }
            }
            "ice-candidate" -> {
                val mid = message.optString("sdpMid") ?: return
                val index = message.raw.optInt("sdpMLineIndex")
                val candidate = message.optString("candidate") ?: return
                webRtc?.addIceCandidate(IceCandidate(mid, index, candidate))
            }
            "ringing" -> sound.playRinging()
            "reject", "peer-left", "hangup" -> endCall()
            "error" -> {
                val msg = when (message.optString("message")) {
                    "room_not_found" -> getString(R.string.error_room_not_found)
                    "room_full" -> getString(R.string.error_room_full)
                    "invalid_code" -> getString(R.string.error_invalid_code)
                    else -> getString(R.string.error_connect)
                }
                fail(msg)
            }
        }
    }

    override fun onDisconnected(error: String?) {
        if (_state.value.phase != CallPhase.IDLE) {
            fail(error ?: getString(R.string.error_network))
        }
    }

    override fun onLocalStream(stream: MediaStream) {}
    override fun onRemoteStream(stream: MediaStream) {
        val video = stream.videoTracks.firstOrNull()
        webRtc?.setRemoteVideoTrack(video)
        sound.playConnected()
        _state.update { it.copy(phase = CallPhase.ACTIVE, remoteConnected = true) }
    }

    override fun onIceCandidate(candidate: IceCandidate) {
        signaling?.sendIceCandidate(candidate.sdpMid, candidate.sdpMLineIndex, candidate.sdp)
    }

    override fun onConnectionState(state: PeerConnection.PeerConnectionState) {
        if (state == PeerConnection.PeerConnectionState.FAILED ||
            state == PeerConnection.PeerConnectionState.DISCONNECTED
        ) {
            fail(getString(R.string.error_connect))
        }
    }

    private fun endCall() {
        sound.stopRinging()
        sound.playEnded()
        CallForegroundService.stop(getApplication())
        webRtc?.close()
        webRtc = null
        signaling?.disconnect()
        signaling = null
        pendingOfferSdp = null
        isCaller = false
        _state.value = CallUiState()
    }

    private fun fail(message: String) {
        sound.stopRinging()
        _state.update { it.copy(error = message, phase = CallPhase.ENDED) }
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200)
            endCall()
        }
    }

    private fun getString(resId: Int): String = getApplication<Application>().getString(resId)

    override fun onCleared() {
        sound.release()
        endCall()
        super.onCleared()
    }
}
