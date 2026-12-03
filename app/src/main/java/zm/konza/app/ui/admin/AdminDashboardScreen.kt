package zm.konza.app.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.core.util.CurrencyFormatter
import zm.konza.app.domain.model.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = KonzaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectedWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var disputeToResolve by remember { mutableStateOf<Dispute?>(null) }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Konza Admin Ops", fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = "Lusaka Marketplace Control",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (state.isDemoMode) {
                        TextButton(onClick = { viewModel.switchDemoRole(UserRole.CUSTOMER) }) {
                            Text("Customer", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { viewModel.switchDemoRole(UserRole.WORKER) }) {
                            Text("Worker", fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = viewModel::signOut) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Sign out")
                    }
                }
            )
        }
    ) { padding ->
        if (!state.isAuthorizedAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                KonzaEmptyState(
                    icon = Icons.Rounded.Lock,
                    title = "Admin Role Required",
                    message = "This console is restricted to authorized Konza Operations administrators."
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Compact KPI Stats Header Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    AdminKpiCard(
                        label = "Commission Earned",
                        value = CurrencyFormatter.formatZmw(state.stats.commissionEarnedZmw),
                        accent = KonzaForest,
                        darkSurface = true
                    )
                }
                item {
                    AdminKpiCard(
                        label = "Gross Revenue",
                        value = CurrencyFormatter.formatZmw(state.stats.grossRevenueZmw),
                        accent = ext.copper
                    )
                }
                item {
                    AdminKpiCard(
                        label = "Total Jobs",
                        value = "${state.stats.totalJobs} (${state.stats.completedPaidJobs} paid)",
                        accent = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    AdminKpiCard(
                        label = "Pending KYC",
                        value = "${state.stats.pendingWorkers} workers",
                        accent = ext.warningAmber
                    )
                }
                item {
                    AdminKpiCard(
                        label = "Open Disputes",
                        value = "${state.stats.openDisputes}",
                        accent = MaterialTheme.colorScheme.error
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                val tabs = listOf(
                    "Workers (${state.stats.pendingWorkers})",
                    "Jobs",
                    "Disputes (${state.stats.openDisputes})",
                    "Settings"
                )
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> AdminWorkersTab(
                        workers = state.workers,
                        onInspect = { inspectedWorker = it },
                        onApprove = { viewModel.updateWorkerStatus(it.id, it.name, WorkerVerificationStatus.VERIFIED) },
                        onReject = { viewModel.updateWorkerStatus(it.id, it.name, WorkerVerificationStatus.REJECTED) },
                        onBan = { viewModel.updateWorkerStatus(it.id, it.name, WorkerVerificationStatus.BANNED) }
                    )
                    1 -> AdminJobsTab(jobs = state.jobs)
                    2 -> AdminDisputesTab(
                        disputes = state.disputes,
                        reports = state.reports,
                        onResolveClick = { disputeToResolve = it }
                    )
                    else -> AdminSettingsTab(
                        config = state.platformConfig,
                        onSaveCommissionPercent = viewModel::updateCommissionRate
                    )
                }
            }
        }
    }

    // Worker KYC (NRC + Past Photos) Inspector Bottom Sheet
    if (inspectedWorker != null) {
        val w = inspectedWorker!!
        ModalBottomSheet(
            onDismissRequest = { inspectedWorker = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WorkerAvatar(name = w.name, photoUrl = w.photoUrl, size = 60.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(w.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${w.phone} • ${w.trades.joinToString { it.displayName }}", style = MaterialTheme.typography.bodySmall)
                        WorkerStatusBadge(status = w.verificationStatus)
                    }
                }

                Text("Mobile Money Payout: ${w.mobileMoneyProvider.displayName} (${w.mobileMoneyNumber})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text(w.bio, style = MaterialTheme.typography.bodyMedium)

                Text("Zambian NRC Identity Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    if (w.nrcPhotoUrl.isNotBlank()) {
                        AsyncImage(
                            model = w.nrcPhotoUrl,
                            contentDescription = "Worker NRC photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text("No NRC uploaded", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                if (w.pastJobPhotos.isNotEmpty()) {
                    Text("Past Work Photos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(w.pastJobPhotos) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = "Worker past work photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(130.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.updateWorkerStatus(w.id, w.name, WorkerVerificationStatus.VERIFIED)
                            inspectedWorker = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Approve") }
                    OutlinedButton(
                        onClick = {
                            viewModel.updateWorkerStatus(w.id, w.name, WorkerVerificationStatus.REJECTED)
                            inspectedWorker = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reject") }
                    OutlinedButton(
                        onClick = {
                            viewModel.updateWorkerStatus(w.id, w.name, WorkerVerificationStatus.BANNED)
                            inspectedWorker = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) { Text("Ban") }
                }
            }
        }
    }

    // Resolve Dispute Dialog
    if (disputeToResolve != null) {
        val target = disputeToResolve!!
        var note by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { disputeToResolve = null },
            title = { Text("Resolve Dispute", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.jobSummary}\nReason: ${target.reason}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Resolution note") },
                        placeholder = { Text("e.g. Worker returned to complete weld; customer confirmed fix.") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resolveDispute(target.id, note)
                        disputeToResolve = null
                    }
                ) { Text("Mark Resolved") }
            },
            dismissButton = {
                TextButton(onClick = { disputeToResolve = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accent: Color,
    darkSurface: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (darkSurface) accent else MaterialTheme.colorScheme.surface,
        border = if (darkSurface) null else BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (darkSurface) Color(0xFFBBF7D0) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (darkSurface) Color.White else accent
            )
        }
    }
}

@Composable
private fun AdminWorkersTab(
    workers: List<WorkerProfile>,
    onInspect: (WorkerProfile) -> Unit,
    onApprove: (WorkerProfile) -> Unit,
    onReject: (WorkerProfile) -> Unit,
    onBan: (WorkerProfile) -> Unit
) {
    val sorted = remember(workers) {
        workers.sortedBy {
            when (it.verificationStatus) {
                WorkerVerificationStatus.PENDING -> 0
                WorkerVerificationStatus.SUSPENDED -> 1
                WorkerVerificationStatus.VERIFIED -> 2
                WorkerVerificationStatus.REJECTED -> 3
                WorkerVerificationStatus.BANNED -> 4
            }
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(sorted, key = { it.id }) { worker ->
            Surface(
                onClick = { onInspect(worker) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WorkerAvatar(name = worker.name, photoUrl = worker.photoUrl, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(worker.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${worker.trades.joinToString { it.displayName }} • ${worker.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        WorkerStatusBadge(status = worker.verificationStatus)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onInspect(worker) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) { Text("View NRC", maxLines = 1) }

                        if (worker.verificationStatus != WorkerVerificationStatus.VERIFIED) {
                            Button(
                                onClick = { onApprove(worker) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("Approve", maxLines = 1) }
                        } else {
                            OutlinedButton(
                                onClick = { onBan(worker) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("Ban", maxLines = 1) }
                        }

                        if (worker.verificationStatus == WorkerVerificationStatus.PENDING) {
                            OutlinedButton(
                                onClick = { onReject(worker) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("Reject", maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminJobsTab(jobs: List<Job>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(jobs, key = { it.id }) { job ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${job.category.displayName} • ${job.areaName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        JobStatusPill(status = job.status)
                    }
                    Text("Customer: ${job.customerName}  →  Worker: ${job.workerName ?: "Unassigned"}", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total: ${CurrencyFormatter.formatZmw(job.payableAmountZmw)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Commission: ${CurrencyFormatter.formatZmw(job.commissionAmountZmw)} (${(job.commissionRate * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = KonzaTheme.extendedColors.verifiedGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDisputesTab(
    disputes: List<Dispute>,
    reports: List<SafetyReport>,
    onResolveClick: (Dispute) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (disputes.isEmpty() && reports.isEmpty()) {
            item {
                KonzaEmptyState(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "No open disputes",
                    message = "All Lusaka jobs are running smoothly."
                )
            }
        } else {
            items(disputes, key = { it.id }) { dispute ->
                val isOpen = dispute.status == DisputeStatus.OPEN
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isOpen) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else KonzaTheme.extendedColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dispute.reason, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(
                                color = if (isOpen) KonzaTheme.extendedColors.dangerContainer else KonzaTheme.extendedColors.verifiedContainer,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = dispute.status.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOpen) MaterialTheme.colorScheme.error else KonzaTheme.extendedColors.verifiedGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(dispute.jobSummary, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(dispute.details, style = MaterialTheme.typography.bodySmall)
                        Text("Raised by ${dispute.raisedByName} against ${dispute.againstName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isOpen) {
                            Button(
                                onClick = { onResolveClick(dispute) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark Resolved")
                            }
                        } else if (dispute.resolutionNote.isNotBlank()) {
                            Text("Resolution: ${dispute.resolutionNote}", style = MaterialTheme.typography.bodySmall, color = KonzaTheme.extendedColors.verifiedGreen)
                        }
                    }
                }
            }

            if (reports.isNotEmpty()) {
                item {
                    Text("Safety Reports (${reports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(reports, key = { it.id }) { rep ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${rep.reportedRole.name}: ${rep.reportedUserName} — ${rep.reason}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    config: PlatformConfig,
    onSaveCommissionPercent: (Int) -> Unit
) {
    var sliderPercent by remember(config.commissionPercent) { mutableFloatStateOf(config.commissionPercent.toFloat()) }
    val previewPercent = sliderPercent.roundToInt()
    val sampleBreakdown = CommissionCalculator.calculate(500, previewPercent / 100.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Configurable Platform Commission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Current rate: $previewPercent% (default 12%). Applied automatically on every job settlement before mobile money worker payout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Slider(
                    value = sliderPercent,
                    onValueChange = { sliderPercent = it },
                    valueRange = 0f..30f,
                    steps = 29
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KonzaTheme.extendedColors.verifiedContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Example K 500 Job Breakdown:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Konza Commission ($previewPercent%): ${CurrencyFormatter.formatZmw(sampleBreakdown.commissionAmountZmw)}", style = MaterialTheme.typography.bodySmall)
                        Text("Worker Mobile Money Payout: ${CurrencyFormatter.formatZmw(sampleBreakdown.workerPayoutZmw)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = KonzaTheme.extendedColors.verifiedGreen)
                    }
                }

                KonzaPrimaryButton(
                    text = "Save $previewPercent% Commission Rate",
                    onClick = { onSaveCommissionPercent(previewPercent) },
                    icon = Icons.Rounded.Save
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Auto-Suspension Trust Rule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Workers receiving ${config.autoSuspendBadRatingCount} or more low ratings (≤ 2 stars) are automatically suspended and hidden from customers until Ops reviews their account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
