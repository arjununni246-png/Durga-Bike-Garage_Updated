package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BikeCatalog
import com.example.data.GarageRepository
import com.example.data.ServiceCatalogEntity
import com.example.data.UserRole
import com.example.data.WorkerEntity
import com.example.data.formatNumberIn
import com.example.data.formatRupees
import com.example.ui.components.BadgeTone
import com.example.ui.components.GarageCard
import com.example.ui.components.GarageTopBar
import com.example.ui.theme.GarageTextStyles
import com.example.ui.theme.GarageThemeExtras

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewJobScreen(
    role: UserRole,
    activeWorkerName: String,
    workers: List<WorkerEntity>,
    services: List<ServiceCatalogEntity>,
    catalogTotalCount: Int,
    onCreateJob: (
        customerName: String,
        customerPhone: String,
        vehicleNumber: String,
        brand: String,
        model: String,
        odometerKm: String,
        selectedServices: List<ServiceCatalogEntity>,
        workerName: String,
        approxReadyText: String,
        autoSmsEnabled: Boolean
    ) -> Unit
) {
    val extras = GarageThemeExtras.colors
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var vehicleNumber by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf(BikeCatalog.brands.first()) }
    var selectedModel by remember { mutableStateOf(BikeCatalog.brandModels[selectedBrand]?.first().orEmpty()) }
    var odometer by remember { mutableStateOf("") }
    var assignedWorker by remember(activeWorkerName, workers) {
        mutableStateOf(
            if (role == UserRole.WORKER) activeWorkerName
            else workers.firstOrNull()?.name ?: "Unassigned"
        )
    }
    var selectedEta by remember { mutableStateOf("Today, 5:30 PM") }
    var searchQuery by remember { mutableStateOf("") }
    var autoSms by remember { mutableStateOf(true) }

    var brandExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    var workerExpanded by remember { mutableStateOf(false) }

    val selectedServiceIds = remember { mutableStateListOf<Long>() }

    val filteredServices = remember(services, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val distinct = services.distinctBy { it.name.lowercase() }
        if (q.isEmpty()) distinct.take(12)
        else distinct.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    val selectedServiceObjects = remember(services, selectedServiceIds.size) {
        services.filter { it.id in selectedServiceIds }
    }
    val estimatedTotal = remember(selectedServiceObjects) {
        selectedServiceObjects.sumOf { it.price }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        GarageTopBar(
            title = stringResource(R.string.garage_full_name),
            subtitle = "New Service Intake",
            badgeLabel = if (role == UserRole.ADMIN) "Worker / Admin" else "Worker",
            badgeTone = if (role == UserRole.ADMIN) BadgeTone.NEUTRAL else BadgeTone.WARNING,
            badgeIcon = Icons.Outlined.Engineering
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Log New Bike Service Job",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Customer & Vehicle Card
            GarageCard {
                Text(
                    text = "Customer & Vehicle",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LabeledInput(label = "Customer Name") {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        placeholder = { Text("Enter customer name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("intake_customer_name")
                    )
                }

                LabeledInput(label = "Customer Mobile Number") {
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        placeholder = { Text("+91 00000 00000") },
                        singleLine = true,
                        textStyle = GarageTextStyles.MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("intake_customer_phone")
                    )
                    Text(
                        text = "Receives automatic live tracking & invoice link",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LabeledInput(label = "Vehicle Number") {
                    OutlinedTextField(
                        value = vehicleNumber,
                        onValueChange = { vehicleNumber = it.uppercase() },
                        placeholder = { Text("e.g. KA 01 AB 1234") },
                        singleLine = true,
                        textStyle = GarageTextStyles.MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("intake_vehicle_number")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledInput(label = "2W Brand", modifier = Modifier.weight(1f)) {
                        ExposedDropdownMenuBox(
                            expanded = brandExpanded,
                            onExpandedChange = { brandExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedBrand,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = brandExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = brandExpanded,
                                onDismissRequest = { brandExpanded = false }
                            ) {
                                BikeCatalog.brands.forEach { brand ->
                                    DropdownMenuItem(
                                        text = { Text(brand) },
                                        onClick = {
                                            selectedBrand = brand
                                            selectedModel = BikeCatalog.brandModels[brand]?.first().orEmpty()
                                            brandExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LabeledInput(label = "Bike Model", modifier = Modifier.weight(1f)) {
                        ExposedDropdownMenuBox(
                            expanded = modelExpanded,
                            onExpandedChange = { modelExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedModel,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = modelExpanded,
                                onDismissRequest = { modelExpanded = false }
                            ) {
                                BikeCatalog.brandModels[selectedBrand].orEmpty().forEach { model ->
                                    DropdownMenuItem(
                                        text = { Text(model) },
                                        onClick = {
                                            selectedModel = model
                                            modelExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledInput(label = "Odometer (km)", modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = odometer,
                            onValueChange = { odometer = it },
                            placeholder = { Text("e.g. 18450") },
                            singleLine = true,
                            textStyle = GarageTextStyles.MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = textFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (role == UserRole.ADMIN && workers.isNotEmpty()) {
                        LabeledInput(label = "Assign Mechanic", modifier = Modifier.weight(1f)) {
                            ExposedDropdownMenuBox(
                                expanded = workerExpanded,
                                onExpandedChange = { workerExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = assignedWorker,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = workerExpanded) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = workerExpanded,
                                    onDismissRequest = { workerExpanded = false }
                                ) {
                                    workers.forEach { w ->
                                        DropdownMenuItem(
                                            text = { Text(w.name) },
                                            onClick = {
                                                assignedWorker = w.name
                                                workerExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Select 2W Job Services Card
            GarageCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select 2W Job Services",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$catalogTotalCount / ${formatNumberIn(GarageRepository.MAX_CATALOG_SERVICES)}",
                        style = GarageTextStyles.MonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search 2W job services catalog...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("intake_service_search")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredServices.forEach { service ->
                        val active = service.id in selectedServiceIds
                        Surface(
                            onClick = {
                                if (active) selectedServiceIds.remove(service.id)
                                else selectedServiceIds.add(service.id)
                            },
                            shape = CircleShape,
                            color = if (active) extras.primarySoftBg else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (selectedServiceObjects.isNotEmpty() && role == UserRole.ADMIN) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedServiceObjects.size} services selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Est. ${formatRupees(estimatedTotal)}",
                            style = GarageTextStyles.MonoMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Auto SMS Card
            GarageCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { autoSms = !autoSms }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Auto-Send Customer Tracking Link",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "SMS with vehicle details & live status",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Checkbox(
                        checked = autoSms,
                        onCheckedChange = { autoSms = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }

            // Submit CTA
            Button(
                onClick = {
                    onCreateJob(
                        customerName,
                        customerPhone,
                        vehicleNumber,
                        selectedBrand,
                        selectedModel,
                        odometer,
                        selectedServiceObjects,
                        assignedWorker,
                        selectedEta,
                        autoSms
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_job_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create Job & Send Tracking Link",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LabeledInput(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}
