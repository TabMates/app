package de.tabmates.features.tabgroup.presentation.navigation.grouppeople

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.tabmates.core.designsystem.buttons.TabMatesButton
import de.tabmates.core.designsystem.buttons.TabMatesButtonStyle
import de.tabmates.core.designsystem.spacer.HorizontalSpacer
import de.tabmates.core.designsystem.spacer.VerticalSpacer
import de.tabmates.core.presentation.share.LinkShareResult
import de.tabmates.core.presentation.share.rememberLinkSharer
import de.tabmates.core.presentation.util.ObserveAsEvents
import de.tabmates.features.tabgroup.presentation.components.AddPlaceholderButton
import de.tabmates.features.tabgroup.presentation.components.NewPlaceholderRow
import de.tabmates.features.tabgroup.presentation.components.PersonRow
import de.tabmates.features.tabgroup.presentation.navigation.groupdetail.buildInviteUrl
import de.tabmates.features.tabgroup.presentation.navigation.groupdetail.shortInviteUrl
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import tabmatesapp.features.tabgroup.presentation.generated.resources.Res
import tabmatesapp.features.tabgroup.presentation.generated.resources.activity_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_add_placeholders
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_placeholders_caption
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_cd
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_balance_warning
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_cancel
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_confirm
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_message
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_message_placeholder
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_remove_dialog_title
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_section_members
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_people_section_placeholders
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_copied
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_copy
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_link_title
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_rotate_cd
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_share
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_owner_badge
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_pending_badge
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_pending_not_claimed
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_close
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_content_copy
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_link
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_refresh

private val ContentMaxWidth = 600.dp

