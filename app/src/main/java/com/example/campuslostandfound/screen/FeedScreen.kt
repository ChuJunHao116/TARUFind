package com.example.campuslostandfound.screen

import kotlinx.coroutines.launch
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.R
import com.example.campuslostandfound.model.Category
import com.example.campuslostandfound.model.Conversation
import com.example.campuslostandfound.model.DraftItem
import com.example.campuslostandfound.model.Item
import com.example.campuslostandfound.util.LanguageManager
import com.example.campuslostandfound.viewmodel.ClaimViewModel
import com.example.campuslostandfound.viewmodel.DraftViewModel
import com.example.campuslostandfound.viewmodel.ItemViewModel
import com.example.campuslostandfound.viewmodel.NotificationViewModel

sealed class ItemScreenRoute {
    object Feed : ItemScreenRoute()
    data class Detail(val item: Item) : ItemScreenRoute()
    data class ChatDetail(val conversation: Conversation) : ItemScreenRoute()
    data class SubmitClaim(val item: Item, val claimType: String) : ItemScreenRoute()
    data class PostItem(val draftToEdit: DraftItem? = null) : ItemScreenRoute()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemRoot(
    viewModel: ItemViewModel = remember { ItemViewModel() },
    draftToEdit: DraftItem? = null,
    onDraftConsumed: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val initialRoute = remember(draftToEdit) {
        if (draftToEdit != null) ItemScreenRoute.PostItem(draftToEdit) else ItemScreenRoute.Feed
    }
    val backStack = remember { mutableStateListOf<ItemScreenRoute>(initialRoute) }

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }
    val pushRoute: (ItemScreenRoute) -> Unit = { newRoute ->
        backStack.add(newRoute)
    }

    androidx.activity.compose.BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    LaunchedEffect(draftToEdit) {
        if (draftToEdit != null) {
            pushRoute(ItemScreenRoute.PostItem(draftToEdit))
            onDraftConsumed()
        }
    }

    val notificationViewModel = remember { NotificationViewModel() }
    val claimViewModel = remember { ClaimViewModel() }
    val messages by notificationViewModel.messages.collectAsState()

