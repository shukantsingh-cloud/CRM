package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.UserEntity
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.DetailRoute
import com.example.ui.viewmodel.HvacViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InfinityHvacTheme {
                InfinityHvacRootApp()
            }
        }
    }
}

private data class NavDestination(
    val section: AppSection,
    val label: String,
    val icon: ImageVector
)

private fun navDestinationsForRole(role: String): List<NavDestination> = when (role) {
    "owner" -> listOf(
        NavDestination(AppSection.OWNER_OVERVIEW, "Overview", Icons.Default.Dashboard),
        NavDestination(AppSection.OWNER_SALES, "Sales", Icons.Default.BusinessCenter),
        NavDestination(AppSection.OWNER_TECH, "Tech", Icons.Default.Engineering),
        NavDestination(AppSection.ATTENDANCE, "Attendance", Icons.Default.AccessTimeFilled),
        NavDestination(AppSection.ISSUES, "Issues", Icons.Default.ReportProblem)
    )
    "technician" -> listOf(
        NavDestination(AppSection.TECH_WORKBENCH, "Site Jobs", Icons.Default.BuildCircle),
        NavDestination(AppSection.ATTENDANCE, "Attendance", Icons.Default.AccessTimeFilled),
        NavDestination(AppSection.ISSUES, "Issues", Icons.Default.ReportProblem)
    )
    "sales" -> listOf(
        NavDestination(AppSection.SALES_LEADS, "Sales", Icons.Default.BusinessCenter),
        NavDestination(AppSection.ATTENDANCE, "Attendance", Icons.Default.AccessTimeFilled),
        NavDestination(AppSection.ISSUES, "Issues", Icons.Default.ReportProblem)
    )
    else -> listOf(
        NavDestination(AppSection.ATTENDANCE, "Attendance", Icons.Default.AccessTimeFilled)
    )
}

@Composable
fun InfinityHvacRootApp(
    viewModel: HvacViewModel = viewModel()
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val activeSection by viewModel.activeSection.collectAsStateWithLifecycle()
    val detailRoute by viewModel.detailRoute.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val popupAlert by viewModel.popupAlert.collectAsStateWithLifecycle()
    val preselectedIssueJobId by viewModel.issuePreselectedJobId.collectAsStateWithLifecycle()

    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val technicians by viewModel.technicians.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
    val allSalesLeads by viewModel.allSalesLeads.collectAsStateWithLifecycle()
    val allJobs by viewModel.allJobs.collectAsStateWithLifecycle()
    val allSiteIssues by viewModel.allSiteIssues.collectAsStateWithLifecycle()
    val allHandovers by viewModel.allHandoverReports.collectAsStateWithLifecycle()
    val allMachineUnits by viewModel.allMachineUnits.collectAsStateWithLifecycle()
    val allDailyLogs by viewModel.allDailyLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    val currentSession = session
    if (currentSession == null) {
        LoginScreen(
            loginError = loginError,
            isOnline = isOnline,
            onClearError = { viewModel.clearLoginError() },
            onSignIn = { id, pass, role, mobileMode ->
                viewModel.signIn(id, pass, role, mobileMode)
            }
        )
        return
    }

    val currentUser = currentSession.user
    val navItems = remember(currentUser.role) { navDestinationsForRole(currentUser.role) }
    val todayDateKey = remember { viewModel.repository.todayDateKey() }

    // System Back integration for custom navigation state
    BackHandler(enabled = viewModel.canNavigateBack()) {
        viewModel.navigateBack()
    }

    // Shared LazyListState for live scroll-depth dual-color background wash
    val listState = rememberLazyListState()
    val scrollProgress by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
            (listState.firstVisibleItemIndex.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
        }
    }
    val dataDepth by remember(allJobs.size, allSalesLeads.size, allSiteIssues.size, allAttendance.size) {
        derivedStateOf {
            val totalRecords = allJobs.size + allSalesLeads.size + allSiteIssues.size + allAttendance.size
            (totalRecords / 20f).coerceIn(0f, 1f)
        }
    }

    val pageTitle = when (val detail = detailRoute) {
        is DetailRoute.SalesLeadDetail -> if (detail.readOnlyInspector) "Inspect Sales Profile" else "Sales Site Survey"
        is DetailRoute.JobDetail -> if (detail.readOnlyInspector) "Inspect Job & Handover" else "Site Job Workbench"
        null -> activeSection.label
    }

    val showBackButton = detailRoute != null || activeSection != viewModel.defaultSectionForRole(currentUser.role)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        InfinityWashBackground(
            scrollProgress = scrollProgress,
            dataDepth = dataDepth
        ) {
            if (isWide) {
                // Desktop / Tablet 256dp Fixed Left Sidebar + Main Pane
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    DesktopSidebar(
                        currentUser = currentUser,
                        navItems = navItems,
                        activeSection = activeSection,
                        onSelectSection = { viewModel.navigateToSection(it) },
                        onSignOut = { viewModel.signOut() }
                    )
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            Column {
                                ThermalAccentBar(height = 4.dp)
                                OfflineBanner(visible = !isOnline)
                                AppTopHeader(
                                    title = pageTitle,
                                    currentUser = currentUser,
                                    showBack = showBackButton,
                                    showLogo = false,
                                    onBack = { viewModel.navigateBack() },
                                    onSignOut = { viewModel.signOut() }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            ActiveContentRouter(
                                currentUser = currentUser,
                                activeSection = activeSection,
                                detailRoute = detailRoute,
                                allUsers = allUsers,
                                technicians = technicians,
                                allAttendance = allAttendance,
                                allSalesLeads = allSalesLeads,
                                allJobs = allJobs,
                                allSiteIssues = allSiteIssues,
                                allHandovers = allHandovers,
                                allMachineUnits = allMachineUnits,
                                allDailyLogs = allDailyLogs,
                                todayDateKey = todayDateKey,
                                preselectedIssueJobId = preselectedIssueJobId,
                                listState = listState,
                                viewModel = viewModel,
                                onExportLeadZip = { viewModel.exportSalesLeadZip(context, it) },
                                onExportJobZip = { viewModel.exportJobZip(context, it) }
                            )
                        }
                    }
                }
            } else {
                // Mobile-First Shell: Sticky Top Header + Bottom NavigationBar
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            ThermalAccentBar(height = 4.dp)
                            OfflineBanner(visible = !isOnline)
                            AppTopHeader(
                                title = pageTitle,
                                currentUser = currentUser,
                                showBack = showBackButton,
                                showLogo = true,
                                onBack = { viewModel.navigateBack() },
                                onSignOut = { viewModel.signOut() }
                            )
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color.White.copy(alpha = 0.97f),
                            tonalElevation = 4.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = detailRoute == null && activeSection == item.section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateToSection(item.section) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = when (currentUser.role) {
                                            "owner" -> Obsidian900
                                            "sales" -> SolarRed
                                            else -> Azure700
                                        },
                                        selectedTextColor = when (currentUser.role) {
                                            "owner" -> Obsidian900
                                            "sales" -> SolarRed
                                            else -> Azure700
                                        },
                                        indicatorColor = when (currentUser.role) {
                                            "owner" -> Slate200
                                            "sales" -> SolarRedSoft
                                            else -> Azure50
                                        }
                                    ),
                                    modifier = Modifier.testTag("bottom_nav_${item.section.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        ActiveContentRouter(
                            currentUser = currentUser,
                            activeSection = activeSection,
                            detailRoute = detailRoute,
                            allUsers = allUsers,
                            technicians = technicians,
                            allAttendance = allAttendance,
                            allSalesLeads = allSalesLeads,
                            allJobs = allJobs,
                            allSiteIssues = allSiteIssues,
                            allHandovers = allHandovers,
                            allMachineUnits = allMachineUnits,
                            allDailyLogs = allDailyLogs,
                            todayDateKey = todayDateKey,
                            preselectedIssueJobId = preselectedIssueJobId,
                            listState = listState,
                            viewModel = viewModel,
                            onExportLeadZip = { viewModel.exportSalesLeadZip(context, it) },
                            onExportJobZip = { viewModel.exportJobZip(context, it) }
                        )
                    }
                }
            }
        }
    }

    SuccessPopupDialog(
        title = popupAlert?.title,
        message = popupAlert?.message,
        onDismiss = { viewModel.dismissPopup() }
    )
}

