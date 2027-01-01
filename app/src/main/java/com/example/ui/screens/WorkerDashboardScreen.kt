package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BikeJobEntity
import com.example.data.JobStatus
import com.example.data.WorkerEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.EtaPickerDialog
import com.example.ui.components.GarageCard
import com.example.ui.components.GarageTopBar
import com.example.ui.components.KpiTileCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GarageTextStyles
import com.example.ui.theme.GarageThemeExtras

@Composable
fun WorkerDashboardScreen(
    workerName: String,
    workerRecord: WorkerEntity?,
    assignedJobs: List<BikeJobEntity>,
    onUpdateEta: (Long, String, String) -> Unit,
    onOpenCollectPayment: (Long) -> Unit,
    onSignOut: () -> Unit
) {
    val extras = GarageThemeExtras.colors
    var etaTargetJob by remember { mutableStateOf<BikeJobEntity?>(null) }

    val activeInService = remember(assignedJobs) {
        assignedJobs.filter { it.jobStatus == JobStatus.IN_SERVICE }
    }
    val repairedToday = workerRecord?.repairedToday ?: 0
    val totalToday = activeInService.size + repairedToday

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        GarageTopBar(
            title = stringResource(R.string.garage_full_name),
            subtitle = "$workerName • Worker",
            badgeLabel = "Restricted",
            badgeTone = BadgeTone.WARNING,
            badgeIcon = Icons.Outlined.Lock,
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
            // Restriction Notice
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
                        text = "Worker mode: you can log new bikes, update approx. ready time, and mark jobs ready. Accounts, pricing & settings are Admin-only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Worker Daily Count
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "My Assigned Bikes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$totalToday TODAY",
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
                            value = activeInService.size.toString(),
                            valueColor = extras.warning,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTileCard(
                            label = "Repaired Today",
                            value = repairedToday.toString(),
                            valueColor = extras.success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (activeInService.isEmpty()) {
                item {
                    GarageCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = extras.success,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "All assigned bikes are ready!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap New Job below to log an incoming vehicle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Assigned Active Jobs
            items(activeInService, key = { it.id }) { job ->
                GarageCard {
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
                        StatusBadge(label = "In Service", tone = BadgeTone.WARNING)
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
                        Text(
                            text = "Approx. Ready: ${job.approxReadyText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { etaTargetJob = job },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update ETA", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { onOpenCollectPayment(job.id) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mark_ready_button_${job.id}")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Ready", style = MaterialTheme.typography.labelMedium)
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