    val currentRoute = backStack.lastOrNull() ?: ItemScreenRoute.Feed

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val route = currentRoute) {
            is ItemScreenRoute.Feed -> FeedScreen(
                viewModel = viewModel,
                onItemClick = { item -> pushRoute(ItemScreenRoute.Detail(item)) },
                onNewPost = { pushRoute(ItemScreenRoute.PostItem(null)) },
                onTabSelected = onTabSelected
            )
            is ItemScreenRoute.Detail -> ItemDetailScreen(
                item = route.item,
                onBack = popBack,
                onStartChat = { conv -> pushRoute(ItemScreenRoute.ChatDetail(conv)) },
                onSubmitClaim = { item, type -> pushRoute(ItemScreenRoute.SubmitClaim(item, type)) },
                onUpdateStatus = { id, status -> viewModel.setStatus(id, status) }
            )
            is ItemScreenRoute.SubmitClaim -> SubmitClaimScreen(
                viewModel = claimViewModel,
                currentUserId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty(),
                currentUserName = (com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.firstName ?: "Student"),
                itemToClaim = route.item,
                claimType = route.claimType,
                onBack = popBack
            )
            is ItemScreenRoute.ChatDetail -> ChatDetailScreen(
                conversation = route.conversation,
                messages = messages,
                onBack = popBack,
                onSendMediaMessage = { text, type, media, file ->
                    notificationViewModel.sendMediaMessage(
                        recipientId = route.conversation.studentId,
                        recipientName = route.conversation.contactName,
                        text = text,
                        itemTitle = route.conversation.itemTitle,
                        messageType = type,
                        mediaUrl = media,
                        fileName = file
                    )
                }
            )
            is ItemScreenRoute.PostItem -> PostItemScreen(
                viewModel = viewModel,
                draftToEdit = route.draftToEdit,
                onClose = popBack
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: ItemViewModel,
    onItemClick: (Item) -> Unit,
    onNewPost: () -> Unit,
    onTabSelected: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var selectedTypeFilter by remember { mutableStateOf("All") } // All, Lost, Found
    var isCategoryExpanded by remember { mutableStateOf(false) } // Collapsible category filter
    val scrollState = rememberScrollState()

    val arrowRotation by animateFloatAsState(
        targetValue = if (isCategoryExpanded) 180f else 0f,
        label = "categoryArrow"
    )

    val allItems by viewModel.items.collectAsState()
    val favouriteIds by viewModel.favouriteItemIds.collectAsState()

    val filteredItems = remember(query, selectedCategory, selectedTypeFilter, allItems) {
        viewModel.getFilteredItems(query, selectedCategory?.name).filter { item ->
            when (selectedTypeFilter) {
                "Lost" -> item.itemType == "Lost"
                "Found" -> item.itemType == "Found"
                else -> true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LanguageManager.getString("welcome"), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            IndeedBottomBar(selectedTab = 0, onTabSelected = onTabSelected)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewPost,
                shape = RoundedCornerShape(50.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(LanguageManager.getString("post_item"), fontWeight = FontWeight.SemiBold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .clearFocusOnTap(androidx.compose.ui.platform.LocalFocusManager.current)
                .padding(horizontal = 16.dp)
        ) {
            // 1. Dedicated Full-Width Search Bar on its own line
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                    supportingText = { if (query.length >= 50) Text("Search is limited to 50 characters.") },
                placeholder = { Text(LanguageManager.getString("search_placeholder")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Collapsible "Category" header with fixed-size rotating arrow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isCategoryExpanded = !isCategoryExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LanguageManager.getString("category"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(arrowRotation),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (isCategoryExpanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(LanguageManager.getString("all_categories")) },
                        shape = RoundedCornerShape(50.dp)
                    )
                    viewModel.categories.forEach { c ->
                        FilterChip(
                            selected = selectedCategory?.name == c.name,
                            onClick = { selectedCategory = c },
                            label = { Text(c.name) },
                            shape = RoundedCornerShape(50.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Type filter tabs (All / Lost / Found)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Lost", "Found").forEach { tab ->
                    val tabText = when (tab) {
                        "Lost" -> LanguageManager.getString("lost")
                        "Found" -> LanguageManager.getString("found")
                        else -> LanguageManager.getString("all")
                    }
                    Button(
                        onClick = { selectedTypeFilter = tab },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTypeFilter == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selectedTypeFilter == tab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(tabText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = LanguageManager.getString("recommended_items"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", style = MaterialTheme.typography.headlineLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(LanguageManager.getString("no_items_found"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        ItemCard(
                            item = item,
                            isBookmarked = favouriteIds.contains(item.id),
                            onToggleBookmark = { viewModel.toggleFavourite(item.id) },
                            onItemClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ItemCard(
    item: Item,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onItemClick: () -> Unit
) {
    val isLost = item.itemType.equals("Lost", ignoreCase = true)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onItemClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Small Lost / Found badge at top-left
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (isLost) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = item.itemType,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLost) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Item Name (Bold Title)
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Location
                    Text(
                        text = "📍 ${item.locationName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category chip & Post time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = item.dateReported,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostItemScreen(
    viewModel: ItemViewModel,
    draftToEdit: DraftItem? = null,
    onClose: () -> Unit
) {
    var title by remember { mutableStateOf(draftToEdit?.title ?: "") }
    var locationName by remember { mutableStateOf(draftToEdit?.locationName ?: "") }
    var description by remember { mutableStateOf(draftToEdit?.description ?: "") }
    var itemType by remember { mutableStateOf(if (draftToEdit?.type == "FOUND") "Found" else "Lost") }
    var categoryName by remember { mutableStateOf(draftToEdit?.category ?: "Electronics") }

    var photoUris by remember {
        mutableStateOf<List<Uri>>(
            draftToEdit?.photoUris?.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() } ?: emptyList()
        )
    }

    var photoToRemove by remember { mutableStateOf<Uri?>(null) }
    var catMenu by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var draftSavedMessage by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val uploadContext = androidx.compose.ui.platform.LocalContext.current
    val uploadScope = androidx.compose.runtime.rememberCoroutineScope()
    var uploading by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf<String?>(null) }
    zoom?.let { ZoomDialog(it) { zoom = null } }
    val draftViewModel: DraftViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val postArrowRotation by animateFloatAsState(
        targetValue = if (catMenu) 180f else 0f,
        label = "postArrow"
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoUris = photoUris + uris
        }
    }

    if (photoToRemove != null) {
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            title = { Text(LanguageManager.getString("remove_attachment")) },
            confirmButton = {
                TextButton(onClick = {
                    photoUris = photoUris.filter { it != photoToRemove }
                    photoToRemove = null
                }) {
                    Text(LanguageManager.getString("remove"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToRemove = null }) {
                    Text(LanguageManager.getString("cancel"))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LanguageManager.getString("post_an_item"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        keyboardController?.hide()
                        onClose()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        keyboardController?.hide()
                        draftToEdit?.let { draftViewModel.deleteDraft(it.id) }
                        draftViewModel.saveDraft(
                            title = title.ifBlank { "Untitled Draft" },
                            description = description,
                            category = categoryName,
                            type = itemType.uppercase(),
                            locationName = locationName,
                            imageUrl = photoUris.firstOrNull()?.toString(),
                            photoUris = photoUris.map { it.toString() }
                        )
                        draftSavedMessage = true
                    }) {
                        Text(LanguageManager.getString("save_draft"), fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            onClose()
                        },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) {
                        Text(LanguageManager.getString("cancel"))
                    }
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            val problem = com.example.campuslostandfound.util.Validators.item(title, locationName, description, photoUris.size)
if (problem != null) {
 errorMessage = problem
 } else {
                                errorMessage = ""
                                if (!uploading) {
    uploading = true
    uploadScope.launch {
        try {
            val urls = uploadFiles(uploadContext, photoUris).joinToString("\n")
            viewModel.postItem(
                                    title = title.trim(),
                                    description = description.trim(),
                                    locationName = locationName.trim(),
                                    itemType = itemType,
                                    categoryName = categoryName,
                                    imageUrl = urls,
                                    reporterStudentId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty()
                                )
                                if (draftToEdit != null) {
                                    draftViewModel.deleteDraft(draftToEdit.id)
                                }
                                onClose()
        } catch (e: Exception) {
            errorMessage = "Upload failed: ${e.message}"
        }
        uploading = false
    }
}
                            }
                        },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) {
                        Text(LanguageManager.getString("post_item"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clearFocusOnTap(androidx.compose.ui.platform.LocalFocusManager.current)
                .verticalScroll(scrollState)
                .imePadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Lost and Found separate selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Lost", "Found").forEach { t ->
                    val tabLabel = if (t == "Lost") LanguageManager.getString("lost") else LanguageManager.getString("found")
                    FilterChip(
                        selected = itemType == t,
                        onClick = { itemType = t },
                        label = { Text(tabLabel) },
                        shape = RoundedCornerShape(50.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(LanguageManager.getString("item_name")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = locationName,
                onValueChange = { locationName = it },
                label = { Text("Last seen location") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(LanguageManager.getString("description")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Category Dropdown
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { catMenu = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category: $categoryName", style = MaterialTheme.typography.bodyLarge)
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(postArrowRotation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DropdownMenu(
                    expanded = catMenu,
                    onDismissRequest = { catMenu = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    val categories = listOf(
                        "Electronics",
                        "ID Cards & Documents",
                        "Keys & Wallets",
                        "Books & Stationery",
                        "Clothing & Accessories",
                        "Others"
                    )
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                categoryName = cat
                                catMenu = false
                            }
                        )
                    }
                }
            }

            // Multiple Photo Picker Button
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (photoUris.isEmpty()) LanguageManager.getString("upload_photo") else "${photoUris.size} ${LanguageManager.getString("photo_attached")}")
                    Text("📁")
                }
            }

            // Compact Grid/Row Thumbnail Cards with remove '×' button
            if (photoUris.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    photoUris.forEach { uri ->
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Attached photo",
 contentScale = ContentScale.Crop,
 modifier = Modifier.fillMaxSize().clickable { zoom = uri.toString() }
                            )
                            // Remove '×' button overlay
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .clickable { photoToRemove = uri }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("×", color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (draftSavedMessage) {
                Text(text = "✓ Saved to Drafts successfully!", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
