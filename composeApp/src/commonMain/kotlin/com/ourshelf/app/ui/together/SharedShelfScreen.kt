package com.ourshelf.app.ui.together

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ourshelf.app.Secrets
import com.ourshelf.app.core.Platform
import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.data.cloud.ActivityEvent
import com.ourshelf.app.data.cloud.ActivityType
import com.ourshelf.app.data.cloud.SharedItem
import com.ourshelf.app.data.cloud.SharedMember
import com.ourshelf.app.data.cloud.SharedShelfRepository
import com.ourshelf.app.resources.Res
import com.ourshelf.app.resources.action_back
import com.ourshelf.app.resources.action_cancel
import com.ourshelf.app.resources.action_delete
import com.ourshelf.app.resources.activity_added
import com.ourshelf.app.resources.activity_completed
import com.ourshelf.app.resources.activity_created
import com.ourshelf.app.resources.activity_joined
import com.ourshelf.app.resources.activity_left
import com.ourshelf.app.resources.activity_removed
import com.ourshelf.app.resources.roulette_title
import com.ourshelf.app.resources.search_added
import com.ourshelf.app.resources.shared_activity
import com.ourshelf.app.resources.shared_add
import com.ourshelf.app.resources.shared_add_empty
import com.ourshelf.app.resources.shared_add_hint
import com.ourshelf.app.resources.shared_add_library
import com.ourshelf.app.resources.shared_add_results
import com.ourshelf.app.resources.shared_add_title
import com.ourshelf.app.resources.shared_added_by
import com.ourshelf.app.resources.shared_delete
import com.ourshelf.app.resources.shared_delete_confirm
import com.ourshelf.app.resources.shared_done_by
import com.ourshelf.app.resources.shared_empty_body
import com.ourshelf.app.resources.shared_empty_title
import com.ourshelf.app.resources.shared_everyone_wants
import com.ourshelf.app.resources.shared_finished
import com.ourshelf.app.resources.shared_gone
import com.ourshelf.app.resources.shared_invite
import com.ourshelf.app.resources.shared_invite_body
import com.ourshelf.app.resources.shared_invite_failed
import com.ourshelf.app.resources.shared_invite_message
import com.ourshelf.app.resources.shared_invite_share
import com.ourshelf.app.resources.shared_invite_title
import com.ourshelf.app.resources.shared_leave
import com.ourshelf.app.resources.shared_leave_confirm
import com.ourshelf.app.resources.shared_mark_done
import com.ourshelf.app.resources.shared_match
import com.ourshelf.app.resources.shared_more
import com.ourshelf.app.resources.shared_offline
import com.ourshelf.app.resources.shared_to_vote
import com.ourshelf.app.resources.shared_up_for_vote
import com.ourshelf.app.resources.shared_vote_in
import com.ourshelf.app.resources.shared_votes
import com.ourshelf.app.resources.shared_you
import com.ourshelf.app.resources.shelf_remove_item
import com.ourshelf.app.ui.components.Poster
import com.ourshelf.app.ui.components.formatLength
import com.ourshelf.app.ui.components.labelRes
import com.ourshelf.app.ui.share.rememberTextSharer
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class SharedShelfActions(
    val onBack: () -> Unit = {},
    val onMatch: () -> Unit = {},
    val onRoulette: () -> Unit = {},
    val onVote: (SharedItem, Boolean?) -> Unit = { _, _ -> },
    val onComplete: (SharedItem) -> Unit = {},
    val onRemove: (SharedItem) -> Unit = {},
    val onShowInvite: () -> Unit = {},
    val onHideInvite: () -> Unit = {},
    val onShareInvite: (message: String) -> Unit = {},
    val onAddQueryChange: (String) -> Unit = {},
    val onAdd: (MediaSearchResult) -> Unit = {},
    val onLeave: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

@Composable
fun SharedShelfRoute(
    onBack: () -> Unit,
    onMatch: (shelfId: String) -> Unit,
    onRoulette: (shelfId: String) -> Unit,
    viewModel: SharedShelfViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sharer = rememberTextSharer()

    // Yalnızca ekran görünürken sunucu yoklanır.
    LifecycleResumeEffect(viewModel) {
        viewModel.startPolling()
        onPauseOrDispose { viewModel.stopPolling() }
    }
    LaunchedEffect(viewModel) { viewModel.closedFlow.collect { onBack() } }

    SharedShelfScreen(
        state = state,
        actions = SharedShelfActions(
            onBack = onBack,
            onMatch = { onMatch(viewModel.shelfId) },
            onRoulette = { onRoulette(viewModel.shelfId) },
            onVote = viewModel::vote,
            onComplete = viewModel::complete,
            onRemove = viewModel::remove,
            onShowInvite = viewModel::showInvite,
            onHideInvite = viewModel::hideInvite,
            onShareInvite = sharer::share,
            onAddQueryChange = viewModel::onAddQueryChange,
            onAdd = viewModel::add,
            onLeave = viewModel::leave,
            onDelete = viewModel::deleteShelf,
        ),
    )
}

@Composable
fun SharedShelfScreen(state: SharedShelfUiState, actions: SharedShelfActions) {
    val shelf = state.shelf
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        shelf?.let { "${it.emoji}  ${it.name}" }.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
                    }
                },
                actions = {
                    if (shelf != null && !state.gone) {
                        IconButton(onClick = actions.onShowInvite) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = stringResource(Res.string.shared_invite))
                        }
                        IconButton(onClick = actions.onRoulette) {
                            Icon(Icons.Filled.Casino, contentDescription = stringResource(Res.string.roulette_title))
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.shared_more))
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(if (state.isOwner) Res.string.shared_delete else Res.string.shared_leave),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        confirmExit = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.gone -> CenterMessage(stringResource(Res.string.shared_gone), Modifier.padding(padding))
            state.isLoading || shelf == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                if (state.offline) Text(stringResource(Res.string.shared_offline)) else CircularProgressIndicator()
            }
            else -> ShelfContent(state, shelf.members, padding, actions, onAdd = { showAdd = true })
        }
    }

    if (showAdd) {
        AddSheet(state, actions, onDismiss = { showAdd = false })
    }
    if (state.invite != InviteState.Hidden && shelf != null) {
        InviteSheet(shelfName = shelf.name, invite = state.invite, actions = actions)
    }
    if (confirmExit && shelf != null) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = {
                Text(
                    stringResource(
                        if (state.isOwner) Res.string.shared_delete_confirm else Res.string.shared_leave_confirm,
                        shelf.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    if (state.isOwner) actions.onDelete() else actions.onLeave()
                }) {
                    Text(
                        stringResource(if (state.isOwner) Res.string.action_delete else Res.string.shared_leave),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text(stringResource(Res.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ShelfContent(
    state: SharedShelfUiState,
    members: List<SharedMember>,
    padding: PaddingValues,
    actions: SharedShelfActions,
    onAdd: () -> Unit,
) {
    val sections = state.sections
    val memberNames = remember(members) { members.associate { it.uid to it.name } }
    LazyColumn(
        contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (state.offline) {
            item(key = "offline") {
                Text(
                    stringResource(Res.string.shared_offline),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }
        item(key = "members") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(members, key = { it.uid }) { member -> MemberChip(member, isMe = member.uid == state.myUid) }
            }
        }
        item(key = "actions") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = actions.onMatch, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    val undecided = state.undecidedCount
                    Text(
                        if (undecided > 0) pluralStringResource(Res.plurals.shared_to_vote, undecided, undecided)
                        else stringResource(Res.string.shared_match),
                        maxLines = 1,
                    )
                }
                FilledTonalButton(onClick = onAdd, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.shared_add))
                }
            }
        }
        if (state.items.isEmpty()) {
            item(key = "empty") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🛋️", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(Res.string.shared_empty_title), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(Res.string.shared_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        section(title = { stringResource(Res.string.shared_everyone_wants) }, key = "matches", items = sections.matches) { item ->
            SharedItemRow(item, state, memberNames, highlighted = true, done = false, actions = actions)
        }
        section(title = { stringResource(Res.string.shared_up_for_vote) }, key = "open", items = sections.open) { item ->
            SharedItemRow(item, state, memberNames, highlighted = false, done = false, actions = actions)
        }
        section(title = { stringResource(Res.string.shared_finished) }, key = "done", items = sections.done) { item ->
            SharedItemRow(item, state, memberNames, highlighted = false, done = true, actions = actions)
        }
        if (state.activity.isNotEmpty()) {
            item(key = "activity-header") { SectionTitle(stringResource(Res.string.shared_activity)) }
            items(state.activity, key = { "activity-${it.id}" }) { event -> ActivityRow(event) }
        }
    }
}

