package app.takes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.takes.core.Project

@Composable
internal fun RemoteEditorDialog(
    server: RemoteEditorServer,
    store: ProjectStore,
    project: Project,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (server.peer == null && server.running) server.stop()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_server_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val peer = server.peer
                when {
                    peer != null -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Lan, null, tint = Color(0xFF34C759))
                            Text(stringResource(R.string.ai_server_connected_to, peer), fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { server.stop(); onDismiss() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.ai_server_disconnect))
                        }
                    }
                    server.running -> {
                        if (server.address.isEmpty()) {
                            Text(stringResource(R.string.ai_server_starting))
                        } else {
                            SelectionContainer {
                                Text(
                                    "${server.address}/get-api-doc",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                )
                            }
                            Button(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Takes AI Server", server.instructions))
                                    copied = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy, null)
                                Spacer(Modifier.padding(horizontal = 4.dp))
                                Text(stringResource(if (copied) R.string.ai_server_copied else R.string.ai_server_copy))
                            }
                            Text(
                                stringResource(R.string.ai_server_instructions_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA0A4AB),
                            )
                            TextButton(onClick = { showDetails = !showDetails }) {
                                Text(stringResource(R.string.ai_server_details))
                            }
                            if (showDetails) {
                                SelectionContainer {
                                    Text(server.pin, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = { server.stop() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.ai_server_stop), color = Color(0xFFFF453A))
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.ai_server_intro, project.title))
                        Button(
                            onClick = { copied = false; server.start(store, project) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.ai_server_enable))
                        }
                    }
                }
                server.error?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, color = Color(0xFFFF9F0A), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_done)) }
        },
    )

    val pendingPeer = server.pending
    if (pendingPeer != null) {
        AlertDialog(
            onDismissRequest = { server.approve(false) },
            title = { Text(stringResource(R.string.ai_server_allow_title)) },
            text = { Text(stringResource(R.string.ai_server_allow_message, pendingPeer, project.title)) },
            confirmButton = {
                TextButton(onClick = { server.approve(true); onDismiss() }) {
                    Text(stringResource(R.string.ai_server_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { server.approve(false) }) {
                    Text(stringResource(R.string.ai_server_decline))
                }
            },
        )
    }
}
