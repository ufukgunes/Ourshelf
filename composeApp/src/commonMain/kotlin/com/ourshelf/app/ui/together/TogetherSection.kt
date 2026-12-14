package com.ourshelf.app.ui.together

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ourshelf.app.data.cloud.SharedShelf
import com.ourshelf.app.resources.Res
import com.ourshelf.app.resources.action_cancel
import com.ourshelf.app.resources.action_create
import com.ourshelf.app.resources.search_retry
import com.ourshelf.app.resources.shelf_emoji_label
import com.ourshelf.app.resources.shelf_name_hint
import com.ourshelf.app.resources.shelf_name_label
import com.ourshelf.app.resources.together_create
import com.ourshelf.app.resources.together_early_access
import com.ourshelf.app.resources.together_error_invite
import com.ourshelf.app.resources.together_error_network
import com.ourshelf.app.resources.together_error_plus
import com.ourshelf.app.resources.together_intro
import com.ourshelf.app.resources.together_join
import com.ourshelf.app.resources.together_join_action
import com.ourshelf.app.resources.together_join_code
import com.ourshelf.app.resources.together_load_failed
import com.ourshelf.app.resources.together_members
import com.ourshelf.app.resources.together_title
import com.ourshelf.app.resources.together_your_name
import com.ourshelf.app.resources.together_your_name_hint
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Lounge'daki "Bizim raflar" bölümü. Paylaşılan raf yoksa tanıtım kartı, varsa rafların listesi gösterilir.
 */
@Composable
fun TogetherSection(
    state: TogetherUiState,
    onOpenShelf: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.available) return
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(Res.string.together_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
        )
        if (state.shelves.isEmpty()) {
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(20.dp))
                    .padding(16.dp),
            ) {
                Text(stringResource(Res.string.together_intro), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(Res.string.together_early_access),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.together_create))
                }
                OutlinedButton(onClick = onJoin, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.together_join))
                }
            }
        } else {
            state.shelves.forEach { shelf -> SharedShelfRow(shelf, onClick = { onOpenShelf(shelf.id) }) }
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton(onClick = onCreate) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.together_create))
                }
                TextButton(onClick = onJoin) { Text(stringResource(Res.string.together_join)) }
            }
        }
        if (state.loadFailed) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.together_load_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.search_retry)) }
            }
        }
    }
}

@Composable
private fun SharedShelfRow(shelf: SharedShelf, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(shelf.emoji, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(shelf.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val count = pluralStringResource(Res.plurals.together_members, shelf.members.size, shelf.members.size)
            Text(
                listOf(count, shelf.members.joinToString(", ") { it.name }).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Raf kurma ve davetle katılma pencereleri. Gezinme düzeyinde bir kez yerleştirilir. */
@Composable
fun TogetherDialogs(
    state: TogetherUiState,
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String, myName: String) -> Unit,
    onJoin: (codeOrLink: String, myName: String) -> Unit,
) {
    when (val dialog = state.dialog) {
        null -> Unit
        TogetherDialog.Create -> CreateDialog(state, onDismiss, onCreate)
        is TogetherDialog.Join -> JoinDialog(state, dialog.prefill, onDismiss, onJoin)
    }
}

@Composable
private fun CreateDialog(state: TogetherUiState, onDismiss: () -> Unit, onCreate: (String, String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("🍿") }
    var myName by rememberSaveable { mutableStateOf(state.displayName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.together_create)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { if (it.length <= 8) emoji = it },
                        label = { Text(stringResource(Res.string.shelf_emoji_label)) },
                        singleLine = true,
                        modifier = Modifier.width(88.dp),
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        label = { Text(stringResource(Res.string.shelf_name_label)) },
                        placeholder = { Text(stringResource(Res.string.shelf_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                NameField(myName) { myName = it }
                ErrorText(state.error)
            }
        },
        confirmButton = {
            BusyButton(
                text = stringResource(Res.string.action_create),
                busy = state.busy,
                enabled = name.isNotBlank() && myName.isNotBlank(),
                onClick = { onCreate(name, emoji, myName) },
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun JoinDialog(state: TogetherUiState, prefill: String, onDismiss: () -> Unit, onJoin: (String, String) -> Unit) {
    var code by rememberSaveable(prefill) { mutableStateOf(prefill) }
    var myName by rememberSaveable { mutableStateOf(state.displayName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.together_join)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 300) code = it },
                    label = { Text(stringResource(Res.string.together_join_code)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                NameField(myName) { myName = it }
                ErrorText(state.error)
            }
        },
        confirmButton = {
            BusyButton(
                text = stringResource(Res.string.together_join_action),
                busy = state.busy,
                enabled = code.isNotBlank() && myName.isNotBlank(),
                onClick = { onJoin(code, myName) },
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun NameField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 40) onChange(it) },
        label = { Text(stringResource(Res.string.together_your_name)) },
        supportingText = { Text(stringResource(Res.string.together_your_name_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorText(error: TogetherError?) {
    val res = when (error) {
        null -> return
        TogetherError.NETWORK -> Res.string.together_error_network
        TogetherError.INVALID_INVITE -> Res.string.together_error_invite
        TogetherError.NEEDS_PLUS -> Res.string.together_error_plus
    }
    Text(stringResource(res), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun BusyButton(text: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled && !busy) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text)
    }
}
