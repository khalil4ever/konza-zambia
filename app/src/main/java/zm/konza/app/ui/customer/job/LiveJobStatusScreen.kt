package zm.konza.app.ui.customer.job

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.core.util.CurrencyFormatter
import zm.konza.app.core.util.WhatsAppHelper
import zm.konza.app.domain.model.Job
import zm.konza.app.domain.model.JobStatus
import zm.konza.app.domain.model.PaymentMethod
import zm.konza.app.ui.customer.LiveJobUiState
import zm.konza.app.ui.customer.LiveJobViewModel
import zm.konza.app.ui.customer.workers.ReportUserDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveJobStatusScreen(
    jobId: String,
    onBack: () -> Unit,
    viewModel: LiveJobViewModel = hiltViewModel()
) {
    LaunchedEffect(jobId) {
        viewModel.loadJob(jobId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val job = state.job
    val context = LocalContext.current
    val ext = KonzaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }

    var showPaySheet by remember { mutableStateOf(false) }
    var showDisputeDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        val msg = state.feedbackMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Live Job Tracker", fontWeight = FontWeight.Bold)
                        if (job != null) {
                            Text(
                                text = "${job.category.displayName} • ${job.areaName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (job != null) {
                        JobStatusPill(status = job.status, modifier = Modifier.padding(end = 12.dp))
                    }
                }
            )
        }
    ) { padding ->
        if (job == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current status summary hero card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = when (job.status) {
                    JobStatus.DONE -> ext.copper
                    JobStatus.DISPUTED -> MaterialTheme.colorScheme.error
                    else -> KonzaForest
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = job.status.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = job.status.customerSubtitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Agreed estimate: ${CurrencyFormatter.formatZmw(job.payableAmountZmw)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Guarantee strip before payment
            if (job.status != JobStatus.PAID) {
                KonzaGuaranteeStrip(
                    subtitle = if (job.status == JobStatus.DONE) {
                        "Inspect the repair first. Happy with the result? Confirm & pay via Airtel Money or MTN MoMo."
                    } else {
                        "Payment unlocks only after your worker taps 'Job Done' and you confirm the fix."
                    }
                )
            }

            // Action CTA when DONE -> Confirm & Pay!
            if (job.status == JobStatus.DONE) {
                KonzaPrimaryButton(
                    text = "Confirm Job & Pay ${CurrencyFormatter.formatZmw(job.payableAmountZmw)}",
                    onClick = { showPaySheet = true },
                    icon = Icons.Rounded.Payments,
                    useCopperAccent = true
                )
            }

            // Demo-mode simulator helper so anyone evaluating can walk the 6-step flow smoothly
            if (state.isDemoMode && job.status in listOf(
                    JobStatus.REQUESTED,
                    JobStatus.ACCEPTED,
                    JobStatus.ON_THE_WAY,
                    JobStatus.IN_PROGRESS
                )
            ) {
                val nextLabel = when (job.status) {
                    JobStatus.REQUESTED -> "Simulate Worker Accepts"
                    JobStatus.ACCEPTED -> "Simulate Worker On the Way"
                    JobStatus.ON_THE_WAY -> "Simulate Start Work"
                    JobStatus.IN_PROGRESS -> "Simulate Worker Taps 'Job Done'"
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Demo Flow Helper", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Advance worker status to test Confirm & Pay", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = viewModel::advanceDemoWorkerStep) {
                            Text(nextLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 6-Step Vertical Live Timeline: Requested > Accepted > On the way > In progress > Done > Paid
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Live Progress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    val steps = JobStatus.timelineSteps
                    steps.forEachIndexed { index, step ->
                        val completed = job.status.stepIndex >= step.stepIndex
                        val isCurrent = job.status == step
                        val isLast = index == steps.lastIndex
                        TimelineStepRow(
                            title = step.label,
                            subtitle = if (isCurrent) step.customerSubtitle else null,
                            completed = completed,
                            isCurrent = isCurrent,
                            showConnector = !isLast
                        )
                    }
                }
            }

            // Assigned Verified Worker Card
            if (job.workerId != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WorkerAvatar(
                                name = job.workerName ?: "Konza Pro",
                                photoUrl = job.workerPhotoUrl,
                                size = 54.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = job.workerName ?: "Assigned Worker",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    VerifiedBadge(compact = true)
                                }
                                Text(
                                    text = job.workerPhone ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    job.workerPhone?.let { WhatsAppHelper.openPhoneDialer(context, it) }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call")
                            }
                            Button(
                                onClick = {
                                    job.workerPhone?.let {
                                        WhatsAppHelper.openWhatsAppChat(
                                            context,
                                            it,
                                            "Hi ${job.workerName}, reaching out about my Konza ${job.category.displayName} job in ${job.areaName}."
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                        }
                    }
                }
            }

            // Job details card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Job Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(job.description, style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Address: ${job.customerAddress}, ${job.areaName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Requested: ${CurrencyFormatter.formatDateShort(job.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Paid Receipt Card
            if (job.status == JobStatus.PAID) {
                ReceiptCard(job = job)
            }

            // Post-payment Rate & Review Card
            if (job.status == JobStatus.PAID && job.customerRating == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Rate ${job.workerName ?: "your pro"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Honest ratings keep Konza trustworthy across Lusaka.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StarRatingBar(
                            rating = state.ratingInput,
                            onRatingSelected = viewModel::onRatingSelected,
                            starSize = 36.dp
                        )
                        OutlinedTextField(
                            value = state.reviewCommentInput,
                            onValueChange = viewModel::onReviewCommentChanged,
                            label = { Text("Write a short review (optional)") },
                            placeholder = { Text("Was the worker punctual, neat, and fair?") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        KonzaPrimaryButton(
                            text = "Submit ${state.ratingInput}-Star Review",
                            onClick = viewModel::submitReview,
                            loading = state.isProcessing,
                            icon = Icons.Rounded.Star
                        )
                    }
                }
            } else if (job.customerRating != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.verifiedContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your rating submitted", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ext.verifiedGreen)
                            if (!job.customerReview.isNullOrBlank()) {
                                Text(job.customerReview, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        StarRatingBar(rating = job.customerRating, starSize = 18.dp)
                    }
                }
            }

            // Trust & Safety Actions: Dispute + Report Worker
            if (job.status != JobStatus.CANCELLED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (job.status != JobStatus.DISPUTED && job.status != JobStatus.REQUESTED) {
                        OutlinedButton(
                            onClick = { showDisputeDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.copper)
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dispute Job")
                        }
                    }
                    if (job.workerId != null) {
                        OutlinedButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Report Worker")
                        }
                    }
                }
            }
        }
    }

    // Confirm & Pay Bottom Sheet (Airtel Money / MTN MoMo with 12% Commission Breakdown)
    if (showPaySheet && job != null) {
        ConfirmAndPayBottomSheet(
            job = job,
            state = state,
            onSelectMethod = viewModel::selectPaymentMethod,
            onPhoneChanged = viewModel::onPayerPhoneChanged,
            onRefChanged = viewModel::onManualRefChanged,
            onConfirmChecked = viewModel::onConfirmWorkFixedChanged,
            onPay = { viewModel.confirmAndPay { showPaySheet = false } },
            onDismiss = { showPaySheet = false }
        )
    }

    // Open Dispute Dialog
    if (showDisputeDialog && job != null) {
        ReportUserDialog(
            title = "Open a Job Dispute",
            reasons = listOf(
                "Issue is NOT fixed",
                "Worker charged more than agreed",
                "Work was left incomplete",
                "Damage caused during repair"
            ),
            onDismiss = { showDisputeDialog = false },
            onSubmit = { reason, details ->
                viewModel.openDispute(reason, details.ifBlank { reason })
                showDisputeDialog = false
            }
        )
    }

    // Report Worker Dialog
    if (showReportDialog && job != null) {
        ReportUserDialog(
            title = "Report ${job.workerName ?: "Worker"}",
            reasons = listOf(
                "Demanded cash/payment before finishing",
                "Rude or unsafe behavior",
                "Different person arrived than profile photo",
                "No-show after accepting"
            ),
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.reportWorker(reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun TimelineStepRow(
    title: String,
    subtitle: String?,
    completed: Boolean,
    isCurrent: Boolean,
    showConnector: Boolean
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCurrent) 22.dp else 18.dp)
                    .clip(CircleShape)
                    .background(if (completed) activeColor else inactiveColor),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(26.dp)
                        .background(if (completed && !isCurrent) activeColor else inactiveColor)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.padding(bottom = if (showConnector) 10.dp else 0.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isCurrent || completed) FontWeight.Bold else FontWeight.Normal,
                color = if (completed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ReceiptCard(job: Job, modifier: Modifier = Modifier) {
    val ext = KonzaTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Official Konza Receipt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                VerifiedBadge(compact = true)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ReceiptRow("Reference", job.paymentReference ?: "—")
            ReceiptRow("Paid via", job.paymentMethod?.displayName ?: "Mobile Money")
            ReceiptRow("Date", job.paidAt?.let { CurrencyFormatter.formatDateShort(it) } ?: "—")
            ReceiptRow("Total Paid", CurrencyFormatter.formatZmw(job.payableAmountZmw), bold = true)
            ReceiptRow("Konza Platform Fee (${(job.commissionRate * 100).toInt()}%)", CurrencyFormatter.formatZmw(job.commissionAmountZmw))
            ReceiptRow("Worker Net Payout", CurrencyFormatter.formatZmw(job.workerPayoutZmw), highlight = true)
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold || highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) KonzaTheme.extendedColors.verifiedGreen else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmAndPayBottomSheet(
    job: Job,
    state: LiveJobUiState,
    onSelectMethod: (PaymentMethod) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onRefChanged: (String) -> Unit,
    onConfirmChecked: (Boolean) -> Unit,
    onPay: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = KonzaTheme.extendedColors
    val breakdown = remember(job.payableAmountZmw, state.platformConfig.commissionRate) {
        CommissionCalculator.calculate(job.payableAmountZmw, state.platformConfig.commissionRate)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text(
                text = "Confirm & Pay After Job",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            KonzaGuaranteeStrip(
                subtitle = "Only confirm if you have inspected the finished work and are satisfied."
            )

            // Payment Breakdown Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReceiptRow("Job Total", CurrencyFormatter.formatZmw(breakdown.grossAmountZmw), bold = true)
                    ReceiptRow("Konza Fee (${(breakdown.commissionRate * 100).toInt()}%)", CurrencyFormatter.formatZmw(breakdown.commissionAmountZmw))
                    ReceiptRow("Paid out to ${job.workerName ?: "worker"}", CurrencyFormatter.formatZmw(breakdown.workerPayoutZmw), highlight = true)
                }
            }

            // Choose Mobile Money Provider
            Text("Choose mobile money network", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = state.selectedPaymentMethod == method
                    val accent = if (method == PaymentMethod.AIRTEL_MONEY) AirtelRed else MtnGold
                    Surface(
                        onClick = { onSelectMethod(method) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else ext.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = method.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = method.dialCodeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.payerPhoneInput,
                onValueChange = onPhoneChanged,
                label = { Text("Your ${state.selectedPaymentMethod.displayName} number") },
                placeholder = { Text("0971 234 567") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.manualRefInput,
                onValueChange = onRefChanged,
                label = { Text("Mobile money SMS reference (optional)") },
                placeholder = { Text("e.g. MP241203.1120.A91823") },
                supportingText = { Text("MVP manual confirmation mode — leave blank to auto-generate a verified receipt reference.") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onConfirmChecked(!state.confirmWorkFixed) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.confirmWorkFixed,
                    onCheckedChange = onConfirmChecked
                )
                Text(
                    text = "I have checked the completed job and confirm it is fixed.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }

            KonzaPrimaryButton(
                text = "Pay ${CurrencyFormatter.formatZmw(breakdown.grossAmountZmw)} with ${state.selectedPaymentMethod.displayName}",
                onClick = onPay,
                loading = state.isProcessing,
                icon = Icons.Rounded.CheckCircle,
                useCopperAccent = true
            )
        }
    }
}
