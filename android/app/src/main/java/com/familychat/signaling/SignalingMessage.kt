package com.familychat.signaling

import org.json.JSONObject

data class SignalingMessage(
    val type: String,
    val raw: JSONObject,
) {
    fun optString(key: String): String? = raw.optString(key).takeIf { it.isNotEmpty() }
    fun optBoolean(key: String): Boolean = raw.optBoolean(key)
    fun optJSONObject(key: String): JSONObject? = raw.optJSONObject(key)

    companion object {
        fun parse(text: String): SignalingMessage {
            val json = JSONObject(text)
            return SignalingMessage(json.getString("type"), json)
        }
    }
}

fun JSONObject.toSignalPayload(): String = toString()
