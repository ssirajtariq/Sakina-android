package com.sakina.app.friend

import com.google.firebase.messaging.FirebaseMessagingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives FCM pushes. The actual notification is displayed by the system when the
 * message contains a "notification" payload (sent by the Cloud Function). This service
 * exists to refresh the token when it changes.
 */
class FriendMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { FriendRepository(applicationContext).refreshPushToken() }
        }
    }
}
