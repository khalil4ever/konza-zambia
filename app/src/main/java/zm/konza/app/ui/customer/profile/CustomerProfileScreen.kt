package zm.konza.app.ui.customer.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zm.konza.app.core.designsystem.*
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.core.util.WhatsAppHelper
import zm.konza.app.data.local.ThemePreference
import zm.konza.app.domain.model.UserRole
import zm.konza.app.ui.customer.CustomerProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    onOpenWorkerRegistration: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    viewModel: CustomerProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val user = state.user
    val context = LocalContext.current
    val ext = KonzaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }

    var nameInput by remember(user?.name) { mutableStateOf(user?.name.orEmpty()) }
    var addressInput by remember(user?.address) { mutableStateOf(user?.address.orEmpty()) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Profile & Support", fontWeight = FontWeight.Bold) }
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
            // Account Summary Card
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
                            name = user?.name?.ifBlank { "Konza User" } ?: "K",
                            photoUrl = user?.photoUrl,
                            size = 56.dp
                        )
                        Column {
                            Text(
                                text = user?.name?.ifBlank { "Customer Account" } ?: "Guest",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = PhoneValidator.formatDisplay(user?.phone.orEmpty()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        label = { Text("Saved Lusaka house / plot address") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    KonzaPrimaryButton(
                        text = "Save Details",
                        onClick = {
                            viewModel.updateProfile(
                                name = nameInput,
                                address = addressInput,
                                areaId = user?.defaultAreaId ?: "kabulonga"
                            )
                        },
                        icon = Icons.Rounded.Save
                    )
                }
            }

            // Help / WhatsApp Support Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.guaranteeBackground,
                border = BorderStroke(1.dp, ext.verifiedGreen.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ext.guaranteeText)
                        Column {
                            Text("Need help with a job?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ext.guaranteeText)
                            Text("Lusaka support team • 07:00 – 21:00 daily", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = {
                            WhatsAppHelper.openWhatsAppChat(
                                context,
                                WhatsAppHelper.KONZA_SUPPORT_PHONE,
                                "Hi Konza Support, I need help with my account (${user?.phone.orEmpty()})."
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Chat on WhatsApp Support", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Dark Mode / Theme Switcher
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
                    Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = state.themePreference == pref,
                                onClick = { viewModel.setTheme(pref) },
                                label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Become a Konza Worker CTA
            Surface(
                onClick = onOpenWorkerRegistration,
                shape = RoundedCornerShape(18.dp),
                color = ext.copperContainer,
                border = BorderStroke(1.dp, ext.copper.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Engineering, contentDescription = null, tint = ext.copper, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Are you a skilled tradesperson?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ext.onCopperContainer)
                        Text("Register as a Verified Konza Pro & earn via Airtel/MTN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ext.onCopperContainer)
                }
            }

            // Admin Console shortcut if Admin role
            if (user?.role == UserRole.ADMIN) {
                KonzaPrimaryButton(
                    text = "Open Admin Console",
                    onClick = onOpenAdminConsole,
                    icon = Icons.Rounded.AdminPanelSettings
                )
            }

            // Demo role switcher for quick multi-role testing
            if (state.isDemoMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Switch Demo Role", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.switchDemoRole(UserRole.WORKER) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Worker View") }
                            OutlinedButton(
                                onClick = { viewModel.switchDemoRole(UserRole.ADMIN) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Admin View") }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = viewModel::signOut,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }
}
