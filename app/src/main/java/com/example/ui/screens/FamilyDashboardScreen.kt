package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BikeJobEntity
import com.example.data.FinancialSummary
import com.example.data.JobStatus
import com.example.data.WorkerEntity
import com.example.data.formatRupees
import com.example.ui.GarageKpis
import com.example.ui.components.BadgeTone
import com.example.ui.components.GarageCard
import com.example.ui.components.GarageFilterPill
import com.example.ui.components.GarageTopBar
import com.example.ui.components.KpiTileCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GarageTextStyles
import com.example.ui.theme.GarageThemeExtras

private enum class FamilyFilter { ALL, IN_SERVICE, READY }

@Composable
fun FamilyDashboardScreen(
    kpis: GarageKpis,
    dailyFinancials: FinancialSummary,
    workers: List<WorkerEntity>,
    jobs: List<BikeJobEntity>,
    onOpenTrackingPreview: (Long) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    val extras = GarageThemeExtras.colors
    var filter by remember { mutableStateOf(FamilyFilter.ALL) }

    val inServiceList = remember(jobs) { jobs.filter { it.jobStatus == JobStatus.IN_SERVICE } }
    val readyList = remember(jobs) { jobs.filter { it.jobStatus == JobStatus.READY } }
    val filteredJobs = remember(jobs, filter) {
        when (filter) {
            FamilyFilter.ALL -> jobs
            FamilyFilter.IN_SERVICE -> inServiceList
            FamilyFilter.READY -> readyList
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        GarageTopBar(
            title = stringResource(R.string.garage_full_name),
            subtitle = "Family • Live Updates",
            badgeLabel = "Read-Only",
            badgeTone = BadgeTone.PRIMARY_SOFT,
            badgeIcon = Icons.Outlined.Visibility,
            onSignOutClick = onSignOut
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Read-Only Notice
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp)
                    )
                    Text(
                        text = "Family view: live bike repair progress, daily expenses, and net profit. Editing & Admin details are hidden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Today's Live Status KPIs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Live Status",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = onRefresh,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("family_refresh_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${kpis.totalCount} TOTAL",
                                    style = GarageTextStyles.MonoSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiTileCard(
                            label = "In Service",
                            value = kpis.inServiceCount.toString(),
                            valueColor = extras.warning,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTileCard(
                            label = "Ready",
                            value = kpis.readyCount.toString(),
                            valueColor = extras.success,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTileCard(
                            label = "Delivered",
                            value = kpis.deliveredCount.toString(),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Vehicles Repaired Tracker
                    GarageCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TaskAlt,
                                    contentDescription = null,
                                    tint = extras.success,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Vehicles Repaired",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${kpis.repairedToday} TODAY • ${kpis.repairedMonth} MONTH",
                                style = GarageTextStyles.MonoSmall,
                                color = extras.success
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (workers.isEmpty()) {
                            Text(
                                text = "No mechanics registered yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                workers.take(3).forEach { worker ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = worker.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${worker.repairedToday} bikes",
                                            style = GarageTextStyles.MonoMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Read-Only Daily Expenses & Profit
                    GarageCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Today's Net Profit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupees(dailyFinancials.profit),
                                    style = GarageTextStyles.TabularHeadline,
                                    color = extras.success
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = extras.successContainer
                            ) {
                                Text(
                                    text = "${dailyFinancials.marginPercent}% Margin",
                                    style = GarageTextStyles.MonoSmall,
                                    color = extras.onSuccessContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Today's Revenue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupees(dailyFinancials.revenue),
                                    style = GarageTextStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Today's Expenses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupees(dailyFinancials.expenses),
                                    style = GarageTextStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GarageFilterPill(
                        label = "All (${jobs.size})",
                        selected = filter == FamilyFilter.ALL,
                        onClick = { filter = FamilyFilter.ALL }
                    )
                    GarageFilterPill(
                        label = "In Service (${inServiceList.size})",
                        selected = filter == FamilyFilter.IN_SERVICE,
                        onClick = { filter = FamilyFilter.IN_SERVICE }
                    )
                    GarageFilterPill(
                        label = "Ready (${readyList.size})",
                        selected = filter == FamilyFilter.READY,
                        onClick = { filter = FamilyFilter.READY }
                    )
                }
            }

            // Empty State
            if (filteredJobs.isEmpty()) {
                item {
                    GarageCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TaskAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No live bike updates yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Jobs logged by the workshop will appear here in real time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Read-Only Job Feed
            items(filteredJobs, key = { it.id }) { job ->
                val isReady = job.jobStatus == JobStatus.READY
                GarageCard(onClick = { onOpenTrackingPreview(job.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Text(
                                text = job.fullVehicleTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                        append("${job.customerName} • ")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            fontFamily = GarageTextStyles.MonoSmall.fontFamily,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        append(job.vehicleNumber)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        StatusBadge(
                            label = job.jobStatus.label,
                            tone = if (isReady) BadgeTone.SUCCESS else BadgeTone.WARNING
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = job.servicesSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mechanic: ${job.workerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isReady) "Ready • ${job.updatedAgoText}" else job.updatedAgoText,
                                style = GarageTextStyles.MonoSmall,
                                color = if (isReady) extras.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
