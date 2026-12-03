package zm.konza.app.ui.customer.request

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import zm.konza.app.core.designsystem.*
import zm.konza.app.domain.model.ServiceCategory
import zm.konza.app.ui.customer.JobRequestViewModel
import zm.konza.app.ui.customer.home.AreaPickerBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobRequestScreen(
    categoryName: String?,
    workerId: String?,
    nearest: Boolean,
    onBack: () -> Unit,
    onJobCreated: (String) -> Unit,
    viewModel: JobRequestViewModel = hiltViewModel()
) {
    LaunchedEffect(categoryName, workerId, nearest) {
        viewModel.configureRequest(categoryName, workerId, nearest)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = KonzaTheme.extendedColors
    var showAreaSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.createdJobId) {
        state.createdJobId?.let { id -> onJobCreated(id) }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachPhoto(uri)
        }
    }

    val selectedAreaName = state.areas.firstOrNull { it.id == state.selectedAreaId }?.name ?: "Kabulonga"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isNearestDispatch && state.selectedWorker == null) {
                            "Send Nearest Pro"
                        } else {
                            "Request a Job"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected worker OR nearest dispatch banner
            if (state.selectedWorker != null) {
                val w = state.selectedWorker!!
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WorkerAvatar(name = w.name, photoUrl = w.photoUrl, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(w.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                VerifiedBadge(compact = true)
                            }
                            Text(
                                text = "Starting from K ${w.startingPriceZmw}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = viewModel::clearSelectedWorkerForNearest) {
                            Text("Nearest")
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.copperContainer,
                    border = BorderStroke(1.dp, ext.copper.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.NearMe, contentDescription = null, tint = ext.copper)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nearest Verified Pro Dispatch",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ext.onCopperContainer
                            )
                            Text(
                                text = "We automatically match the closest available verified ${state.selectedCategory.displayName.lowercase()} in $selectedAreaName.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Trade selection chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Service type",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ServiceCategory.entries) { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.onCategorySelected(cat) },
                            label = { Text(cat.displayName) },
                            leadingIcon = {
                                Icon(cat.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            // First-request customer name & address (ONLY prompted prominently if not saved yet!)
            if (state.needsFirstTimeDetails) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonPinCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "First request details (saved for next time)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = state.customerName,
                            onValueChange = viewModel::onCustomerNameChanged,
                            label = { Text("Your name") },
                            placeholder = { Text("e.g. Mwangala Zulu") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.customerAddress,
                            onValueChange = viewModel::onCustomerAddressChanged,
                            label = { Text("House / plot address & gate landmark") },
                            placeholder = { Text("e.g. Plot 18, Leopards Hill Rd, green gate") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Location & Contact",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = state.customerAddress,
                            onValueChange = viewModel::onCustomerAddressChanged,
                            label = { Text("House / plot address") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Lusaka area selector
            Surface(
                onClick = { showAreaSheet = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Neighborhood", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$selectedAreaName, Lusaka", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Issue description
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChanged,
                label = { Text("What needs fixing?") },
                placeholder = { Text("Describe the issue clearly (e.g. kitchen tap leaking, breaker tripping, car won't start)...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Estimated budget (ZMW)
            OutlinedTextField(
                value = state.estimatedBudgetInput,
                onValueChange = viewModel::onBudgetChanged,
                label = { Text("Estimated budget (ZMW)") },
                prefix = { Text("K ", fontWeight = FontWeight.Bold) },
                supportingText = { Text("Final price is agreed on site before work begins. You pay only after it's fixed.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Optional photo upload (compressed on-device)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Photos of the issue (optional, up to 3)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.attachedPhotoUrls.size < 3) {
                        TextButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !state.isUploadingPhoto
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isUploadingPhoto) "Compressing..." else "Add photo")
                        }
                    }
                }

                if (state.attachedPhotoUrls.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.attachedPhotoUrls) { url ->
                            Box(modifier = Modifier.size(86.dp)) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Attached problem photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { viewModel.removePhoto(url) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            KonzaGuaranteeStrip(
                subtitle = "Zero upfront charge. Inspect the finished repair before confirming mobile money payment."
            )

            state.errorMessage?.let { err ->
                Surface(
                    color = ext.dangerContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            KonzaPrimaryButton(
                text = "Request Verified ${state.selectedCategory.displayName}",
                onClick = viewModel::submitJobRequest,
                loading = state.isSubmitting,
                icon = Icons.Rounded.CheckCircle,
                useCopperAccent = true,
                modifier = Modifier.navigationBarsPadding()
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAreaSheet) {
        AreaPickerBottomSheet(
            areas = state.areas,
            selectedAreaId = state.selectedAreaId,
            onSelect = {
                viewModel.onAreaSelected(it.id)
                showAreaSheet = false
            },
            onDismiss = { showAreaSheet = false }
        )
    }
}