/** Başlığı ve satırlarıyla bir bölüm; liste boşsa hiçbir şey eklenmez. */
private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: @Composable () -> String,
    key: String,
    items: List<SharedItem>,
    row: @Composable (SharedItem) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "$key-header") { SectionTitle(title()) }
    items(items, key = { "$key-${it.id}" }) { row(it) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun MemberChip(member: SharedMember, isMe: Boolean) {
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                member.name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (isMe) "${member.name} (${stringResource(Res.string.shared_you)})" else member.name,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun SharedItemRow(
    item: SharedItem,
    state: SharedShelfUiState,
    memberNames: Map<String, String>,
    highlighted: Boolean,
    done: Boolean,
    actions: SharedShelfActions,
) {
    var menu by remember { mutableStateOf(false) }
    val iAmIn = state.myUid in item.votes
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(16.dp),
            )
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(
            title = item.title,
            type = item.mediaType,
            model = item.posterUrl,
            modifier = Modifier.width(52.dp),
            cornerRadius = 6.dp,
            showFallbackTitle = false,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    stringResource(item.mediaType.labelRes),
                    item.lengthValue?.let { formatLength(item.mediaType, it) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val finishers = item.completedBy.keys.mapNotNull { memberNames[it] }
            Text(
                if (finishers.isNotEmpty()) stringResource(Res.string.shared_done_by, finishers.joinToString(", "))
                else stringResource(Res.string.shared_added_by, item.addedByName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (done) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else {
            FilterChip(
                selected = iAmIn,
                onClick = { actions.onVote(item, if (iAmIn) null else true) },
                label = { Text(stringResource(Res.string.shared_votes, item.votes.size, state.memberUids.size)) },
                leadingIcon = {
                    Icon(
                        Icons.Filled.ThumbUp,
                        contentDescription = stringResource(Res.string.shared_vote_in),
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.shared_more))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (!done) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.shared_mark_done)) },
                        onClick = {
                            menu = false
                            actions.onComplete(item)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.shelf_remove_item)) },
                    onClick = {
                        menu = false
                        actions.onRemove(item)
                    },
                )
            }
        }
    }
}