@Composable
private fun AppTopHeader(
    title: String,
    currentUser: UserEntity,
    showBack: Boolean,
    showLogo: Boolean,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("global_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_description),
                            tint = Obsidian900
                        )
                    }
                }
                if (showLogo) {
                    InfinityEmblem(size = 32.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Obsidian900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${currentUser.fullName} · ${currentUser.role.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = stringResource(R.string.sign_out_cta),
                    tint = SolarRed
                )
            }
        }
    }
}

@Composable
private fun DesktopSidebar(
    currentUser: UserEntity,
    navItems: List<NavDestination>,
    activeSection: AppSection,
    onSelectSection: (AppSection) -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .width(256.dp)
            .fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ThermalAccentBar(height = 4.dp)
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfinityEmblem(size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                InfinityWordmark(compact = true)
            }
            HorizontalDivider(color = Slate200)
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                navItems.forEach { item ->
                    val selected = activeSection == item.section
                    val activeColor = when (currentUser.role) {
                        "owner" -> Obsidian900
                        "sales" -> SolarRed
                        else -> Azure700
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) activeColor else Color.Transparent)
                            .clickable { onSelectSection(item.section) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else Slate600,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) Color.White else Obsidian900,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = Slate200)
            Column(modifier = Modifier.padding(14.dp)) {
                Text(currentUser.fullName, style = MaterialTheme.typography.titleSmall, color = Obsidian900)
                Text("@${currentUser.username}", style = MonoTabularStyle, color = Slate500)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SolarRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", color = SolarRed)
                }
            }
        }
    }
}

