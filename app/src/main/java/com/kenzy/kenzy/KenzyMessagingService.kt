package com.kenzy.kenzy

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject

/**
 * Instant push, when the phone has a token and the server sends.
 *
 * The payload carries the same fields the polling endpoint returns, so both
 * paths draw the same notification. A message that arrives here does not wait
 * for the 15-minute check; that check stays as the fallback for phones where
 * FCM does not deliver.
 */
class KenzyMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Push.registerToken(this, token)
        Push.register(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = JSONObject()
        message.data.forEach { (k, v) -> data.put(k, v) }

        val n = message.notification
        if (data.optString("title_ar").isEmpty()) data.put("title_ar", n?.title ?: "كنزي")
        if (data.optString("title_en").isEmpty()) data.put("title_en", n?.title ?: "Kenzy")
        if (data.optString("body_ar").isEmpty()) data.put("body_ar", n?.body ?: "")
        if (data.optString("body_en").isEmpty()) data.put("body_en", n?.body ?: "")
        if (data.optString("url").isEmpty()) data.put("url", "#/home")
        if (data.optString("id").isEmpty()) {
            data.put("id", message.messageId ?: System.currentTimeMillis().toString())
        }
        Push.show(this, data)
    }
}
