package com.sakina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sakina.app.data.Prayer
import com.sakina.app.friend.FriendState

@Composable
fun FriendScreen(
    state: SakinaUiState,
    onCreateCode: () -> Unit,
    onJoinCode: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val friend = state.friend
    var codeInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("Friend", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            "Pair with one friend using a short code. You'll see each other's progress today. No account or sign-up needed.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!friend.configured) {
            InfoCard(
                title = "Setup needed (one-time)",
                body = "Friend connection needs Firebase to be configured for this app (so progress can sync between phones).\n\n" +
                    "To enable it:\n" +
                    "1. Create a Firebase project and add an Android app with package: com.sakina.app\n" +
                    "2. Download google-services.json into sakina-android/app/\n" +
                    "3. Enable Anonymous Authentication and Firestore\n" +
                    "4. (For push notifications) enable Cloud Messaging + deploy the included Cloud Function\n\n" +
                    "Until then, everything else works offline (checklist, times, reminders)."
            )
        } else if (friend.loading) {
            InfoCard(title = "Connecting…", body = "Setting up your connection.")
        } else if (friend.pairId == null) {
            Section("Connect with a friend") {
                Text("Ask your friend for their code, or create one to share.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase() },
                    label = { Text("Friend's code") },
                    placeholder = { Text("e.g. K7P2QX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { if (codeInput.isNotBlank()) onJoinCode(codeInput) }) { Text("Join with code") }
                    OutlinedButton(onClick = onCreateCode) { Text("Create my code") }
                }
            }
        } else {
            val friendName = friend.friendName?.ifBlank { "Your friend" } ?: "Waiting for friend"
            Section("Connected") {
                if (friend.code != null && friend.friendUid == null) {
                    Text("Share this code with your friend:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(friend.code, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Waiting for them to join. A connection links exactly two people.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("You're connected with", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(friendName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            Section("Their progress today") {
                if (friend.friendUid == null) {
                    Text("Progress will appear here once your friend joins.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val count = friend.friendPrayersToday.size
                    Text("$count of 5 prayers completed", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Prayer.entries.forEach { p ->
                        val done = friend.friendPrayersToday.contains(p)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${p.displayName}  (${p.arabicName})", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (done) "Prayed" else "Not yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Updates when you're both online. Check-offs sync when back online.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
            Text("Disconnecting stops sharing for both of you.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        state.friendActionMessage?.let {
            InfoCard(title = "Status", body = it)
        }
        friend.error?.let {
            InfoCard(title = "Note", body = it)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
