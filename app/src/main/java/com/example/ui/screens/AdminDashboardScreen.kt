package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BikeJobEntity
import com.example.data.JobStatus
import com.example.data.WorkerEntity
import com.example.data.formatRupees
import com.example.ui.GarageKpis
import com.example.ui.components.BadgeTone
import com.example.ui.components.EtaPickerDialog
import com.example.ui.components.GarageCard
import com.example.ui.components.GarageFilterPill
import com.example.ui.components.GarageTopBar
import com.example.ui.components.KpiTileCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GarageTextStyles
import com.example.ui.theme.GarageThemeExtras
import com.example.util.InvoicePdfExporter

private enum class DashFilter { ALL, IN_SERVICE, READY }

@Composable
fun AdminDashboardScreen(
    kpis: GarageKpis,
    workers: List<WorkerEntity>,
    jobs: List<BikeJobEntity>,
    onOpenCustomerTracking: (Long) -> Unit,
    onUpdateEta: (Long, String, String) -> Unit,
    onShowToast: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val extras = GarageThemeExtras.colors
    var filter by remember { mutableStateOf(DashFilter.ALL) }
    var etaTargetJob by remember { mutableStateOf<BikeJobEntity?>(null) }

    val inServiceList = remember(jobs) { jobs.filter { it.jobStatus == JobStatus.IN_SERVICE } }
    val readyList = remember(jobs) { jobs.filter { it.jobStatus == JobStatus.READY } }
    val filteredJobs = remember(jobs, filter) {
        when (filter) {
            DashFilter.ALL -> jobs
            DashFilter.IN_SERVICE -> inServiceList
            DashFilter.READY -> readyList
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        GarageTopBar(
            title = stringResource(R.string.garage_full_name),
            subtitle = "Today • 01 Jan 2027",
            badgeLabel = "Admin",
            badgeTone = BadgeTone.PRIMARY_SOFT,
            badgeIcon = Icons.Outlined.VerifiedUser,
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
            // Daily Bike Tracker KPIs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Bike Tracker",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${kpis.totalCount} TOTAL",
                            style = GarageTextStyles.MonoSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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

                    // Vehicles Repaired Card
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
                        selected = filter == DashFilter.ALL,
                        onClick = { filter = DashFilter.ALL },
                        modifier = Modifier.testTag("filter_all")
                    )
                    GarageFilterPill(
                        label = "In Service (${inServiceList.size})",
                        selected = filter == DashFilter.IN_SERVICE,
                        onClick = { filter = DashFilter.IN_SERVICE },
                        modifier = Modifier.testTag("filter_in_service")
                    )
                    GarageFilterPill(
                        label = "Ready (${readyList.size})",
                        selected = filter == DashFilter.READY,
                        onClick = { filter = DashFilter.READY },
                        modifier = Modifier.testTag("filter_ready")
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
                                text = "No bike jobs yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap New Job below to log your first service intake.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Active Job Cards
            items(filteredJobs, key = { it.id }) { job ->
                val isReady = job.jobStatus == JobStatus.READY
                GarageCard(
                    onClick = { onOpenCustomerTracking(job.id) },
                    modifier = Modifier.testTag("job_card_${job.id}")
                ) {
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
                            text = "Jobs: ${job.servicesSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isReady) {
                                Text(
                                    text = "Bill: ${formatRupees(job.totalBill)}",
                                    style = GarageTextStyles.MonoMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = job.completedTimeText.ifBlank { "Ready" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.success
                                )
                            } else {
                                Text(
                                    text = "Approx. Ready: ${job.approxReadyText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Worker: ${job.workerName.substringBefore(" ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isReady) {
                            FilledTonalButton(
                                onClick = {
                                    InvoicePdfExporter.shareTextMessage(
                                        context,
                                        "Invoice ${job.invoiceCode}",
                                        "Durga Bike Garage Invoice ${job.invoiceCode} for ${job.fullVehicleTitle} (${job.vehicleNumber}). Total Payable: ${formatRupees(job.totalBill)}."
                                    )
                                    onShowToast("Invoice link sent via SMS to ${job.customerName}")
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Invoice", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { onOpenCustomerTracking(job.id) },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Invoice", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    InvoicePdfExporter.shareTextMessage(
                                        context,
                                        "Live Tracking ${job.jobCode}",
                                        "Track your ${job.fullVehicleTitle} (${job.vehicleNumber}) at Durga Bike Garage. Status: ${job.jobStatus.label}. Approx. Ready: ${job.approxReadyText}."
                                    )
                                    onShowToast("SMS tracking link re-sent to ${job.customerName.substringBefore(" ")} (${job.customerPhone})")
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Link", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { etaTargetJob = job },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update ETA", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    etaTargetJob?.let { target ->
        EtaPickerDialog(
            vehicleTitle = "${target.fullVehicleTitle} • ${target.vehicleNumber}",
            currentEta = target.approxReadyText,
            onDismiss = { etaTargetJob = null },
            onConfirm = { newEta ->
                onUpdateEta(target.id, target.vehicleNumber, newEta)
                etaTargetJob = null
            }
        )
    }
}
