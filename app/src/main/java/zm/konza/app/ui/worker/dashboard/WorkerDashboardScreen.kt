package zm.konza.app.ui.worker.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.core.util.CurrencyFormatter
import zm.konza.app.core.util.WhatsAppHelper
import zm.konza.app.domain.model.*
import zm.konza.app.ui.customer.workers.ReportUserDialog
import zm.konza.app.ui.worker.WorkerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDashboardScreen(
    onOpenRegistration: () -> Unit,
    viewModel: WorkerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val worker = state.worker
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ext = KonzaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }

    var jobToMarkDone by remember { mutableStateOf<Job?>(null) }
    var jobToReportCustomer by remember { mutableStateOf<Job?>(null) }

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
                        Text("Konza Pro", fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = worker?.name ?: state.user?.phone.orEmpty(),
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
                        TextButton(onClick = { viewModel.switchDemoRole(UserRole.ADMIN) }) {
                            Text("Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = viewModel::signOut) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Sign out")
                    }
                }
            )
        }
    ) { padding ->
        if (worker == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                KonzaEmptyState(
                    icon = Icons.Rounded.Engineering,
                    title = "Complete your Konza Pro profile",
                    message = "Upload your Zambian NRC, trades, Lusaka areas, and Airtel/MTN payout number to start receiving jobs.",
                    actionLabel = "Complete Registration",
                    onAction = onOpenRegistration
                )
            }
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Worker Verification Status + Availability Header Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (worker.isVerified) KonzaForest else ext.warningContainer,
                        border = if (worker.isVerified) null else BorderStroke(1.dp, ext.warningAmber)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WorkerAvatar(name = worker.name, photoUrl = worker.photoUrl, size = 52.dp)
                                    Column {
                                        Text(
                                            text = worker.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (worker.isVerified) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        WorkerStatusBadge(status = worker.verificationStatus)
                                    }
                                }

                                if (worker.isVerified) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (worker.isAvailable) "ONLINE" else "OFFLINE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (worker.isAvailable) Color(0xFF86EFAC) else Color.White.copy(alpha = 0.7f)
                                        )
                                        Switch(
                                            checked = worker.isAvailable,
                                            onCheckedChange = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.toggleAvailability(it)
                                            }
                                        )
                                    }
                                }
                            }

                            if (!worker.isVerified) {
                                Text(
                                    text = when (worker.verificationStatus) {
                                        WorkerVerificationStatus.PENDING -> "Your NRC & work photos are under review by Konza Ops. Customers cannot see your profile until approved."
                                        WorkerVerificationStatus.SUSPENDED -> "Your account was paused due to low ratings or a safety review. Contact Konza Support on WhatsApp."
                                        else -> "Your worker profile is currently inactive. Reach out to Konza Support for assistance."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedButton(
                                    onClick = {
                                        WhatsAppHelper.openWhatsAppChat(
                                            context,
                                            WhatsAppHelper.KONZA_SUPPORT_PHONE,
                                            "Hi Konza Ops, checking on my worker verification status (${worker.name}, ${worker.phone})."
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message Konza Ops on WhatsApp")
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "★ ${String.format("%.1f", worker.ratingAverage)} (${worker.ratingCount} ratings)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFDCFCE7)
                                    )
                                    Text(
                                        text = "${worker.jobsCompleted} jobs • ${CurrencyFormatter.formatZmw(state.totalNetPayoutZmw)} earned",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Jobs Section
                if (state.activeJobs.isNotEmpty()) {
                    item {
                        Text(
                            text = "Active Jobs (${state.activeJobs.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(state.activeJobs, key = { it.id }) { job ->
                        WorkerActiveJobCard(
                            job = job,
                            onCallCustomer = { WhatsAppHelper.openPhoneDialer(context, job.customerPhone) },
                            onWhatsAppCustomer = {
                                WhatsAppHelper.openWhatsAppChat(
                                    context,
                                    job.customerPhone,
                                    "Hi ${job.customerName}, this is ${worker.name} from Konza regarding your ${job.category.displayName} job."
                                )
                            },
                            onAdvanceStatus = { next ->
                                if (next == JobStatus.DONE) {
                                    jobToMarkDone = job
                                } else {
                                    viewModel.advanceJobStatus(job.id, next)
                                }
                            },
                            onReportCustomer = { jobToReportCustomer = job }
                        )
                    }
                }

                // Incoming Job Requests Inbox
                item {
                    Text(
                        text = "Job Requests Inbox (${state.inboxRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!worker.isVerified) {
                    item {
                        KonzaEmptyState(
                            icon = Icons.Rounded.HourglassTop,
                            title = "Inbox unlocks once Verified",
                            message = "Switch to the Admin demo role to approve pending workers, or wait for Konza Ops approval."
                        )
                    }
                } else if (state.inboxRequests.isEmpty()) {
                    item {
                        KonzaEmptyState(
                            icon = Icons.Rounded.Inbox,
                            title = "No new job requests right now",
                            message = if (worker.isAvailable) {
                                "Stay online — you'll get a push notification as soon as a customer in your Lusaka areas needs a ${worker.trades.firstOrNull()?.displayName ?: "pro"}."
                            } else {
                                "Toggle your availability Online above to start receiving new requests."
                            }
                        )
                    }
                } else {
                    items(state.inboxRequests, key = { it.id }) { request ->
                        JobRequestInboxCard(
                            job = request,
                            commissionPercent = state.platformConfig.commissionPercent,
                            onAccept = { viewModel.acceptJob(request.id) },
                            onDecline = { viewModel.declineJob(request.id) }
                        )
                    }
                }
            }
        }
    }

    // Mark "Job Done" final agreed price dialog
    if (jobToMarkDone != null) {
        val target = jobToMarkDone!!
        var finalPriceInput by remember(target.id) { mutableStateOf(target.payableAmountZmw.toString()) }
        val previewPrice = finalPriceInput.toIntOrNull() ?: target.payableAmountZmw
        val breakdown = CommissionCalculator.calculate(previewPrice, state.platformConfig.commissionRate)

        AlertDialog(
            onDismissRequest = { jobToMarkDone = null },
            title = { Text("Mark Job Done", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Confirm the agreed total amount in ZMW. The customer will inspect the work and pay via Airtel Money or MTN MoMo.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = finalPriceInput,
                        onValueChange = { finalPriceInput = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("Final agreed price (ZMW)") },
                        prefix = { Text("K ", fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = ext.verifiedContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Platform commission (${state.platformConfig.commissionPercent}%): ${CurrencyFormatter.formatZmw(breakdown.commissionAmountZmw)}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Your net payout: ${CurrencyFormatter.formatZmw(breakdown.workerPayoutZmw)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ext.verifiedGreen
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.advanceJobStatus(target.id, JobStatus.DONE, previewPrice)
                        jobToMarkDone = null
                    }
                ) {
                    Text("Confirm Job Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { jobToMarkDone = null }) { Text("Cancel") }
            }
        )
    }

    // Report Customer Dialog
    if (jobToReportCustomer != null) {
        val target = jobToReportCustomer!!
        ReportUserDialog(
            title = "Report Customer (${target.customerName})",
            reasons = listOf(
                "Refused to pay after work was fixed",
                "Unsafe environment or harassment",
                "Wrong address / no-show at gate",
                "Changed scope without agreeing price"
            ),
            onDismiss = { jobToReportCustomer = null },
            onSubmit = { reason, details ->
                viewModel.reportCustomer(target, reason, details)
                jobToReportCustomer = null
            }
        )
    }
}

@Composable
private fun JobRequestInboxCard(
    job: Job,
    commissionPercent: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val ext = KonzaTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, ext.copper.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(job.category.icon(), contentDescription = null, tint = ext.copper)
                    Text(
                        text = "${job.category.displayName} • ${job.areaName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = CurrencyFormatter.formatZmw(job.estimatedPriceZmw),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(text = job.description, style = MaterialTheme.typography.bodyMedium)

            Text(
                text = "Customer: ${job.customerName} • ${job.customerAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Est. net payout after $commissionPercent% fee: ${CurrencyFormatter.formatZmw(job.workerPayoutZmw.takeIf { it > 0 } ?: (job.estimatedPriceZmw * (100 - commissionPercent) / 100))}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ext.verifiedGreen
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Decline")
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1.4f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Accept Job", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WorkerActiveJobCard(
    job: Job,
    onCallCustomer: () -> Unit,
    onWhatsAppCustomer: () -> Unit,
    onAdvanceStatus: (JobStatus) -> Unit,
    onReportCustomer: () -> Unit
) {
    val ext = KonzaTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${job.category.displayName} • ${job.areaName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                JobStatusPill(status = job.status)
            }

            Text(job.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${job.customerName} • ${job.customerAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onCallCustomer, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call")
                }
                OutlinedButton(onClick = onWhatsAppCustomer, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp")
                }
                IconButton(onClick = onReportCustomer) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Report customer",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            when (job.status) {
                JobStatus.ACCEPTED -> KonzaPrimaryButton(
                    text = "I'm On the Way",
                    onClick = { onAdvanceStatus(JobStatus.ON_THE_WAY) },
                    icon = Icons.Rounded.DirectionsCar
                )
                JobStatus.ON_THE_WAY -> KonzaPrimaryButton(
                    text = "Arrived — Start Job",
                    onClick = { onAdvanceStatus(JobStatus.IN_PROGRESS) },
                    icon = Icons.Rounded.Construction
                )
                JobStatus.IN_PROGRESS -> KonzaPrimaryButton(
                    text = "Job Done (Request Payment)",
                    onClick = { onAdvanceStatus(JobStatus.DONE) },
                    icon = Icons.Rounded.CheckCircle,
                    useCopperAccent = true
                )
                JobStatus.DONE -> Surface(
                    color = ext.copperContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Waiting for customer to inspect and confirm mobile money payment (${CurrencyFormatter.formatZmw(job.payableAmountZmw)}).",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.onCopperContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                else -> Unit
            }
        }
    }
}
