package com.example.campuslostandfound.screen

import kotlinx.coroutines.launch
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.model.Item
import com.example.campuslostandfound.util.LanguageManager
import com.example.campuslostandfound.viewmodel.ClaimViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitClaimScreen(
    viewModel: ClaimViewModel,
    currentUserId: String,
    currentUserName: String,
    itemToClaim: Item? = null,
    claimType: String = "CLAIM",
    onBack: () -> Unit
) {
    var itemId by remember { mutableStateOf(itemToClaim?.id?.toString() ?: "item_555") }
    var itemTitle by remember { mutableStateOf(itemToClaim?.title ?: "Lost Item") }
    var ownerId by remember { mutableStateOf(itemToClaim?.reporterStudentId ?: "1234567") }
    var description by remember { mutableStateOf("") }
    var proofUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var photoToRemove by remember { mutableStateOf<Uri?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    val uploadContext = androidx.compose.ui.platform.LocalContext.current
    val uploadScope = androidx.compose.runtime.rememberCoroutineScope()
    var uploading by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf<String?>(null) }
    zoom?.let { ZoomDialog(it) { zoom = null } }
    val scrollState = rememberScrollState()
    val isFoundReport = claimType == "FOUND_REPORT"
    val screenTitle = if (isFoundReport) LanguageManager.getString("report_found") else LanguageManager.getString("submit_claim")

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            proofUris = proofUris + uris
        }
    }

    if (photoToRemove != null) {
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            title = { Text(LanguageManager.getString("remove_attachment")) },
            confirmButton = {
                TextButton(onClick = {
                    proofUris = proofUris.filter { it != photoToRemove }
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
                title = { Text(screenTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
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
            Spacer(modifier = Modifier.height(4.dp))

            // Top locked item info card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isFoundReport) "Reporting Found Item:" else "Claiming Item:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = itemTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Posted by · ID: $ownerId", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 1. Claim Description & Details first
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(LanguageManager.getString("claim_description_label")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            // 2. Proof Photos second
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
                    Text(if (proofUris.isEmpty()) LanguageManager.getString("upload_proof_photos") else "${proofUris.size} ${LanguageManager.getString("photo_attached")}")
                    Text("📁")
                }
            }

            if (proofUris.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    proofUris.forEach { uri ->
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Proof photo",
 contentScale = ContentScale.Crop,
 modifier = Modifier.fillMaxSize().clickable { zoom = uri.toString() }
                            )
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

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Text(LanguageManager.getString("cancel"))
                }
                Button(
                    onClick = {
                        if (description.trim().length !in 10..500) {
                            errorMessage = "* Description must be 10-500 characters."
                        } else {
                            errorMessage = ""
                            if (!uploading) {
    uploading = true
    uploadScope.launch {
        try {
            val urls = uploadFiles(uploadContext, proofUris).joinToString("\n")
            viewModel.submitClaim(
                                itemId = itemId,
                                itemTitle = itemTitle,
                                ownerId = ownerId,
                                proofUrl = urls,
                                description = description.trim(),
                                claimantId = currentUserId,
                                claimantName = currentUserName,
                                type = claimType
                            )
                            onBack()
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
                    Text(if (isFoundReport) LanguageManager.getString("submit_report") else LanguageManager.getString("submit_claim_btn"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
