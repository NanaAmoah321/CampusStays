package com.campusstays.app.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.ConnectStatus
import com.campusstays.app.data.ConnectionState
import com.campusstays.app.ui.AppViewModel
import kotlinx.coroutines.delay

/**
 * The connect area at the bottom of a roommate match card.
 * Shows "Send connect request", "Request sent", Accept/Decline, or the unlocked phone number.
 */
@Composable
fun ConnectActions(vm: AppViewModel, otherUid: String) {
    val states by vm.connectionStates.collectAsStateWithLifecycle()
    val sending by vm.sendingTo.collectAsStateWithLifecycle()

    when (val state = states[otherUid] ?: ConnectionState.None) {
        ConnectionState.None -> Button(
            onClick = { vm.sendConnectRequest(otherUid) },
            enabled = otherUid !in sending,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Send connect request")
        }

        // Pending and declined look the same to the sender, so a decline is never revealed in the app.
        ConnectionState.RequestSent -> OutlinedButton(
            onClick = {},
            enabled = false,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Request sent") }

        is ConnectionState.Incoming -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val declinedEarlier = state.request.status == ConnectStatus.DECLINED
            Text(
                if (declinedEarlier) "You declined this student's request earlier. You can still connect."
                else "This student wants to connect with you.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.respondToRequest(state.request, accept = true) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(if (declinedEarlier) "Connect" else "Accept") }
                if (!declinedEarlier) OutlinedButton(
                    onClick = { vm.respondToRequest(state.request, accept = false) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text("Decline") }
            }
        }

        ConnectionState.Connected -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ConnectedPill()
            ContactReveal(vm, otherUid)
        }
    }
}

/** Small "Connected" label. */
@Composable
fun ConnectedPill() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Connected", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * Loads and shows the other student's phone number with a Call button.
 * Only works once an accepted request exists, because the security rules block it otherwise.
 */
@Composable
fun ContactReveal(vm: AppViewModel, otherUid: String) {
    val context = LocalContext.current
    // null = still loading or unavailable, "" = no number saved, otherwise the number.
    var phone by remember(otherUid) { mutableStateOf<String?>(null) }
    var failed by remember(otherUid) { mutableStateOf(false) }

    LaunchedEffect(otherUid) {
        // Retry a few times: right after tapping Accept, the server may not have recorded it yet.
        repeat(4) { attempt ->
            val result = vm.loadContactPhone(otherUid)
            if (result != null) {
                phone = result
                return@LaunchedEffect
            }
            if (attempt < 3) delay(1_500L)
        }
        failed = true
    }

    val number = phone
    when {
        number == null && !failed -> Text(
            "Loading contact details…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        number == null -> Text(
            "Couldn’t load contact details. Check your connection and reopen this screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        number.isEmpty() -> Text(
            "This student hasn’t added a phone number yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Phone", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(number, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
                },
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Call")
            }
        }
    }
}

/**
 * Button that opens the Requests screen, with the number of pending requests.
 * Also shows any connect error message as a Toast.
 */
@Composable
fun ConnectionsShortcut(vm: AppViewModel, onOpenRequests: () -> Unit, modifier: Modifier = Modifier) {
    val pendingCount by vm.pendingRequestCount.collectAsStateWithLifecycle()
    ConnectMessages(vm)
    OutlinedButton(
        onClick = onOpenRequests,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text("Connect requests & connections")
        if (pendingCount > 0) {
            Spacer(Modifier.width(8.dp))
            Badge { Text(pendingCount.toString()) }
        }
    }
}

/** Shows connect errors (for example, no internet) as a short Toast. */
@Composable
fun ConnectMessages(vm: AppViewModel) {
    val context = LocalContext.current
    val message by vm.connectMessage.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.clearConnectMessage()
        }
    }
}