@Composable
fun GroupPeopleRoot(
    groupId: String,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: GroupPeopleViewModel =
        koinViewModel(
            key = groupId,
            parameters = { parametersOf(groupId) },
        ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is GroupPeopleEvent.Error -> {
                snackbarHostState.showSnackbar(event.message.asStringAsync())
            }
        }
    }
    GroupPeopleScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun GroupPeopleScreen(
    state: GroupPeopleState,
    onAction: (GroupPeopleAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val scrollState = rememberScrollState()
    // Keeps the input and its hint clear of the keyboard. maxValue is a key on purpose: the shell
    // ime-pads itself (see App.kt), so opening the keyboard shrinks this viewport and grows the
    // scroll range a frame *after* the row appears — without re-running on that, the first scroll
    // lands short and the hint stays hidden. Each added name grows it again for the same reason.
    LaunchedEffect(state.isAddRowVisible, state.placeholders.size, scrollState.maxValue) {
        if (state.isAddRowVisible) scrollState.animateScrollTo(scrollState.maxValue)
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PeopleSection(
            title = stringResource(Res.string.group_people_section_members),
            count = state.members.size,
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
        ) {
            state.members.forEach { person ->
                PersonRow(
                    name = person.displayName(),
                    initials = person.initials,
                    colorSeed = person.id,
                    badge = person.badge?.label(),
                    trailing = removeAction(person, onAction),
                )
            }
        }
        PeopleSection(
            title = stringResource(Res.string.group_people_section_placeholders),
            count = state.placeholders.size,
            caption = stringResource(Res.string.group_people_placeholders_caption),
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
        ) {
            state.placeholders.forEach { person ->
                PersonRow(
                    name = person.name,
                    initials = person.initials,
                    colorSeed = person.id,
                    badge = person.badge?.label(),
                    supporting = stringResource(Res.string.groups_detail_pending_not_claimed),
                    trailing = removeAction(person, onAction),
                )
            }
            if (state.isAddRowVisible) {
                NewPlaceholderRow(
                    textState = state.newNameTextState,
                    onSubmit = { onAction(GroupPeopleAction.SubmitName) },
                    onCancel = { onAction(GroupPeopleAction.CancelAdd) },
                )
            } else {
                AddPlaceholderButton(
                    label = stringResource(Res.string.group_people_add_placeholders),
                    onClick = { onAction(GroupPeopleAction.AddPlaceholderClick) },
                )
            }
        }
        if (state.inviteToken.isNotBlank()) {
            InviteLinkCard(
                inviteToken = state.inviteToken,
                snackbarHostState = snackbarHostState,
                onRotate = { onAction(GroupPeopleAction.RotateInvite) },
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
            )
        }
        VerticalSpacer(8.dp)
    }
    val target = state.removeTarget
    if (target != null) {
        RemoveDialog(
            target = target,
            isRemoving = state.isRemoving,
            onConfirm = { onAction(GroupPeopleAction.ConfirmRemove) },
            onDismiss = { onAction(GroupPeopleAction.DismissRemove) },
        )
    }
}

/** Null for the rows that offer no action, which is what leaves [PersonRow]'s trailing slot empty. */
@Composable
private fun removeAction(
    person: GroupPerson,
    onAction: (GroupPeopleAction) -> Unit,
): (@Composable () -> Unit)? {
    if (!person.canRemove) return null
    val contentDescription = stringResource(Res.string.group_people_remove_cd, person.name)
    return {
        IconButton(onClick = { onAction(GroupPeopleAction.RemoveClick(person.id)) }) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_close),
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RemoveDialog(
    target: RemoveTarget,
    isRemoving: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    // A placeholder has no access to lose, so it gets the shorter sentence.
    val consequence =
        if (target.isPlaceholder) {
            stringResource(Res.string.group_people_remove_dialog_message_placeholder, target.name)
        } else {
            stringResource(Res.string.group_people_remove_dialog_message, target.name)
        }
    // The balance never blocks the removal, it only makes sure it is not a surprise.
    val message =
        if (target.outstanding == null) {
            consequence
        } else {
            val warning =
                stringResource(
                    Res.string.group_people_remove_dialog_balance_warning,
                    target.name,
                    target.outstanding,
                )
            "$warning\n\n$consequence"
        }
    AlertDialog(
        // Sealed while the request is in flight: closing it clears removeTarget but does nothing to
        // the call already on its way, so a tap outside — or on Cancel — would read as a cancel that
        // never happened.
        onDismissRequest = { if (!isRemoving) onDismiss() },
        title = { Text(stringResource(Res.string.group_people_remove_dialog_title, target.name)) },
        text = { Text(message) },
        confirmButton = {
            TabMatesButton(
                text = stringResource(Res.string.group_people_remove_dialog_confirm),
                onClick = onConfirm,
                style = TabMatesButtonStyle.DestructiveText,
                enabled = !isRemoving,
            )
        },
        dismissButton = {
            TabMatesButton(
                text = stringResource(Res.string.group_people_remove_dialog_cancel),
                onClick = onDismiss,
                style = TabMatesButtonStyle.Text,
                enabled = !isRemoving,
            )
        },
    )
}

@Composable
private fun PeopleSection(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    caption: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "$title · $count",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        content()
    }
}

@Composable
private fun InviteLinkCard(
    inviteToken: String,
    snackbarHostState: SnackbarHostState,
    onRotate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val linkSharer = rememberLinkSharer()
    val inviteUrl = remember(inviteToken) { buildInviteUrl(inviteToken) }
    val copiedMessage = stringResource(Res.string.groups_detail_invite_copied)
    val scope = rememberCoroutineScope()
    // share() falls back to the clipboard on platforms without a share sheet, so both paths can
    // report a copy.
    val announce: (LinkShareResult) -> Unit = { result ->
        if (result == LinkShareResult.Copied) {
            scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
        }
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_link),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                HorizontalSpacer(8.dp)
                Text(
                    text = stringResource(Res.string.groups_detail_invite_link_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRotate) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_refresh),
                        contentDescription = stringResource(Res.string.groups_detail_invite_rotate_cd),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            VerticalSpacer(8.dp)
            Text(
                text = shortInviteUrl(inviteToken),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VerticalSpacer(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabMatesButton(
                    text = stringResource(Res.string.groups_detail_invite_copy),
                    onClick = { announce(linkSharer.copy(inviteUrl)) },
                    leadingIcon = {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_content_copy),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                TabMatesButton(
                    text = stringResource(Res.string.groups_detail_invite_share),
                    onClick = { announce(linkSharer.share(inviteUrl)) },
                    style = TabMatesButtonStyle.Secondary,
                )
            }
        }
    }
}

@Composable
private fun GroupPerson.displayName(): String =
    if (isCurrentUser) stringResource(Res.string.activity_you) else name

@Composable
private fun PersonBadge.label(): String =
    when (this) {
        PersonBadge.OWNER -> stringResource(Res.string.groups_detail_owner_badge)
        PersonBadge.PENDING -> stringResource(Res.string.groups_detail_pending_badge)
    }
