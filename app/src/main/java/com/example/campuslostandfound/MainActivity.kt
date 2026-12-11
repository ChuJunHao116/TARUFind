package com.example.campuslostandfound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.campuslostandfound.model.DraftItem
import com.example.campuslostandfound.viewmodel.AuthViewModel
import com.example.campuslostandfound.screen.ProfileRoot
import com.example.campuslostandfound.screen.ItemRoot
import com.example.campuslostandfound.screen.NotificationRoot
import com.example.campuslostandfound.screen.ManageRoot
import com.example.campuslostandfound.ui.theme.CampusLostAndFoundTheme
import com.example.campuslostandfound.util.SessionManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusLostAndFoundTheme {
                val context = LocalContext.current
                com.example.campuslostandfound.util.Nearby.start(context)
                com.example.campuslostandfound.util.NearbyPermissions()
                val authViewModel = remember { AuthViewModel() }
                var isLoggedIn by remember { mutableStateOf(SessionManager.isLoggedIn(context)) }
                var selectedTab by remember { mutableStateOf(0) }
                var draftToEdit by remember { mutableStateOf<DraftItem?>(null) }

                var ready by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    SessionManager.getLoggedInId(context)?.let {
                        com.example.campuslostandfound.data.UserRepositoryInstance.restoreSession(it)
                    }
                    ready = true
                }
                if (!ready) return@CampusLostAndFoundTheme
                val currentUser by authViewModel.currentUser.collectAsState()
                LaunchedEffect(Unit) {
                    if (!SessionManager.isLoggedIn(context)) {
                        authViewModel.logout()
                    }
                }

                if (!isLoggedIn) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        ProfileRoot(viewModel = authViewModel, onTabSelected = { selectedTab = it })
                    }

                    LaunchedEffect(currentUser) {
                        if (currentUser != null) {
                            SessionManager.setLoggedInId(context, currentUser!!.studentId)
                            selectedTab = 0
                            isLoggedIn = true
                        } else {
                            SessionManager.clearSession(context)
                            isLoggedIn = false
                        }
                    }
                } else {
                    androidx.activity.compose.BackHandler(enabled = selectedTab != 0) {
                        selectedTab = 0
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when (selectedTab) {
                            0 -> ItemRoot(
                                draftToEdit = draftToEdit,
                                onDraftConsumed = { draftToEdit = null },
                                onTabSelected = { selectedTab = it }
                            )
                            1 -> ManageRoot(
                                onEditDraft = { draft ->
                                    draftToEdit = draft
                                    selectedTab = 0
                                },
                                onTabSelected = { selectedTab = it }
                            )
                            2 -> NotificationRoot(onTabSelected = { selectedTab = it })
                            3 -> ProfileRoot(viewModel = authViewModel, onTabSelected = { selectedTab = it })
                        }
                    }

                    LaunchedEffect(currentUser) {
                        if (currentUser == null) {
                            SessionManager.clearSession(context)
                            isLoggedIn = false
                        }
                    }
                }
            }
        }
    }
}
