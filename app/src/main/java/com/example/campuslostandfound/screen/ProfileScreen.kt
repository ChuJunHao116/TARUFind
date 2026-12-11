package com.example.campuslostandfound.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.util.LanguageManager
import com.example.campuslostandfound.util.ValidationUtils
import com.example.campuslostandfound.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class ProfileScreenRoute {
    object Login : ProfileScreenRoute()
    object Register : ProfileScreenRoute()
    object ForgotPassword : ProfileScreenRoute()
    object ProfileDashboard : ProfileScreenRoute()
    object EditProfile : ProfileScreenRoute()
    object ChangePassword : ProfileScreenRoute()
    object ActivityHistory : ProfileScreenRoute()
}

@Composable
fun ProfileRoot(viewModel: AuthViewModel = remember { AuthViewModel() }, onTabSelected: (Int) -> Unit = {}) {
    val currentUser by viewModel.currentUser.collectAsState()
    val initialRoute = remember(currentUser) { if (currentUser == null) ProfileScreenRoute.Login else ProfileScreenRoute.ProfileDashboard }
    val backStack = remember { mutableStateListOf<ProfileScreenRoute>(initialRoute) }

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }
    val pushRoute: (ProfileScreenRoute) -> Unit = { newRoute ->
        backStack.add(newRoute)
    }

    androidx.activity.compose.BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    LaunchedEffect(currentUser) {
        if (currentUser == null && backStack.lastOrNull() !in listOf(ProfileScreenRoute.Login, ProfileScreenRoute.Register, ProfileScreenRoute.ForgotPassword)) {
            backStack.clear()
            backStack.add(ProfileScreenRoute.Login)
        }
    }

    val currentRoute = backStack.lastOrNull() ?: initialRoute

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (currentRoute) {
            is ProfileScreenRoute.Login -> LoginScreen(
                onLoginSuccess = { studentId, pass ->
                    viewModel.login(studentId, pass)
                },
                onNavigateToRegister = {
                    pushRoute(ProfileScreenRoute.Register)
                },
                onNavigateToForgotPassword = {
                    pushRoute(ProfileScreenRoute.ForgotPassword)
                }
            )
            is ProfileScreenRoute.Register -> RegisterScreen(
                authViewModel = viewModel,
                onRegisterSuccess = { fName, lName, studentId, pass, email ->
                    viewModel.register(fName, lName, studentId, pass, email)
                },
                onNavigateToSignIn = {
                    popBack()
                }
            )
            is ProfileScreenRoute.ForgotPassword -> ForgotPasswordScreen(
                authViewModel = viewModel,
                onBack = popBack,
                onResetSuccess = { email, newPass -> viewModel.resetPassword(email, newPass) }
            )
            is ProfileScreenRoute.ProfileDashboard -> ProfileDashboardScreen(
                viewModel = viewModel,
                onNavigate = { route -> pushRoute(route) },
                onLogout = {
                    viewModel.logout()
                    backStack.clear()
                    backStack.add(ProfileScreenRoute.Login)
                },
                onTabSelected = onTabSelected
            )
            is ProfileScreenRoute.EditProfile -> EditProfileScreen(
                viewModel = viewModel,
                onBack = popBack
            )
            is ProfileScreenRoute.ChangePassword -> ChangePasswordScreen(
                viewModel = viewModel,
                onForgot = { pushRoute(ProfileScreenRoute.ForgotPassword) },
                onBack = popBack
            )
            is ProfileScreenRoute.ActivityHistory -> HistoryScreen(onBack = popBack)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    authViewModel: AuthViewModel = remember { AuthViewModel() },
    onBack: () -> Unit,
    onResetSuccess: (String, String) -> Boolean
) {
    var email by remember { mutableStateOf(authViewModel.currentUser.value?.email ?: "") }
    var sendCount by remember { mutableStateOf(0) }
    var otpInput by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) } // 1: Email + OTP, 2: New Password
    var isOtpSent by remember { mutableStateOf(false) }
    var countdown by remember { mutableStateOf(60) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(sendCount) {
        if (isOtpSent) {
            countdown = 59
            while (countdown > 0) {
                delay(1000L)
                countdown--
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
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
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            if (step == 1) {
                Text("Enter your registered Email Address to receive a password reset OTP.", style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(20.dp))

                LabelledTextField(
                    label = "Email Address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "student@student.tarc.edu.my",
                    isRequired = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Permanent OTP input field with Send/Countdown button inside trailingIcon
                OtpInputField(
                    value = otpInput,
                    onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) otpInput = it },
                    onSendClick = {
                        keyboardController?.hide()
                        if (!ValidationUtils.isValidEmail(email)) {
                            errorMessage = "* Please enter a valid email address first."
                        } else {
                            errorMessage = ""
                            scope.launch {
                                val sent = authViewModel.sendOtp(email, "reset_password")
                                if (sent) {
 sendCount++
 otpInput = ""
 errorMessage = ""
                                    successMessage = "OTP sent to $email successfully via Supabase!"
                                    isOtpSent = true
                                } else {
                                    errorMessage = "* Could not send OTP. Wait 60 seconds, then try again."
                                }
                            }
                        }
                    },
                    isSendEnabled = countdown == 60 || countdown == 0,
                    countdown = countdown,
                    label = "OTP Code"
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        keyboardController?.hide()
                        if (!ValidationUtils.isValidEmail(email)) {
                            errorMessage = "* Invalid email address format."
                        } else if (otpInput.length != 6) {
                            errorMessage = "* Please enter the 6-digit verification code."
                        } else {
                            errorMessage = ""
                            successMessage = ""
                            scope.launch {
                                val verified = authViewModel.verifyOtp(email, otpInput, "reset_password")
                                if (verified) {
                                    step = 2
                                } else {
                                    errorMessage = "* Invalid or expired verification code."
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Verify OTP", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text("Create a new secure password (min 6 chars, letters & numbers).", style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(16.dp))
                LabelledTextField(
                    label = "New Password",
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    placeholder = "Min 6 chars (letters & numbers)",
                    isRequired = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        keyboardController?.hide()
                        if (!ValidationUtils.isValidPassword(newPassword)) {
                            errorMessage = "* Password must be at least 6 characters and contain letters and numbers."
                        } else {
                            errorMessage = ""
                            val success = onResetSuccess(email, newPassword)
                            if (success) {
                                onBack()
                            } else {
                                errorMessage = "* Email address not found in database."
                            }
                        }
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Reset Password", fontWeight = FontWeight.SemiBold)
                }
            }

            if (successMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = successMessage, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            }

            if (errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDashboardScreen(
    viewModel: AuthViewModel,
    onNavigate: (ProfileScreenRoute) -> Unit,
    onLogout: () -> Unit,
    onTabSelected: (Int) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    val uploadContext = androidx.compose.ui.platform.LocalContext.current
    val uploadScope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadScope.launch { try {
viewModel.updateProfile(
                firstName = currentUser?.firstName ?: "",
                lastName = currentUser?.lastName ?: "",
                email = currentUser?.email ?: "",
                studentId = currentUser?.studentId ?: "",
                avatarUrl = uploadFiles(uploadContext, listOf(uri)).first()
            )
} catch (e: Exception) { android.widget.Toast.makeText(uploadContext, "Upload failed", android.widget.Toast.LENGTH_SHORT).show() } }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LanguageManager.getString("profile"), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            IndeedBottomBar(selectedTab = 3, onTabSelected = onTabSelected)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.clickable {
                            photoPicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentUser?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentUser?.avatarUrl,
                                    contentDescription = "Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = currentUser?.firstName?.take(1)?.uppercase() ?: "U",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📷", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "${currentUser?.firstName ?: ""} ${currentUser?.lastName ?: ""}".trim().ifEmpty { "User Name" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Student ID: ${currentUser?.studentId?.ifEmpty { "Not Set" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Email: ${currentUser?.email?.ifEmpty { "Not Set" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        ProfileMenuItem(
                            title = "Edit Profile & Details",
                            onClick = { onNavigate(ProfileScreenRoute.EditProfile) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            title = "Change Password",
                            onClick = { onNavigate(ProfileScreenRoute.ChangePassword) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            title = "Activity & Claim History",
                            onClick = { onNavigate(ProfileScreenRoute.ActivityHistory) }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onLogout,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(LanguageManager.getString("sign_out"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(LanguageManager.getString("delete_account"), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account") },
            text = { Text("Are you sure you want to delete your account? All your data will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteAccount()
                    onLogout()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ProfileMenuItem(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(text = "›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    var firstName by remember { mutableStateOf(currentUser?.firstName ?: "") }
    var lastName by remember { mutableStateOf(currentUser?.lastName ?: "") }
    var email by remember { mutableStateOf(currentUser?.email ?: "") }
    var studentId by remember { mutableStateOf(currentUser?.studentId ?: "") }
    var errorMessage by remember { mutableStateOf("") }

    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profile & Details") },
                navigationIcon = {
                    IconButton(onClick = {
                        keyboardController?.hide()
                        onBack()
                    }) {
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
                .padding(16.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { keyboardController?.hide() })
                }
                .verticalScroll(scrollState)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabelledTextField(
                    label = "First Name",
                    value = firstName,
                    onValueChange = { firstName = it },
                    placeholder = "John",
                    isRequired = true,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                LabelledTextField(
                    label = "Last Name",
                    value = lastName,
                    onValueChange = { lastName = it },
                    placeholder = "Doe",
                    isRequired = true,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            LabelledTextField(
                label = "Student ID",
                value = studentId,
                onValueChange = { studentId = it },
                placeholder = "7 digits",
                isRequired = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            LabelledTextField(
                label = "Email Address",
                value = email,
                onValueChange = { email = it },
                placeholder = "student@student.tarc.edu.my",
                isRequired = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true
            )

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    keyboardController?.hide()
                    val problem = com.example.campuslostandfound.util.Validators.profile(firstName, lastName, studentId, email)
if (problem != null) {
 errorMessage = problem
 } else {
                        viewModel.updateProfile(firstName, lastName, email, studentId, currentUser?.avatarUrl ?: "")
                        onBack()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Changes")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    viewModel: AuthViewModel,
    onForgot: () -> Unit,
    onBack: () -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Change Password") },
                navigationIcon = {
                    IconButton(onClick = {
                        keyboardController?.hide()
                        onBack()
                    }) {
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
                .padding(16.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { keyboardController?.hide() })
                }
                .verticalScroll(scrollState)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LabelledTextField(
                label = "Current Password",
                value = oldPass,
                onValueChange = { oldPass = it },
                placeholder = "Enter current password",
                isRequired = true,
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            LabelledTextField(
                label = "New Password",
                value = newPass,
                onValueChange = { newPass = it },
                placeholder = "Min 6 chars (letters & numbers)",
                isRequired = true,
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            TextButton(onClick = onForgot) { Text("Forgot Password?") }
                if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    keyboardController?.hide()
                    if (oldPass.isBlank() || newPass.isBlank()) {
                        message = "* All password fields are required."
                        isError = true
                    } else if (!ValidationUtils.isValidPassword(newPass)) {
                        message = "* Your password must include numbers and letters and be at least 6 characters."
                        isError = true
                    } else {
                        if (viewModel.changePassword(oldPass, newPass)) {
                            message = "Password changed successfully!"
                            isError = false
                        } else {
                            message = "* Failed to update password. Check current password."
                            isError = true
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Update Password")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityHistoryScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val activities by viewModel.activityHistory.collectAsState()
    val claims by viewModel.claimHistory.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Activity & Claim History") },
                navigationIcon = {
                    IconButton(onClick = {
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            ChildHistoryList(activities, claims)
        }
    }
}

@Composable
fun ChildHistoryList(activities: List<com.example.campuslostandfound.model.ActivityRecord>, claims: List<com.example.campuslostandfound.model.ClaimRecord>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("My Posted Items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(activities) { act ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = act.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Type: ${act.type}  •  Date: ${act.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Status: ${act.status}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text("My Claim History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(claims) { claim ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = claim.itemTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Claim Date: ${claim.claimDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Status: ${claim.status}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
