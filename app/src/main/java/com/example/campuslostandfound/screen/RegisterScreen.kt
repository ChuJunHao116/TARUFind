package com.example.campuslostandfound.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.campuslostandfound.util.LanguageManager
import com.example.campuslostandfound.util.ValidationUtils
import com.example.campuslostandfound.viewmodel.AuthViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel = remember { AuthViewModel() },
    onRegisterSuccess: (String, String, String, String, String) -> Boolean,
    onNavigateToSignIn: () -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var verifiedEmail by remember { mutableStateOf("") }
    var sendCount by remember { mutableStateOf(0) }
    var otpCode by remember { mutableStateOf("") }

    var isOtpSent by remember { mutableStateOf(false) }
    var countdown by remember { mutableStateOf(60) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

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

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clearFocusOnTap(focusManager)
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            }
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = LanguageManager.getString("register"),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabelledTextField(
                        label = "First Name",
                        value = firstName,
                        onValueChange = { firstName = it },
                        placeholder = "e.g. Jayden",
                        isRequired = true,
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    LabelledTextField(
                        label = "Last Name",
                        value = lastName,
                        onValueChange = { lastName = it },
                        placeholder = "e.g. Tan",
                        isRequired = true,
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                LabelledTextField(
                    label = "Student ID",
                    value = studentId,
                    onValueChange = { studentId = it },
                    placeholder = "e.g. 2401111",
                    isRequired = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(14.dp))

                LabelledTextField(
                    label = "Email Address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "student@student.tarc.edu.my",
                    isRequired = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(14.dp))

                LabelledTextField(
                    label = LanguageManager.getString("password"),
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Enter your password",
                    isRequired = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(14.dp))

                LabelledTextField(
                    label = LanguageManager.getString("confirm_password"),
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = "Re-enter password",
                    isRequired = true,
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Permanent OTP input field placed right after Confirm Password
                OtpInputField(
                    value = otpCode,
                    onValueChange = { otpCode = it },
                    onSendClick = {
                        keyboardController?.hide()
                        if (!ValidationUtils.isValidEmail(email)) {
                            errorMessage = "* Please enter a valid email address first."
                        } else {
                            errorMessage = ""
                            scope.launch {
                                val sent = authViewModel.sendOtp(email, "register")
                                if (sent) {
 sendCount++
 otpCode = ""
 errorMessage = ""
                                    successMessage = "OTP sent to $email successfully!"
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
                        val problem = com.example.campuslostandfound.util.Validators.register(firstName, lastName, studentId, email, password, confirmPassword, otpCode)
if (problem != null) {
 errorMessage = problem
 } else {
                            errorMessage = ""
                            successMessage = ""
                            scope.launch {
                                val taken = com.example.campuslostandfound.data.UserRepositoryInstance.duplicateError(studentId, email)
                            if (taken != null) {
                                errorMessage = taken
                                return@launch
                            }
                            val verified = verifiedEmail == email.trim() || authViewModel.verifyOtp(email, otpCode, "register")
                            if (verified) verifiedEmail = email.trim()
                                if (verified) {
                                    val success = onRegisterSuccess(firstName, lastName, studentId, password, email)
                                    if (!success) {
                                        errorMessage = "Registration failed. Check your connection and press Register again."
                                    }
                                } else {
                                    errorMessage = "* Invalid or expired verification code."
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(text = "Register", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (successMessage.isNotEmpty()) {
                    Text(
                        text = successMessage,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = LanguageManager.getString("has_account"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LanguageManager.getString("sign_in"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            keyboardController?.hide()
                            onNavigateToSignIn()
                        }
                    )
                }
            }
        }
    }
}
