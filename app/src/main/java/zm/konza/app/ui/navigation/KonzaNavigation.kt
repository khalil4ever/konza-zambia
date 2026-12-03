package zm.konza.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.lifecycle.HiltViewModel
import zm.konza.app.domain.model.UserProfile
import zm.konza.app.domain.model.UserRole
import zm.konza.app.domain.repository.AuthRepository
import zm.konza.app.ui.admin.AdminDashboardScreen
import zm.konza.app.ui.auth.AuthScreen
import zm.konza.app.ui.customer.history.CustomerHistoryScreen
import zm.konza.app.ui.customer.home.CustomerHomeScreen
import zm.konza.app.ui.customer.job.LiveJobStatusScreen
import zm.konza.app.ui.customer.profile.CustomerProfileScreen
import zm.konza.app.ui.customer.request.JobRequestScreen
import zm.konza.app.ui.customer.workers.WorkerDetailScreen
import zm.konza.app.ui.customer.workers.WorkerListScreen
import zm.konza.app.ui.worker.dashboard.WorkerDashboardScreen
import zm.konza.app.ui.worker.earnings.WorkerEarningsScreen
import zm.konza.app.ui.worker.registration.WorkerRegistrationScreen
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val currentUser = authRepository.currentUser
}

object Routes {
    const val CUSTOMER_HOME = "customer_home"
    const val CUSTOMER_HISTORY = "customer_history"
    const val CUSTOMER_PROFILE = "customer_profile"
    const val WORKER_LIST = "worker_list?category={category}&query={query}"
    const val WORKER_DETAIL = "worker_detail/{workerId}"
    const val JOB_REQUEST = "job_request?category={category}&workerId={workerId}&nearest={nearest}"
    const val LIVE_JOB = "live_job/{jobId}"

    const val WORKER_DASHBOARD = "worker_dashboard"
    const val WORKER_EARNINGS = "worker_earnings"
    const val WORKER_REGISTRATION = "worker_registration"

    const val ADMIN_DASHBOARD = "admin_dashboard"

    fun workerList(category: String? = null, query: String? = null): String {
        val cat = category.orEmpty()
        val q = Uri.encode(query.orEmpty())
        return "worker_list?category=$cat&query=$q"
    }

    fun workerDetail(workerId: String) = "worker_detail/$workerId"

    fun jobRequest(category: String? = null, workerId: String? = null, nearest: Boolean = false): String {
        return "job_request?category=${category.orEmpty()}&workerId=${workerId.orEmpty()}&nearest=$nearest"
    }

    fun liveJob(jobId: String) = "live_job/$jobId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun KonzaAppRoot(
    initialJobId: String? = null,
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val currentUser by sessionViewModel.currentUser.collectAsStateWithLifecycle(initialValue = null)

    if (currentUser == null) {
        Box(modifier = modifier) {
            AuthScreen()
        }
    } else {
        AuthenticatedShell(
            user = currentUser!!,
            initialJobId = initialJobId,
            modifier = modifier
        )
    }
}

