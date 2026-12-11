package com.example.campuslostandfound.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.campuslostandfound.model.DraftItem
import com.example.campuslostandfound.viewmodel.ClaimViewModel
import com.example.campuslostandfound.viewmodel.DraftViewModel
import com.example.campuslostandfound.viewmodel.ItemViewModel
import kotlinx.coroutines.launch

sealed class ManageScreenRoute {
    object Dashboard : ManageScreenRoute()
    object SubmitClaim : ManageScreenRoute()
    object CacheSettings : ManageScreenRoute()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageRoot(
    onEditDraft: (DraftItem) -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val backStack = remember { mutableStateListOf<ManageScreenRoute>(ManageScreenRoute.Dashboard) }
    var selectedManageTab by remember { mutableStateOf(0) } // 0: Saved, 1: Claims, 2: Drafts
    var selectedClaimSubTab by remember { mutableStateOf(0) } // 0: My Requests, 1: Received

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }
    val pushRoute: (ManageScreenRoute) -> Unit = { newRoute ->
        backStack.add(newRoute)
    }

    androidx.activity.compose.BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val claimViewModel = remember { ClaimViewModel() }
    val draftViewModel: DraftViewModel = viewModel()
    val itemViewModel = remember { ItemViewModel() }

    val claims by claimViewModel.claims.collectAsState()
    val drafts by draftViewModel.drafts.collectAsState()
    val allItems by itemViewModel.items.collectAsState()
    val favouriteIds by itemViewModel.favouriteItemIds.collectAsState()
    val savedItems = allItems.filter { favouriteIds.contains(it.id) }

    val currentUserId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty() // Current logged in student ID

