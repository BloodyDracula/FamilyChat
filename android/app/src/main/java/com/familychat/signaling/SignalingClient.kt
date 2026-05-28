package com.familychat.signaling

import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

interface SignalingListener {
    fun onConnected()
    fun onMessage(message: SignalingMessage)
    fun onDisconnected(error: String?)
}

class SignalingClient(
    private val url: String,
    private val listener: SignalingListener,
) {
    private val client = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    val events: SharedFlow<SignalingMessage> get() = _events
    private val _events = MutableSharedFlow<SignalingMessage>(extraBufferCapacity = 32)

    fun connect() {
        disconnect()
        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                listener.onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val msg = SignalingMessage.parse(text)
                    _events.tryEmit(msg)
                    listener.onMessage(msg)
                } catch (e: Exception) {
                    Log.e(TAG, "parse error", e)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                listener.onDisconnected(null)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                listener.onDisconnected(t.message)
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "bye")
        webSocket = null
    }

    fun send(type: String, block: (JSONObject.() -> Unit)? = null) {
        val json = JSONObject().put("type", type)
        block?.invoke(json)
        webSocket?.send(json.toString())
    }

    fun createRoom() = send("create")
    fun joinRoom(code: String, video: Boolean) = send("join") {
        put("code", code.filter { it.isDigit() })
        put("video", video)
    }

    fun sendOffer(sdp: String) = send("offer") { put("sdp", sdp) }
    fun sendAnswer(sdp: String) = send("answer") { put("sdp", sdp) }
    fun sendIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidate: String) = send("ice-candidate") {
        put("sdpMid", sdpMid)
        put("sdpMLineIndex", sdpMLineIndex)
        put("candidate", candidate)
    }

    fun sendRinging() = send("ringing")
    fun sendAccept(video: Boolean) = send("accept") { put("video", video) }
    fun sendReject() = send("reject")
    fun sendHangup() = send("hangup")

    companion object {
        private const val TAG = "SignalingClient"
    }
}
