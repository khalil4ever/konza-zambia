package zm.konza.app.ui.customer.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.CurrencyFormatter
import zm.konza.app.domain.model.Job
import zm.konza.app.domain.model.JobStatus
import zm.konza.app.ui.customer.CustomerHistoryViewModel
import zm.konza.app.ui.customer.job.ReceiptCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHistoryScreen(
    onOpenLiveJob: (String) -> Unit,
    onRequestNewJob: () -> Unit,
    viewModel: CustomerHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var receiptJob by remember { mutableStateOf<Job?>(null) }

    val filteredJobs = remember(state.jobs, selectedTab) {
        when (selectedTab) {
            0 -> state.jobs
            1 -> state.jobs.filter { it.status.isActive }
            else -> state.jobs.filter { it.status == JobStatus.PAID || it.status == JobStatus.CANCELLED }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Jobs & Receipts", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                listOf("All", "Active", "Completed").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredJobs.isEmpty()) {
                    KonzaEmptyState(
                        icon = Icons.Rounded.Assignment,
                        title = "No jobs here yet",
                        message = "When you request a verified plumber, electrician, mechanic, welder, or cleaner, live tracking and receipts appear here.",
                        actionLabel = "Request a Konza Pro",
                        onAction = onRequestNewJob
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredJobs, key = { it.id }) { job ->
                            JobHistoryCard(
                                job = job,
                                onOpenTracker = { onOpenLiveJob(job.id) },
                                onOpenReceipt = { receiptJob = job }
                            )
                        }
                    }
                }
            }
        }
    }

    if (receiptJob != null) {
        ModalBottomSheet(
            onDismissRequest = { receiptJob = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReceiptCard(job = receiptJob!!)
                KonzaPrimaryButton(
                    text = "Done",
                    onClick = { receiptJob = null }
                )
            }
        }
    }
}

@Composable
private fun JobHistoryCard(
    job: Job,
    onOpenTracker: () -> Unit,
    onOpenReceipt: () -> Unit
) {
    val ext = KonzaTheme.extendedColors
    Surface(
        onClick = onOpenTracker,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = job.category.icon(),
                        contentDescription = null,
                        tint = job.category.accentColor(),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${job.category.displayName} • ${job.areaName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                JobStatusPill(status = job.status)
            }

            Text(
                text = job.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = job.workerName ?: "Finding nearest verified pro",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = CurrencyFormatter.formatDateShort(job.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = CurrencyFormatter.formatZmw(job.payableAmountZmw),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (job.status == JobStatus.PAID) {
                        FilledTonalButton(
                            onClick = onOpenReceipt,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Receipt", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
