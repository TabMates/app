package de.tabmates.features.tabgroup.presentation.navigation.groupoverview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import de.tabmates.core.designsystem.buttons.TabMatesButton
import de.tabmates.core.designsystem.buttons.TabMatesButtonStyle
import de.tabmates.core.designsystem.shape.ReceiptShape
import de.tabmates.core.designsystem.spacer.HorizontalSpacer
import de.tabmates.core.designsystem.spacer.VerticalSpacer
import de.tabmates.core.designsystem.theme.extended
import de.tabmates.core.presentation.format.AmountSign
import de.tabmates.core.presentation.share.LinkShareResult
import de.tabmates.core.presentation.share.rememberLinkSharer
import de.tabmates.features.tabgroup.domain.balance.SimplifiedDebt
import de.tabmates.features.tabgroup.domain.balance.UserBalanceCalculator
import de.tabmates.features.tabgroup.domain.currency.CurrencyConverter
import de.tabmates.features.tabgroup.domain.models.Currency
import de.tabmates.features.tabgroup.domain.models.GroupBalance
import de.tabmates.features.tabgroup.domain.models.GroupParticipant
import de.tabmates.features.tabgroup.domain.models.TabEntry
import de.tabmates.features.tabgroup.presentation.components.GroupAvatar
import de.tabmates.features.tabgroup.presentation.components.SyncStatusChip
import de.tabmates.features.tabgroup.presentation.navigation.activity.ActivitySection
import de.tabmates.features.tabgroup.presentation.navigation.activity.LoadMoreOnApproachingEnd
import de.tabmates.features.tabgroup.presentation.navigation.activity.activityFeed
import de.tabmates.features.tabgroup.presentation.navigation.addentry.rememberMonthAbbreviations
import de.tabmates.features.tabgroup.presentation.navigation.groupdetail.buildInviteUrl
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import tabmatesapp.features.tabgroup.presentation.generated.resources.Res
import tabmatesapp.features.tabgroup.presentation.generated.resources.expense_detail_removed_member
import tabmatesapp.features.tabgroup.presentation.generated.resources.group_settings_open_cd
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_across_people
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_add_entry
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_back_cd
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_debt_gets_from
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_debt_gets_from_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_debt_pays_to
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_debt_pays_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_empty_expenses
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_gets_back
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_invite_copied
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_owes
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_paid_by
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_paid_by_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_received_by
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_received_by_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_no_balance
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_not_involved
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_you_borrowed
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_you_lent
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_you_owe
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_row_you_receive
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_settlement_paid_other
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_settlement_paid_you
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_settlement_you_paid
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_tab_balances
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_tab_history
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_tab_transactions
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_total_spent
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_you_owe
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_detail_youre_owed
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_expense_count
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_expense_count_singular
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_member_count_singular
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_members_count
import tabmatesapp.features.tabgroup.presentation.generated.resources.groups_status_settled
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_arrow_back
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_chevron_right
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_person_add
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_redeem
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_restaurant
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_settings
import tabmatesapp.features.tabgroup.presentation.generated.resources.ic_swap_horiz
import tabmatesapp.features.tabgroup.presentation.generated.resources.member_label_former
import tabmatesapp.features.tabgroup.presentation.generated.resources.settle_up_action
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DetailTab { TRANSACTIONS, HISTORY, BALANCES }