@Composable
private fun ActivityRow(event: ActivityEvent) {
    val title = event.itemTitle.orEmpty()
    val text = when (event.type) {
        ActivityType.CREATED -> stringResource(Res.string.activity_created, event.actorName)
        ActivityType.JOINED -> stringResource(Res.string.activity_joined, event.actorName)
        ActivityType.ADDED -> stringResource(Res.string.activity_added, event.actorName, title)
        ActivityType.REMOVED -> stringResource(Res.string.activity_removed, event.actorName, title)
        ActivityType.COMPLETED -> stringResource(Res.string.activity_completed, event.actorName, title)
        ActivityType.LEFT -> stringResource(Res.string.activity_left, event.actorName)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        event.at?.let {
            Text(
                Platform.formatDate(it),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InviteSheet(shelfName: String, invite: InviteState, actions: SharedShelfActions) {
    ModalBottomSheet(onDismissRequest = actions.onHideInvite) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(Res.string.shared_invite_title, shelfName),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            when (invite) {
                InviteState.Hidden -> Unit
                InviteState.Loading -> CircularProgressIndicator(Modifier.padding(24.dp))
                InviteState.Failed -> Text(
                    stringResource(Res.string.shared_invite_failed),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                is InviteState.Ready -> {
                    val link = SharedShelfRepository.inviteLink(invite.token, Secrets.FIREBASE_PROJECT_ID)
                    val message = stringResource(Res.string.shared_invite_message, shelfName, link, invite.token)
                    Text(
                        stringResource(Res.string.shared_invite_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    SelectionContainer {
                        Text(
                            invite.token,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                                .padding(14.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { actions.onShareInvite(message) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.shared_invite_share))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSheet(state: SharedShelfUiState, actions: SharedShelfActions, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = {
            actions.onAddQueryChange("")
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(stringResource(Res.string.shared_add_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.addQuery,
                onValueChange = actions.onAddQueryChange,
                placeholder = { Text(stringResource(Res.string.shared_add_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(
                        if (state.addQuery.trim().length < 2) Res.string.shared_add_library else Res.string.shared_add_results,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (state.addLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().height(420.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (state.addResults.isEmpty() && !state.addLoading) {
                item {
                    Text(
                        stringResource(Res.string.shared_add_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            items(state.addResults, key = { it.externalId }) { result ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Poster(
                        title = result.title,
                        type = result.mediaType,
                        model = result.posterUrl,
                        modifier = Modifier.width(44.dp),
                        cornerRadius = 6.dp,
                        showFallbackTitle = false,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(result.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(stringResource(result.mediaType.labelRes), result.subtitle).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (result.externalId in state.onShelf) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = stringResource(Res.string.search_added),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        IconButton(onClick = { actions.onAdd(result) }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.shared_add))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(text: String, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
