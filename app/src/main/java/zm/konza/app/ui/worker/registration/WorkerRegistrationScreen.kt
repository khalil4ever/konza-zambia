package zm.konza.app.ui.worker.registration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import zm.konza.app.core.designsystem.*
import zm.konza.app.domain.model.PaymentMethod
import zm.konza.app.domain.model.ServiceCategory
import zm.konza.app.ui.worker.WorkerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkerRegistrationScreen(
    onBack: (() -> Unit)? = null,
    onRegistrationComplete: () -> Unit,
    viewModel: WorkerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = KonzaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }

    var name by remember(state.user?.name) { mutableStateOf(state.user?.name.orEmpty()) }
    var phone by remember(state.user?.phone) { mutableStateOf(state.user?.phone.orEmpty()) }
    var bio by remember { mutableStateOf("") }
    var startingPrice by remember { mutableStateOf("200") }
    var profilePhotoUrl by remember { mutableStateOf("") }
    var nrcPhotoUrl by remember { mutableStateOf("") }
    var pastPhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedTrades by remember { mutableStateOf(setOf(ServiceCategory.PLUMBER)) }
    var selectedAreas by remember { mutableStateOf(setOf("kabulonga", "woodlands")) }
    var momoProvider by remember { mutableStateOf(PaymentMethod.AIRTEL_MONEY) }
    var momoNumber by remember(state.user?.phone) { mutableStateOf(state.user?.phone.orEmpty()) }
    var isSubmitting by remember { mutableStateOf(false) }

    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.uploadImage(uri, "public") { url -> profilePhotoUrl = url }
        }
    }
    val nrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.uploadImage(uri, "kyc") { url -> nrcPhotoUrl = url }
        }
    }
    val pastJobPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.uploadImage(uri, "public") { url -> pastPhotos = (pastPhotos + url).take(4) }
        }
    }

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
                title = { Text("Worker Verification Setup", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.warningContainer,
                border = BorderStroke(1.dp, ext.warningAmber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ext.warningAmber)
                    Text(
                        text = "Your account stays Pending until Konza Ops verifies your NRC and work photos. Only Verified workers appear to customers.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Personal Details
            Text("1. Your Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name (as on Zambian NRC)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Short experience summary") },
                placeholder = { Text("e.g. 6 years fixing geysers, pipes, and borehole pumps across Lusaka.") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = startingPrice,
                onValueChange = { startingPrice = it.filter { c -> c.isDigit() }.take(5) },
                label = { Text("Starting price (ZMW)") },
                prefix = { Text("K ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Photos & NRC KYC
            Text("2. Identity & Past Work Photos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        profilePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (profilePhotoUrl.isBlank()) "Profile Photo" else "Photo Added ✓", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        nrcPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (nrcPhotoUrl.isBlank()) "Upload NRC *" else "NRC Added ✓", maxLines = 1)
                }
            }

            if (state.isDemoMode && nrcPhotoUrl.isBlank()) {
                TextButton(
                    onClick = {
                        profilePhotoUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&q=75"
                        nrcPhotoUrl = "https://images.unsplash.com/photo-1589829085413-56de8ae18c73?w=600&q=75"
                        pastPhotos = listOf("https://images.unsplash.com/photo-1585704032915-c3400ca199e7?w=600&q=75")
                    }
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Attach Sample Demo NRC & Work Photos")
                }
            }

            OutlinedButton(
                onClick = {
                    pastJobPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Past Job Photos (${pastPhotos.size}/4)")
            }

            if (pastPhotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pastPhotos) { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "Past job sample",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            // Trades selection
            Text("3. Your Trade(s)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceCategory.entries.forEach { cat ->
                    val selected = cat in selectedTrades
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedTrades = if (selected && selectedTrades.size > 1) {
                                selectedTrades - cat
                            } else {
                                selectedTrades + cat
                            }
                        },
                        label = { Text(cat.displayName) },
                        leadingIcon = { Icon(cat.icon(), contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            // Working areas in Lusaka
            Text("4. Lusaka Areas You Cover", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.areas.forEach { area ->
                    val selected = area.id in selectedAreas
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedAreas = if (selected && selectedAreas.size > 1) {
                                selectedAreas - area.id
                            } else {
                                selectedAreas + area.id
                            }
                        },
                        label = { Text(area.name) }
                    )
                }
            }

            // Mobile Money Payout Details
            Text("5. Mobile Money Payout Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = momoProvider == method,
                        onClick = { momoProvider = method },
                        label = { Text(method.displayName, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            OutlinedTextField(
                value = momoNumber,
                onValueChange = { momoNumber = it },
                label = { Text("${momoProvider.displayName} payout number") },
                supportingText = {
                    Text("After each job, Konza deducts ${state.platformConfig.commissionPercent}% commission and pays the rest here.")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            KonzaPrimaryButton(
                text = "Submit for Konza Verification",
                onClick = {
                    isSubmitting = true
                    viewModel.registerWorker(
                        name = name,
                        phone = phone,
                        photoUrl = profilePhotoUrl,
                        nrcPhotoUrl = nrcPhotoUrl,
                        trades = selectedTrades.toList(),
                        workingAreaIds = selectedAreas.toList(),
                        pastJobPhotos = pastPhotos,
                        startingPriceZmw = startingPrice.toIntOrNull() ?: 200,
                        bio = bio,
                        mobileMoneyProvider = momoProvider,
                        mobileMoneyNumber = momoNumber,
                        onSuccess = {
                            isSubmitting = false
                            onRegistrationComplete()
                        }
                    )
                    isSubmitting = false
                },
                loading = isSubmitting,
                icon = Icons.Rounded.VerifiedUser,
                useCopperAccent = true,
                modifier = Modifier.navigationBarsPadding()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
