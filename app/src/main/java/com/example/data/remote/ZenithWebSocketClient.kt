package com.example.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class ConnectionState { OFFLINE, CONNECTING, ONLINE }

class ZenithWebSocketClient(
  private val onEvent: (event: String, data: JSONObject) -> Unit,
) {
  private val client = OkHttpClient.Builder()
    .pingInterval(25, TimeUnit.SECONDS)
    .connectTimeout(6, TimeUnit.SECONDS)
    .build()

  private var webSocket: WebSocket? = null
  private val _state = MutableStateFlow(ConnectionState.OFFLINE)
  val state: StateFlow<ConnectionState> = _state.asStateFlow()

  fun connect(serverUrl: String, token: String) {
    disconnect()
    if (token.isBlank()) {
      _state.value = ConnectionState.OFFLINE
      return
    }
    val wsBase = serverUrl.trimEnd('/').replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
    val encodedToken = URLEncoder.encode(token, "UTF-8")
    val request = Request.Builder().url("$wsBase/ws?token=$encodedToken").build()
    _state.value = ConnectionState.CONNECTING

    webSocket = client.newWebSocket(
      request,
      object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
          _state.value = ConnectionState.ONLINE
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
          runCatching {
            val json = JSONObject(text)
            val event = json.optString("event", "")
            val data = json.optJSONObject("data") ?: JSONObject()
            if (event.isNotEmpty()) onEvent(event, data)
          }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
          _state.value = ConnectionState.OFFLINE
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
          _state.value = ConnectionState.OFFLINE
        }
      },
    )
  }

  fun sendSignal(event: String, data: JSONObject) {
    val packet = JSONObject().put("event", event).put("data", data)
    webSocket?.send(packet.toString())
  }

  fun disconnect() {
    webSocket?.close(1000, "Client closing")
    webSocket = null
    _state.value = ConnectionState.OFFLINE
  }
}