    val currentRoute = backStack.lastOrNull() ?: ManageScreenRoute.Dashboard

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (currentRoute) {
            is ManageScreenRoute.Dashboard -> {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Manage & Activity", fontWeight = FontWeight.Bold) },
                            actions = {
                                IconButton(onClick = { pushRoute(ManageScreenRoute.CacheSettings) }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Offline & Cache Settings")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    },
                    bottomBar = {
                        IndeedBottomBar(selectedTab = 1, onTabSelected = onTabSelected)
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    ) {
                        // Horizontal Pill Tabs for Saved / Claims / Drafts
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Saved (${savedItems.size})", "Status", "Drafts (${drafts.size})").forEachIndexed { index, tabTitle ->
                                Button(
                                    onClick = { selectedManageTab = index },
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedManageTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (selectedManageTab == index) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(tabTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (selectedManageTab) {
                            0 -> {
                                // Saved Favourites
                                if (savedItems.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("🔖", style = MaterialTheme.typography.headlineLarge)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("No favourite items saved yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 80.dp)
                                    ) {
                                        items(savedItems, key = { it.id }) { item ->
                                            ItemCard(
                                                item = item,
                                                isBookmarked = true,
                                                onToggleBookmark = { itemViewModel.toggleFavourite(item.id) },
                                                onItemClick = { /* Click to view */ }
                                            )
                                        }
                                    }
                                }
                            }
                            1 -> {
                                // Claims Sub-tab: My Requests vs Received
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("My Requests", "Received Requests").forEachIndexed { subIdx, subTitle ->
                                            OutlinedButton(
                                                onClick = { selectedClaimSubTab = subIdx },
                                                shape = RoundedCornerShape(50.dp),
                                                modifier = Modifier.weight(1f).height(36.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = if (selectedClaimSubTab == subIdx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    contentColor = if (selectedClaimSubTab == subIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            ) {
                                                Text(subTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (selectedClaimSubTab == 0) {
                                        // My Requests
                                        val myRequests = claims.filter { it.claimantId == currentUserId }
                                        if (myRequests.isEmpty()) {
                                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                Text("No claim requests submitted yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                contentPadding = PaddingValues(bottom = 80.dp)
                                            ) {
                                                items(myRequests) { claim ->
                                                    Card(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(16.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                    ) {
                                                        Column(modifier = Modifier.padding(16.dp)) {
                                                            Text(text = claim.itemTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(text = "Description: ${claim.description}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Text(text = statusText(claim.type, claim.status), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                            Text(text = "Requested: ${claim.requestDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                                            if (!claim.proofImageUrl.isNullOrBlank()) {
                                                                Spacer(modifier = Modifier.height(8.dp))
                                                                PhotoGrid(claim.proofImageUrl)
                                                            }

                                                            Spacer(modifier = Modifier.height(10.dp))
                                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                if (claim.status == "Pending") {
                                                                    OutlinedButton(
                                                                        onClick = { claimViewModel.cancelClaim(claim.id) },
                                                                        shape = RoundedCornerShape(50.dp)
                                                                    ) {
                                                                        Text("Cancel")
                                                                    }
                                                                }
                                                                if (claim.status == "Approved") {
                                                                    Button(
                                                                        onClick = { claimViewModel.confirmCollection(claim.id) },
                                                                        shape = RoundedCornerShape(50.dp)
                                                                    ) {
                                                                        Text("Confirm Collection")
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        // Received Claims
                                        val receivedClaims = claims.filter { it.ownerId == currentUserId }
                                        if (receivedClaims.isEmpty()) {
                                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                Text("No received claims for your items.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                contentPadding = PaddingValues(bottom = 80.dp)
                                            ) {
                                                items(receivedClaims) { claim ->
                                                    Card(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(16.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                    ) {
                                                        Column(modifier = Modifier.padding(16.dp)) {
                                                            Text(text = "Item: ${claim.itemTitle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(text = "Claimant: ${claim.claimantName} (ID: ${claim.claimantId})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            Text(text = "Proof/Desc: ${claim.description}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Text(text = statusText(claim.type, claim.status), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                                                            if (!claim.proofImageUrl.isNullOrBlank()) {
                                                                Spacer(modifier = Modifier.height(8.dp))
                                                                PhotoGrid(claim.proofImageUrl)
                                                            }

                                                            Spacer(modifier = Modifier.height(10.dp))
                                                            if (claim.status == "Pending") {
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    Button(
                                                                        onClick = { claimViewModel.approveClaim(claim.id) },
                                                                        shape = RoundedCornerShape(50.dp)
                                                                    ) {
                                                                        Text(if (claim.type == "FOUND_REPORT") "Yes, it's mine" else "Approve")
                                                                    }
                                                                    OutlinedButton(
                                                                        onClick = { claimViewModel.rejectClaim(claim.id) },
                                                                        shape = RoundedCornerShape(50.dp),
                                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                                    ) {
                                                                        Text(if (claim.type == "FOUND_REPORT") "Not my item" else "Reject")
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            2 -> {
                                // Drafts Sub-tab
                                if (drafts.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("📝", style = MaterialTheme.typography.headlineLarge)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("No saved drafts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 80.dp)
                                    ) {
                                        items(drafts, key = { it.id }) { draft ->
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50.dp),
                                                            color = if (draft.type == "LOST") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Text(
                                                                text = draft.type,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50.dp),
                                                                color = if (draft.isSynced) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                                                            ) {
                                                                Text(
                                                                    text = if (draft.isSynced) "Synced" else "Pending Sync",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                            Text(text = draft.updatedAt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(text = draft.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(text = "Category: ${draft.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(
                                                            onClick = { onEditDraft(draft) },
                                                            shape = RoundedCornerShape(50.dp)
                                                        ) {
                                                            Text("Edit")
                                                        }
                                                        OutlinedButton(
                                                            onClick = { draftViewModel.deleteDraft(draft.id) },
                                                            shape = RoundedCornerShape(50.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                        ) {
                                                            Text("Delete")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is ManageScreenRoute.SubmitClaim -> {
                SubmitClaimScreen(
                    viewModel = claimViewModel,
                    currentUserId = currentUserId,
                    currentUserName = (com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.firstName ?: "Student"),
                    onBack = popBack
                )
            }
            is ManageScreenRoute.CacheSettings -> {
                OfflineCacheSettingsScreen(
                    viewModel = draftViewModel,
                    onBack = popBack
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineCacheSettingsScreen(
    viewModel: DraftViewModel = viewModel(),
    onBack: () -> Unit
) {
    val cacheSize by viewModel.cacheSize.collectAsState()
    val syncStatus by viewModel.offlineSyncStatus.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Offline & Cache Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Local Cache Size: $cacheSize", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Offline Sync Status: $syncStatus",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (syncStatus.startsWith("Pending")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.clearLocalCache()
                    scope.launch {
                        snackbarHostState.showSnackbar("Local cache cleared successfully")
                    }
                },
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Clear Local Cache", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    viewModel.syncOfflineData()
                    scope.launch {
                        snackbarHostState.showSnackbar("Offline data synchronized with Supabase")
                    }
                },
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Sync Offline Data", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun statusText(type: String, status: String): String {
    val found = type == "FOUND_REPORT"
    val label = when (status) {
        "Pending" -> "Pending Request"
        "Approved" -> if (found) "Confirmed" else "Approved"
        "Rejected" -> if (found) "Not My Item" else "Rejected"
        "Completed" -> if (found) "Returned" else "Collected"
        else -> status
    }
    return (if (found) "Found Report: " else "Claim Request: ") + label
}