/** Bottom space reserved so the last row can scroll clear of the host "Add Entry" FAB. */
private val FabBottomClearance = 96.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroupDetailPane(
    item: GroupOverviewItem,
    currentUserId: String,
    members: List<GroupParticipant>,
    formerMemberIds: Set<String>,
    participantsById: Map<String, GroupParticipant>,
    entries: List<TabEntry>,
    memberNetBalances: Map<String, Double>,
    hasOutstandingDebts: Boolean,
    debts: List<SimplifiedDebt>,
    currencyByCode: Map<String, Currency>,
    ratesByCurrency: Map<String, Double>,
    historySections: List<ActivitySection>,
    canLoadMoreHistory: Boolean,
    onLoadMoreHistory: () -> Unit,
    onBack: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onAddEntryClick: () -> Unit = {},
    onSettleUpClick: () -> Unit = {},
    onEntryClick: (String) -> Unit = {},
    onSettlementClick: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val isExpanded =
        currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(
            WIDTH_DP_MEDIUM_LOWER_BOUND,
        )
    var selectedTab by rememberSaveable(item.id) { mutableStateOf(DetailTab.TRANSACTIONS) }
    val linkSharer = rememberLinkSharer()
    val scope = rememberCoroutineScope()
    val inviteUrl = remember(item.inviteToken) { buildInviteUrl(item.inviteToken) }
    val showResultSnackbar: (LinkShareResult) -> Unit = { result ->
        if (result == LinkShareResult.Copied) {
            scope.launch {
                snackbarHostState.showSnackbar(getString(Res.string.groups_detail_invite_copied))
            }
        }
    }
    val onShareInvite: () -> Unit = {
        if (item.inviteToken.isNotBlank()) {
            showResultSnackbar(linkSharer.share(inviteUrl))
        }
    }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(headerHeightPx) {
        if (headerHeightPx > 0) {
            scrollBehavior.state.heightOffsetLimit = -headerHeightPx.toFloat()
        }
    }
    // Re-expand the header when switching tabs so a shorter tab can't leave it stranded collapsed.
    LaunchedEffect(selectedTab) { scrollBehavior.state.heightOffset = 0f }

    Column(modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) {
        TopAppBar(
            title = {
                Text(
                    text = item.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = scrollBehavior.state.collapsedFraction },
                )
            },
            windowInsets = WindowInsets(0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_arrow_back),
                        contentDescription = stringResource(Res.string.groups_detail_back_cd),
                    )
                }
            },
        )
        // Collapsing header: measured at full height, then slides up and fades as the user scrolls.
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val collapse = (-scrollBehavior.state.heightOffset).roundToInt()
                        val visibleHeight = (placeable.height - collapse).coerceIn(0, placeable.height)
                        layout(placeable.width, visibleHeight) {
                            placeable.place(0, -collapse)
                        }
                    },
        ) {
            DetailHeader(
                item = item,
                isExpanded = isExpanded,
                onInviteClick = onShareInvite,
                onSettingsClick = onSettingsClick,
                onAddEntryClick = onAddEntryClick,
                modifier =
                    Modifier
                        .onSizeChanged { headerHeightPx = it.height }
                        .graphicsLayer { alpha = 1f - scrollBehavior.state.collapsedFraction },
            )
        }
        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            DetailTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = { Text(tab.label()) },
                )
            }
        }
        when (selectedTab) {
            DetailTab.TRANSACTIONS -> {
                TransactionsTab(
                    item = item,
                    currentUserId = currentUserId,
                    participantsById = participantsById,
                    entries = entries,
                    currencyByCode = currencyByCode,
                    ratesByCurrency = ratesByCurrency,
                    onEntryClick = onEntryClick,
                    onSettlementClick = onSettlementClick,
                )
            }

            DetailTab.HISTORY -> {
                HistoryTab(
                    sections = historySections,
                    canLoadMore = canLoadMoreHistory,
                    onLoadMore = onLoadMoreHistory,
                    onEntryClick = onEntryClick,
                    onSettlementClick = onSettlementClick,
                )
            }

            DetailTab.BALANCES -> {
                BalancesTab(
                    item = item,
                    members = members,
                    formerMemberIds = formerMemberIds,
                    currentUserId = currentUserId,
                    memberNetBalances = memberNetBalances,
                    hasOutstandingDebts = hasOutstandingDebts,
                    debts = debts,
                    participantsById = participantsById,
                    onSettleUpClick = onSettleUpClick,
                )
            }
        }
    }
}