@Composable
private fun ActiveContentRouter(
    currentUser: UserEntity,
    activeSection: AppSection,
    detailRoute: DetailRoute?,
    allUsers: List<com.example.data.local.UserEntity>,
    technicians: List<com.example.data.local.UserEntity>,
    allAttendance: List<com.example.data.local.AttendanceEntity>,
    allSalesLeads: List<com.example.data.local.SalesLeadEntity>,
    allJobs: List<com.example.data.local.JobEntity>,
    allSiteIssues: List<com.example.data.local.SiteIssueEntity>,
    allHandovers: List<com.example.data.local.JobHandoverReportEntity>,
    allMachineUnits: List<com.example.data.local.JobMachineUnitEntity>,
    allDailyLogs: List<com.example.data.local.JobDailyLogEntity>,
    todayDateKey: String,
    preselectedIssueJobId: Long?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    viewModel: HvacViewModel,
    onExportLeadZip: (Long) -> Unit,
    onExportJobZip: (Long) -> Unit
) {
    when (val detail = detailRoute) {
        is DetailRoute.SalesLeadDetail -> {
            SalesLeadDetailScreen(
                leadId = detail.leadId,
                readOnlyInspector = detail.readOnlyInspector,
                viewModel = viewModel
            )
            return
        }
        is DetailRoute.JobDetail -> {
            JobWorkbenchScreen(
                jobId = detail.jobId,
                currentUser = currentUser,
                readOnlyInspector = detail.readOnlyInspector,
                viewModel = viewModel
            )
            return
        }
        null -> Unit
    }

    when (activeSection) {
        AppSection.OWNER_OVERVIEW -> OwnerOverviewScreen(
            allJobs = allJobs,
            allAttendance = allAttendance,
            allIssues = allSiteIssues,
            allSalesLeads = allSalesLeads,
            technicians = technicians,
            todayDateKey = todayDateKey,
            listState = listState,
            onNavigateSection = { viewModel.navigateToSection(it) },
            onCreateJob = { code, title, client, phone, email, site, addr, prio, due, techId, notes ->
                viewModel.createJob(code, title, client, phone, email, site, addr, prio, due, techId, notes)
            },
            onNotify = { viewModel.showToast(it) }
        )

        AppSection.OWNER_SALES -> OwnerSalesDataScreen(
            allUsers = allUsers,
            allSalesLeads = allSalesLeads,
            listState = listState,
            onInspectLead = { viewModel.openSalesLeadDetail(it, readOnlyInspector = true) },
            onDownloadLeadZip = onExportLeadZip
        )

        AppSection.OWNER_TECH -> OwnerTechnicianDataScreen(
            allUsers = allUsers,
            technicians = technicians,
            allJobs = allJobs,
            allMachineUnits = allMachineUnits,
            allDailyLogs = allDailyLogs,
            allHandovers = allHandovers,
            listState = listState,
            onAssignTechnician = { jobId, techId -> viewModel.assignJobTechnician(jobId, techId) },
            onInspectJob = { viewModel.openJobDetail(it, readOnlyInspector = true) },
            onDownloadJobZip = onExportJobZip
        )

        AppSection.TECH_WORKBENCH -> TechnicianDashboardScreen(
            currentUser = currentUser,
            allUsers = allUsers,
            allJobs = allJobs,
            allMachineUnits = allMachineUnits,
            allHandovers = allHandovers,
            listState = listState,
            onOpenJob = { viewModel.openJobDetail(it, readOnlyInspector = false) }
        )

        AppSection.SALES_LEADS -> SalesDashboardScreen(
            currentUser = currentUser,
            allLeads = allSalesLeads,
            listState = listState,
            onOpenLead = { viewModel.openSalesLeadDetail(it, readOnlyInspector = false) },
            onCreateLead = { name, phone, email, site, addr, notes, amount, stage ->
                viewModel.createOrUpdateLead(
                    existing = null,
                    customerName = name,
                    customerPhone = phone,
                    customerEmail = email,
                    siteName = site,
                    siteAddress = addr,
                    requirementNotes = notes,
                    estimatedAmount = amount,
                    status = stage,
                    lat = null,
                    lng = null
                )
            },
            onNotify = { viewModel.showToast(it) }
        )

        AppSection.ATTENDANCE -> AttendanceScreen(
            currentUser = currentUser,
            allUsers = allUsers,
            allAttendance = allAttendance,
            todayDateKey = todayDateKey,
            listState = listState,
            onCheckIn = { lat, lng, notes -> viewModel.performCheckIn(lat, lng, notes) },
            onCheckOut = { lat, lng, notes -> viewModel.performCheckOut(lat, lng, notes) },
            onNotify = { viewModel.showToast(it) }
        )

        AppSection.ISSUES -> SiteIssuesScreen(
            currentUser = currentUser,
            allUsers = allUsers,
            allJobs = allJobs,
            allIssues = allSiteIssues,
            preselectedJobId = preselectedIssueJobId,
            listState = listState,
            onClearPreselectedJob = { viewModel.clearPreselectedIssueJob() },
            onReportIssue = { jobId, title, desc, sev, photo, video, voice ->
                viewModel.reportSiteIssue(jobId, title, desc, sev, photo, video, voice)
            },
            onUpdateIssue = { id, status, notes -> viewModel.updateSiteIssue(id, status, notes) },
            onNotify = { viewModel.showToast(it) }
        )
    }
}