@Composable
private fun AuthenticatedShell(
    user: UserProfile,
    initialJobId: String?,
    modifier: Modifier = Modifier
) {
    // Re-create NavController cleanly when active role switches (Customer / Worker / Admin)
    key(user.role) {
        val navController = rememberNavController()
        val startDestination = when (user.role) {
            UserRole.CUSTOMER -> Routes.CUSTOMER_HOME
            UserRole.WORKER -> Routes.WORKER_DASHBOARD
            UserRole.ADMIN -> Routes.ADMIN_DASHBOARD
        }

        LaunchedEffect(initialJobId) {
            if (!initialJobId.isNullOrBlank() && user.role == UserRole.CUSTOMER) {
                navController.navigate(Routes.liveJob(initialJobId))
            }
        }

        val bottomTabs = when (user.role) {
            UserRole.CUSTOMER -> listOf(
                BottomNavTab(Routes.CUSTOMER_HOME, "Home", Icons.Rounded.Home),
                BottomNavTab(Routes.CUSTOMER_HISTORY, "My Jobs", Icons.Rounded.ReceiptLong),
                BottomNavTab(Routes.CUSTOMER_PROFILE, "Profile", Icons.Rounded.Person)
            )
            UserRole.WORKER -> listOf(
                BottomNavTab(Routes.WORKER_DASHBOARD, "Jobs", Icons.Rounded.Work),
                BottomNavTab(Routes.WORKER_EARNINGS, "Earnings", Icons.Rounded.AccountBalanceWallet)
            )
            UserRole.ADMIN -> emptyList()
        }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = bottomTabs.any { it.route == currentRoute }

        Scaffold(
            modifier = modifier,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(tab.icon, contentDescription = tab.label)
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                enterTransition = {
                    fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(240),
                        initialOffset = { it / 8 }
                    )
                },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) + slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(220),
                        targetOffset = { it / 8 }
                    )
                }
            ) {
                // CUSTOMER GRAPH
                composable(Routes.CUSTOMER_HOME) {
                    CustomerHomeScreen(
                        onOpenCategory = { cat -> navController.navigate(Routes.workerList(category = cat.name)) },
                        onOpenSearch = { q -> navController.navigate(Routes.workerList(query = q)) },
                        onSendNearest = { cat ->
                            navController.navigate(Routes.jobRequest(category = cat.name, nearest = true))
                        },
                        onOpenWorkerDetail = { wid -> navController.navigate(Routes.workerDetail(wid)) },
                        onOpenLiveJob = { jid -> navController.navigate(Routes.liveJob(jid)) }
                    )
                }

                composable(
                    route = Routes.WORKER_LIST,
                    arguments = listOf(
                        navArgument("category") { type = NavType.StringType; defaultValue = "" },
                        navArgument("query") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { entry ->
                    val cat = entry.arguments?.getString("category").orEmpty().ifBlank { null }
                    val query = entry.arguments?.getString("query").orEmpty().ifBlank { null }
                    WorkerListScreen(
                        initialCategory = cat,
                        initialQuery = query,
                        onBack = { navController.popBackStack() },
                        onOpenWorkerDetail = { wid -> navController.navigate(Routes.workerDetail(wid)) },
                        onSendNearest = { c ->
                            navController.navigate(Routes.jobRequest(category = c.name, nearest = true))
                        }
                    )
                }

                composable(
                    route = Routes.WORKER_DETAIL,
                    arguments = listOf(navArgument("workerId") { type = NavType.StringType })
                ) { entry ->
                    val wid = entry.arguments?.getString("workerId").orEmpty()
                    WorkerDetailScreen(
                        workerId = wid,
                        onBack = { navController.popBackStack() },
                        onRequestWorker = { id, cat ->
                            navController.navigate(Routes.jobRequest(category = cat.name, workerId = id, nearest = false))
                        }
                    )
                }

                composable(
                    route = Routes.JOB_REQUEST,
                    arguments = listOf(
                        navArgument("category") { type = NavType.StringType; defaultValue = "" },
                        navArgument("workerId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("nearest") { type = NavType.BoolType; defaultValue = false }
                    )
                ) { entry ->
                    val cat = entry.arguments?.getString("category").orEmpty().ifBlank { null }
                    val wid = entry.arguments?.getString("workerId").orEmpty().ifBlank { null }
                    val nearest = entry.arguments?.getBoolean("nearest") ?: false
                    JobRequestScreen(
                        categoryName = cat,
                        workerId = wid,
                        nearest = nearest,
                        onBack = { navController.popBackStack() },
                        onJobCreated = { newJobId ->
                            navController.navigate(Routes.liveJob(newJobId)) {
                                popUpTo(Routes.CUSTOMER_HOME) { inclusive = false }
                            }
                        }
                    )
                }

                composable(
                    route = Routes.LIVE_JOB,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { entry ->
                    val jobId = entry.arguments?.getString("jobId").orEmpty()
                    LiveJobStatusScreen(
                        jobId = jobId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CUSTOMER_HISTORY) {
                    CustomerHistoryScreen(
                        onOpenLiveJob = { jid -> navController.navigate(Routes.liveJob(jid)) },
                        onRequestNewJob = {
                            navController.navigate(Routes.jobRequest(nearest = true))
                        }
                    )
                }

                composable(Routes.CUSTOMER_PROFILE) {
                    CustomerProfileScreen(
                        onOpenWorkerRegistration = { navController.navigate(Routes.WORKER_REGISTRATION) },
                        onOpenAdminConsole = { navController.navigate(Routes.ADMIN_DASHBOARD) }
                    )
                }

                // WORKER GRAPH
                composable(Routes.WORKER_DASHBOARD) {
                    WorkerDashboardScreen(
                        onOpenRegistration = { navController.navigate(Routes.WORKER_REGISTRATION) }
                    )
                }

                composable(Routes.WORKER_EARNINGS) {
                    WorkerEarningsScreen()
                }

                composable(Routes.WORKER_REGISTRATION) {
                    WorkerRegistrationScreen(
                        onBack = { navController.popBackStack() },
                        onRegistrationComplete = {
                            navController.navigate(Routes.WORKER_DASHBOARD) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                // ADMIN GRAPH (strictly protected inside AdminDashboardScreen too)
                composable(Routes.ADMIN_DASHBOARD) {
                    AdminDashboardScreen()
                }
            }
        }
    }
}