@Composable
private fun DetailHeader(
    item: GroupOverviewItem,
    isExpanded: Boolean,
    onInviteClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAddEntryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GroupAvatar(
                iconKey = item.iconKey,
                colorKey = item.colorKey,
                size = 48.dp,
                cornerRadius = 16.dp,
                iconSize = 24.dp,
            )
            HorizontalSpacer(12.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = memberCountText(item.memberCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Settings is no longer a tab on any width, so the gear is the single way in.
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_settings),
                    contentDescription = stringResource(Res.string.group_settings_open_cd),
                )
            }
            if (isExpanded) {
                HorizontalSpacer(8.dp)
                HeaderActions(
                    modifier = Modifier,
                    onInviteClick = onInviteClick,
                    onAddEntryClick = onAddEntryClick,
                )
            }
        }
        if (!isExpanded) {
            VerticalSpacer(16.dp)
            HeaderActions(
                modifier = Modifier.fillMaxWidth(),
                onInviteClick = onInviteClick,
                onAddEntryClick = onAddEntryClick,
            )
        }
    }
}

@Composable
private fun HeaderActions(
    modifier: Modifier = Modifier,
    onInviteClick: () -> Unit,
    onAddEntryClick: () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabMatesButton(
            text = stringResource(Res.string.groups_detail_invite),
            onClick = onInviteClick,
            style = TabMatesButtonStyle.Secondary,
            modifier = Modifier.weight(1f, fill = false),
            leadingIcon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_person_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        TabMatesButton(
            text = stringResource(Res.string.groups_detail_add_entry),
            onClick = onAddEntryClick,
            style = TabMatesButtonStyle.Primary,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/**
 * This group's slice of the activity log — the same rows as the account-wide Activity tab, filtered
 * to this group and without repeating its name in every subtitle.
 */
@Composable
private fun HistoryTab(
    sections: List<ActivitySection>,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    onEntryClick: (String) -> Unit,
    onSettlementClick: (String) -> Unit,
) {
    val monthLabels = rememberMonthAbbreviations()
    val listState = rememberLazyListState()
    LoadMoreOnApproachingEnd(listState, canLoadMore, onLoadMore)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding =
            PaddingValues(
                top = 8.dp,
                bottom = FabBottomClearance,
            ),
    ) {
        activityFeed(
            sections = sections,
            isLoading = false,
            monthLabels = monthLabels,
            // Every row here belongs to this group already, so the id that travels with it is moot.
            onEntryClick = { _, entryId -> onEntryClick(entryId) },
            onSettlementClick = { _, settlementId -> onSettlementClick(settlementId) },
        )
    }
}

@Composable
private fun TransactionsTab(
    item: GroupOverviewItem,
    currentUserId: String,
    participantsById: Map<String, GroupParticipant>,
    entries: List<TabEntry>,
    currencyByCode: Map<String, Currency>,
    ratesByCurrency: Map<String, Double>,
    onEntryClick: (String) -> Unit,
    onSettlementClick: (String) -> Unit,
) {
    val removedMemberName = stringResource(Res.string.expense_detail_removed_member)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = FabBottomClearance),
    ) {
        VerticalSpacer(16.dp)
        StatCardsRow(item = item, modifier = Modifier.padding(horizontal = 24.dp))
        VerticalSpacer(12.dp)
        if (entries.isEmpty()) {
            EmptyTabHint(
                text = stringResource(Res.string.groups_detail_empty_expenses),
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        } else {
            entries.forEach { entry ->
                when (entry) {
                    is TabEntry.Expense -> {
                        ExpenseRow(
                            expense = entry,
                            currentUserId = currentUserId,
                            payerName = participantsById[entry.paidByUserId]?.username ?: removedMemberName,
                            item = item,
                            currency = currencyByCode[entry.currencyCode],
                            ratesByCurrency = ratesByCurrency,
                            onClick = { onEntryClick(entry.tabEntryId) },
                        )
                    }

                    is TabEntry.Settlement -> {
                        SettlementRow(
                            settlement = entry,
                            currentUserId = currentUserId,
                            payerName = participantsById[entry.paidByUserId]?.username ?: removedMemberName,
                            recipientName =
                                participantsById[entry.receivedByUserId]?.username ?: removedMemberName,
                            item = item,
                            currency = currencyByCode[entry.currencyCode],
                            ratesByCurrency = ratesByCurrency,
                            onClick = { onSettlementClick(entry.tabEntryId) },
                        )
                    }

                    is TabEntry.Income -> {
                        IncomeRow(
                            income = entry,
                            currentUserId = currentUserId,
                            payerName = participantsById[entry.paidByUserId]?.username ?: removedMemberName,
                            item = item,
                            currency = currencyByCode[entry.currencyCode],
                            ratesByCurrency = ratesByCurrency,
                            onClick = { onEntryClick(entry.tabEntryId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseRow(
    expense: TabEntry.Expense,
    currentUserId: String,
    payerName: String,
    item: GroupOverviewItem,
    currency: Currency?,
    ratesByCurrency: Map<String, Double>,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryIcon(Res.drawable.ic_restaurant)
        HorizontalSpacer(12.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (expense.isPendingSync) {
                    HorizontalSpacer(8.dp)
                    SyncStatusChip()
                }
            }
            val amountLabel = entryAmountLabel(expense, item, currency, ratesByCurrency)
            val subtitle =
                if (expense.paidByUserId == currentUserId) {
                    stringResource(Res.string.groups_detail_paid_by_you, amountLabel)
                } else {
                    stringResource(Res.string.groups_detail_paid_by, payerName.ifEmpty { "?" }, amountLabel)
                }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalSpacer(8.dp)
        Column(horizontalAlignment = Alignment.End) {
            val involved =
                expense.paidByUserId == currentUserId ||
                    expense.splits.any { it.participantId == currentUserId }
            val net = UserBalanceCalculator.entryNet(expense, currentUserId)
            when {
                !involved -> {
                    Text(
                        text = stringResource(Res.string.groups_detail_row_not_involved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                net == 0.0 -> {
                    Text(
                        text = stringResource(Res.string.groups_detail_row_no_balance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    val netColor =
                        if (net > 0) {
                            MaterialTheme.colorScheme.extended.positive
                        } else {
                            MaterialTheme.colorScheme.extended.negative
                        }
                    Text(
                        text =
                            stringResource(
                                if (net > 0) {
                                    Res.string.groups_detail_row_you_lent
                                } else {
                                    Res.string.groups_detail_row_you_borrowed
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = netColor,
                    )
                    val sign = if (net > 0) "+" else "−"
                    Text(
                        text = "$sign${shareAmountLabel(abs(net), expense, item, currency, ratesByCurrency)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = netColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeRow(
    income: TabEntry.Income,
    currentUserId: String,
    payerName: String,
    item: GroupOverviewItem,
    currency: Currency?,
    ratesByCurrency: Map<String, Double>,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryIcon(icon = Res.drawable.ic_redeem)
        HorizontalSpacer(12.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = income.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (income.isPendingSync) {
                    HorizontalSpacer(8.dp)
                    SyncStatusChip()
                }
            }
            val amountLabel = entryAmountLabel(income, item, currency, ratesByCurrency)
            val subtitle =
                if (income.paidByUserId == currentUserId) {
                    stringResource(Res.string.groups_detail_received_by_you, amountLabel)
                } else {
                    stringResource(Res.string.groups_detail_received_by, payerName.ifEmpty { "?" }, amountLabel)
                }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalSpacer(8.dp)
        Column(horizontalAlignment = Alignment.End) {
            val involved =
                income.paidByUserId == currentUserId ||
                    income.splits.any { it.participantId == currentUserId }
            val net = UserBalanceCalculator.entryNet(income, currentUserId)
            when {
                !involved -> {
                    Text(
                        text = stringResource(Res.string.groups_detail_row_not_involved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                net == 0.0 -> {
                    Text(
                        text = stringResource(Res.string.groups_detail_row_no_balance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    val netColor =
                        if (net > 0) {
                            MaterialTheme.colorScheme.extended.positive
                        } else {
                            MaterialTheme.colorScheme.extended.negative
                        }
                    Text(
                        text =
                            stringResource(
                                if (net > 0) {
                                    Res.string.groups_detail_row_you_receive
                                } else {
                                    Res.string.groups_detail_row_you_owe
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = netColor,
                    )
                    val sign = if (net > 0) "+" else "−"
                    Text(
                        text = "$sign${shareAmountLabel(abs(net), income, item, currency, ratesByCurrency)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = netColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettlementRow(
    settlement: TabEntry.Settlement,
    currentUserId: String,
    payerName: String,
    recipientName: String,
    item: GroupOverviewItem,
    currency: Currency?,
    ratesByCurrency: Map<String, Double>,
    onClick: () -> Unit,
) {
    val extended = MaterialTheme.colorScheme.extended
    // Direction colors mirror the balance stat card: money in = positive, money out = negative,
    // settlements between other members = neutral settled.
    val subtitle: String
    val amountColor: Color
    val amountPrefix: String
    when (currentUserId) {
        settlement.paidByUserId -> {
            subtitle =
                stringResource(
                    Res.string.groups_detail_settlement_you_paid,
                    recipientName.ifEmpty { "?" },
                )
            amountColor = extended.negative
            amountPrefix = "−"
        }

        settlement.receivedByUserId -> {
            subtitle =
                stringResource(
                    Res.string.groups_detail_settlement_paid_you,
                    payerName.ifEmpty { "?" },
                )
            amountColor = extended.positive
            amountPrefix = "+"
        }

        else -> {
            subtitle =
                stringResource(
                    Res.string.groups_detail_settlement_paid_other,
                    payerName.ifEmpty { "?" },
                    recipientName.ifEmpty { "?" },
                )
            amountColor = MaterialTheme.colorScheme.onSurface
            amountPrefix = ""
        }
    }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryIcon(icon = Res.drawable.ic_swap_horiz)
        HorizontalSpacer(12.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = settlement.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (settlement.isPendingSync) {
                    HorizontalSpacer(8.dp)
                    SyncStatusChip()
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalSpacer(8.dp)
        Text(
            text = "$amountPrefix${entryAmountLabel(settlement, item, currency, ratesByCurrency)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = amountColor,
        )
    }
}

/**
 * Amount shown on a transaction row. For a foreign-currency entry, the amount actually booked
 * leads, followed by the converted amount in the group's base currency in brackets
 * (e.g. `$20.00 (≈ €18.40)`). Same-currency entries just show the single amount, and if no rate
 * is available the original amount is shown on its own. The entry's locked-in rate wins over the
 * live rate table, so displayed values match the balance math and don't drift with rate updates.
 */
@Composable
@ReadOnlyComposable
private fun entryAmountLabel(
    entry: TabEntry,
    item: GroupOverviewItem,
    currency: Currency?,
    ratesByCurrency: Map<String, Double>,
): String {
    val originalSymbol = currency?.nativeSymbol ?: entry.currencyCode
    val originalDecimals = currency?.decimalDigits ?: item.currencyDecimalDigits
    val original = formatAmount(entry.amount, originalSymbol, originalDecimals)
    if (entry.currencyCode == item.currencyCode) return original

    val converted = convertEntryAmount(entry.amount, entry, item, ratesByCurrency) ?: return original
    return "$original (≈ ${formatAmount(item, converted)})"
}

/**
 * Like [entryAmountLabel] but for an arbitrary share [amount] in the entry's currency: converted
 * into the group's base currency when they differ (no bracketed original), falling back to the
 * entry's own currency when no rate is available.
 */
@Composable
@ReadOnlyComposable
private fun shareAmountLabel(
    amount: Double,
    entry: TabEntry,
    item: GroupOverviewItem,
    currency: Currency?,
    ratesByCurrency: Map<String, Double>,
): String {
    val originalSymbol = currency?.nativeSymbol ?: entry.currencyCode
    val originalDecimals = currency?.decimalDigits ?: item.currencyDecimalDigits
    if (entry.currencyCode == item.currencyCode) return formatAmount(amount, originalSymbol, originalDecimals)
    val converted =
        convertEntryAmount(amount, entry, item, ratesByCurrency)
            ?: return formatAmount(amount, originalSymbol, originalDecimals)
    return formatAmount(item, converted)
}

/** [amount] converted into the group currency, preferring [TabEntry.exchangeRate] over live rates. */
private fun convertEntryAmount(
    amount: Double,
    entry: TabEntry,
    item: GroupOverviewItem,
    ratesByCurrency: Map<String, Double>,
): Double? =
    entry.exchangeRate?.let { amount * it }
        ?: CurrencyConverter.convert(
            amount = amount,
            from = entry.currencyCode,
            to = item.currencyCode,
            rates = ratesByCurrency,
        )

@Composable
private fun EntryIcon(
    icon: DrawableResource,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .background(containerColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vectorResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun BalancesTab(
    item: GroupOverviewItem,
    members: List<GroupParticipant>,
    formerMemberIds: Set<String>,
    currentUserId: String,
    memberNetBalances: Map<String, Double>,
    hasOutstandingDebts: Boolean,
    debts: List<SimplifiedDebt>,
    participantsById: Map<String, GroupParticipant>,
    onSettleUpClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = FabBottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VerticalSpacer(16.dp)
        BalanceHero(item = item)
        if (hasOutstandingDebts) {
            TabMatesButton(
                text = stringResource(Res.string.settle_up_action),
                onClick = onSettleUpClick,
                style = TabMatesButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val otherMembers = members.filter { it.userId != currentUserId }
        if (!hasOutstandingDebts && otherMembers.isEmpty()) {
            EmptyTabHint(text = stringResource(Res.string.groups_status_settled))
        } else {
            otherMembers.forEach { participant ->
                PerPersonRow(
                    participant = participant,
                    isFormerMember = participant.userId in formerMemberIds,
                    balance = GroupBalance.fromNet(memberNetBalances[participant.userId] ?: 0.0),
                    debtLines =
                        debts.mapNotNull { debt ->
                            debtLine(debt, participant.userId, currentUserId, participantsById, item)
                        },
                    item = item,
                    onClick = onSettleUpClick,
                )
            }
        }
    }
}

/**
 * [debt] told from [userId]'s side, or null when they are not part of it. Worded as a payment, not
 * as borrowing: after simplification the two may never have shared an expense directly.
 */
@Composable
private fun debtLine(
    debt: SimplifiedDebt,
    userId: String,
    currentUserId: String,
    participantsById: Map<String, GroupParticipant>,
    item: GroupOverviewItem,
): String? {
    val isPayer = debt.fromUserId == userId
    if (!isPayer && debt.toUserId != userId) return null
    val otherUserId = if (isPayer) debt.toUserId else debt.fromUserId
    val amount = formatAmount(item, debt.amount)
    if (otherUserId == currentUserId) {
        return stringResource(
            if (isPayer) Res.string.groups_detail_debt_pays_you else Res.string.groups_detail_debt_gets_from_you,
            amount,
        )
    }
    val otherName =
        participantsById[otherUserId]?.username ?: stringResource(Res.string.expense_detail_removed_member)
    return stringResource(
        if (isPayer) Res.string.groups_detail_debt_pays_to else Res.string.groups_detail_debt_gets_from,
        amount,
        otherName,
    )
}

@Composable
private fun BalanceHero(item: GroupOverviewItem) {
    val extended = MaterialTheme.colorScheme.extended
    val title: String
    val value: String
    val valueColor: Color
    when (item.balance) {
        is GroupBalance.Owed -> {
            title = stringResource(Res.string.groups_detail_youre_owed)
            value = formatSignedAmount(item, item.balance.amount, AmountSign.Positive)
            valueColor = extended.positive
        }

        is GroupBalance.Owe -> {
            title = stringResource(Res.string.groups_detail_you_owe)
            value = formatSignedAmount(item, item.balance.amount, AmountSign.Negative)
            valueColor = extended.negative
        }

        GroupBalance.Settled -> {
            title = stringResource(Res.string.groups_status_settled)
            value = stringResource(Res.string.groups_status_settled)
            valueColor = MaterialTheme.colorScheme.onSurface
        }
    }
    StatCard(
        title = title,
        value = value,
        valueStyle = MaterialTheme.typography.headlineLarge,
        valueColor = valueColor,
        caption =
            stringResource(
                Res.string.groups_detail_across_people,
                (item.memberCount - 1).coerceAtLeast(0),
            ),
        isReceipt = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PerPersonRow(
    participant: GroupParticipant,
    isFormerMember: Boolean,
    balance: GroupBalance,
    debtLines: List<String>,
    item: GroupOverviewItem,
    onClick: () -> Unit,
) {
    val balanceVerb =
        when (balance) {
            is GroupBalance.Owed -> stringResource(Res.string.groups_detail_gets_back)
            is GroupBalance.Owe -> stringResource(Res.string.groups_detail_owes)
            GroupBalance.Settled -> stringResource(Res.string.groups_status_settled)
        }
    // A former member is only here because they still owe or are owed; saying so beats a row that
    // looks like any other member's.
    val verb =
        if (isFormerMember) {
            "${stringResource(Res.string.member_label_former)} · $balanceVerb"
        } else {
            balanceVerb
        }
    val amountText =
        when (balance) {
            is GroupBalance.Owed -> formatSignedAmount(item, balance.amount, AmountSign.Positive)
            is GroupBalance.Owe -> formatSignedAmount(item, balance.amount, AmountSign.Negative)
            GroupBalance.Settled -> null
        }
    val amountColor =
        when (balance) {
            is GroupBalance.Owed -> MaterialTheme.colorScheme.extended.positive
            is GroupBalance.Owe -> MaterialTheme.colorScheme.extended.negative
            GroupBalance.Settled -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserAvatar(initials = participant.initials, colorSeed = participant.userId)
                HorizontalSpacer(12.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = participant.username,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = verb,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (amountText != null) {
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = amountColor,
                    )
                }
                HorizontalSpacer(8.dp)
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            // Below the row rather than beside the amount, so long names get the card's full width.
            if (debtLines.isNotEmpty()) {
                VerticalSpacer(8.dp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    debtLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCardsRow(
    item: GroupOverviewItem,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.colorScheme.extended
    val balanceTitle =
        when (item.balance) {
            is GroupBalance.Owed -> stringResource(Res.string.groups_detail_youre_owed)
            is GroupBalance.Owe -> stringResource(Res.string.groups_detail_you_owe)
            GroupBalance.Settled -> stringResource(Res.string.groups_status_settled)
        }
    val balanceValue =
        when (item.balance) {
            is GroupBalance.Owed -> formatSignedAmount(item, item.balance.amount, AmountSign.Positive)
            is GroupBalance.Owe -> formatSignedAmount(item, item.balance.amount, AmountSign.Negative)
            GroupBalance.Settled -> stringResource(Res.string.groups_status_settled)
        }
    val balanceColor =
        when (item.balance) {
            is GroupBalance.Owed -> extended.positive
            is GroupBalance.Owe -> extended.negative
            GroupBalance.Settled -> MaterialTheme.colorScheme.onSurface
        }
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            title = balanceTitle,
            value = balanceValue,
            valueColor = balanceColor,
            caption =
                stringResource(
                    Res.string.groups_detail_across_people,
                    (item.memberCount - 1).coerceAtLeast(0),
                ),
            isReceipt = true,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        StatCard(
            title = stringResource(Res.string.groups_detail_total_spent),
            value = formatAmount(item, item.totalSpent),
            valueColor = MaterialTheme.colorScheme.onSurface,
            valueStyle = MaterialTheme.typography.titleLarge,
            caption = expenseCaption(item.expenseCount),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    valueColor: Color,
    caption: String,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    isReceipt: Boolean = false,
) {
    Surface(
        shape = if (isReceipt) ReceiptShape() else RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp + if (isReceipt) ReceiptShape.TEETH_DEPTH else 0.dp,
                ),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            VerticalSpacer(4.dp)
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.Medium,
                color = valueColor,
            )
            VerticalSpacer(4.dp)
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyTabHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DetailTab.label(): String =
    when (this) {
        DetailTab.TRANSACTIONS -> stringResource(Res.string.groups_detail_tab_transactions)
        DetailTab.HISTORY -> stringResource(Res.string.groups_detail_tab_history)
        DetailTab.BALANCES -> stringResource(Res.string.groups_detail_tab_balances)
    }

@Composable
private fun memberCountText(count: Int): String =
    if (count == 1) {
        stringResource(Res.string.groups_member_count_singular)
    } else {
        stringResource(Res.string.groups_members_count, count)
    }

@Composable
private fun expenseCaption(count: Int): String =
    if (count == 1) {
        stringResource(Res.string.groups_expense_count_singular)
    } else {
        stringResource(Res.string.groups_expense_count, count)
    }
