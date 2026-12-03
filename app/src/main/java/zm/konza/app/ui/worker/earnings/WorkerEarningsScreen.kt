package zm.konza.app.ui.worker.earnings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.CurrencyFormatter
import zm.konza.app.ui.worker.WorkerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerEarningsScreen(
    viewModel: WorkerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val worker = state.worker
    val ext = KonzaTheme.extendedColors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Earnings & Ratings", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Net Payout Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KonzaForest
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "TOTAL NET PAYOUT TO MOBILE MONEY",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF86EFAC)
                        )
                        Text(
                            text = CurrencyFormatter.formatZmw(state.totalNetPayoutZmw),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Gross Job Total", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                                Text(CurrencyFormatter.formatZmw(state.totalGrossZmw), style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Konza Commission (${state.platformConfig.commissionPercent}%)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                                Text("- ${CurrencyFormatter.formatZmw(state.totalCommissionZmw)}", style = MaterialTheme.typography.titleSmall, color = Color(0xFFFED7AA), fontWeight = FontWeight.Bold)
                            }
                        }
                        if (worker != null) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                            Text(
                                text = "Payout account: ${worker.mobileMoneyProvider.displayName} • ${worker.mobileMoneyNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFDCFCE7)
                            )
                        }
                    }
                }
            }

            // Per-job Earnings Breakdown
            item {
                Text(
                    text = "Per-Job Payouts (${state.paidJobs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.paidJobs.isEmpty()) {
                item {
                    KonzaEmptyState(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No payouts yet",
                        message = "Complete your first job and once the customer confirms payment, your breakdown appears here."
                    )
                }
            } else {
                items(state.paidJobs, key = { it.id }) { job ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${job.category.displayName} • ${job.areaName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyFormatter.formatDateShort(job.paidAt ?: job.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Job total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(CurrencyFormatter.formatZmw(job.payableAmountZmw), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Commission (${(job.commissionRate * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("- ${CurrencyFormatter.formatZmw(job.commissionAmountZmw)}", style = MaterialTheme.typography.bodySmall, color = ext.copper)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Your Net Payout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = CurrencyFormatter.formatZmw(job.workerPayoutZmw),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ext.verifiedGreen
                                )
                            }
                        }
                    }
                }
            }

            // Ratings & Reviews Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Ratings & Reviews",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (worker != null) {
                        Text(
                            text = "★ ${String.format("%.1f", worker.ratingAverage)} (${worker.ratingCount})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.copper
                        )
                    }
                }
            }

            if (state.reviews.isEmpty()) {
                item {
                    Text(
                        text = "Customer reviews will appear here after completed jobs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.reviews, key = { it.id }) { rev ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder)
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
                                Text(rev.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StarRatingBar(rating = rev.rating, starSize = 16.dp)
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
