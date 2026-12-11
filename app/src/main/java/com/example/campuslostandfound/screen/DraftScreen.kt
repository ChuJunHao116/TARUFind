package com.example.campuslostandfound.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campuslostandfound.viewmodel.DraftViewModel

sealed class DraftScreenRoute {
    object Dashboard : DraftScreenRoute()
    object CreateDraft : DraftScreenRoute()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftRoot(viewModel: DraftViewModel = remember { DraftViewModel() }, onTabSelected: (Int) -> Unit = {}) {
    var currentRoute by remember { mutableStateOf<DraftScreenRoute>(DraftScreenRoute.Dashboard) }
    val drafts by viewModel.drafts.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (currentRoute) {
            is DraftScreenRoute.Dashboard -> {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("My Drafts", fontWeight = FontWeight.Bold) },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    },
                    bottomBar = {
                        IndeedBottomBar(selectedTab = 1, onTabSelected = onTabSelected)
                    },
                    floatingActionButton = {
                        ExtendedFloatingActionButton(
                            onClick = { currentRoute = DraftScreenRoute.CreateDraft },
                            shape = RoundedCornerShape(50.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text("+ Create Draft", fontWeight = FontWeight.SemiBold)
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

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
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 80.dp)
                            ) {
                                items(drafts, key = { it.id }) { draft ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50.dp),
                                                    color = if (draft.type == "LOST") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = draft.type,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (draft.type == "LOST") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "Updated: ${draft.updatedAt}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(text = draft.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(text = "📁 Category: ${draft.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(text = draft.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { /* Resume/Edit action */ },
                                                    shape = RoundedCornerShape(50.dp)
                                                ) {
                                                    Text("Resume / Edit")
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.deleteDraft(draft.id) },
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
            is DraftScreenRoute.CreateDraft -> {
                CreateDraftScreen(
                    viewModel = viewModel,
                    onBack = { currentRoute = DraftScreenRoute.Dashboard }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDraftScreen(
    viewModel: DraftViewModel,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Electronics") }
    var isLost by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Draft", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("‹ Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clearFocusOnTap(androidx.compose.ui.platform.LocalFocusManager.current)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Lost", "Found").forEach { t ->
                    FilterChip(
                        selected = (isLost && t == "Lost") || (!isLost && t == "Found"),
                        onClick = { isLost = (t == "Lost") },
                        label = { Text(t) },
                        shape = RoundedCornerShape(50.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Draft Title") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            errorMessage = "* Draft title cannot be empty."
                        } else {
                            viewModel.saveDraft(
                                title = title,
                                description = description,
                                category = category,
                                type = if (isLost) "LOST" else "FOUND"
                            )
                            onBack()
                        }
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Text("Save Draft", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
