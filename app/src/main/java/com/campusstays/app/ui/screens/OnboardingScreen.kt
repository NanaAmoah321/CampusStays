package com.campusstays.app.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.data.UserProfile
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.DropdownField
import com.campusstays.app.ui.components.SectionLabel
import com.campusstays.app.ui.components.SelectChip
import com.campusstays.app.ui.theme.Ink
import com.campusstays.app.ui.theme.Tan
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.withTimeout

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

/** Mode switcher for Authentication: Sign In (existing students) vs Sign Up (new students). */
enum class AuthMode { SIGN_IN, SIGN_UP }

/**
 * Onboarding & Authentication Screen Composable.
 * Features:
 * - Material 3 TabRow mode switcher (Sign In vs. Sign Up)
 * - Password field with visibility toggle
 * - Forgot Password reset dialog using Firebase Auth
 * - Firebase Authentication (createUserWithEmailAndPassword / signInWithEmailAndPassword)
 * - Room DB persistence (`user_profile` table) with `isOnboarded = true`
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(vm: AppViewModel, onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Active authentication mode
    var authMode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var signupRole by remember { mutableStateOf("") }

    // Credentials & Password visibility
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Sign Up Profile Fields
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var campus by remember { mutableStateOf(UNIVERSITIES.first()) }
    var preferredType by remember { mutableStateOf("Hostel") }
    var year by remember { mutableStateOf("2026/27 Academic Year") }
    var budget by remember { mutableStateOf("6000") }
    var maxWalk by remember { mutableStateOf("15") }

    // Loading & Error States
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Forgot Password Dialog State
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var isSendingReset by remember { mutableStateOf(false) }
    var resetDialogError by remember { mutableStateOf<String?>(null) }

    // Form Validation Checks
    val normalizedEmail = email.trim().lowercase(Locale.ROOT)
    val validEmail = android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()
    val isSignInValid = validEmail && password.isNotBlank()
    val isSignUpValid = signupRole.isNotBlank() && validEmail &&
            password.length >= 6 &&
            name.isNotBlank() && phone.length == 10 && phone.all { it in '0'..'9' } &&
            campus.isNotBlank() &&
            budget.isNotBlank() && budget.all { it.isDigit() } &&
            maxWalk.isNotBlank() && maxWalk.all { it.isDigit() }

    val isFormValid = if (authMode == AuthMode.SIGN_IN) isSignInValid else isSignUpValid

    // Main Firebase Auth Handler
    fun handleAuthSubmit() {
        if (isLoading || !isFormValid) return
        isLoading = true
        errorMessage = null

        scope.launch {
            var firebaseAuthSucceeded = false
            val trimmedEmail = normalizedEmail
            val submittingMode = authMode
            val requestedRole = signupRole

            try {
                val auth = FirebaseAuth.getInstance()

                // Only the Firebase credential request is time-limited. Local Room writes
                // and background cloud synchronization must not be part of this timeout.
                val authenticatedUser = withTimeout(15_000L) {
                    if (submittingMode == AuthMode.SIGN_UP) {
                        auth.createUserWithEmailAndPassword(trimmedEmail, password).await().user
                    } else {
                        auth.signInWithEmailAndPassword(trimmedEmail, password).await().user
                    }
                } ?: throw IllegalStateException("Firebase did not return an authenticated user")

                firebaseAuthSucceeded = true
                val uid = authenticatedUser.uid

                if (submittingMode == AuthMode.SIGN_UP) {
                    val newProfile = UserProfile(
                        id = 1,
                        name = name.trim().ifEmpty { trimmedEmail.substringBefore("@") },
                        role = requestedRole,
                        accountUid = uid,
                        newListingAlerts = requestedRole == "student",
                        email = trimmedEmail,
                        phone = phone,
                        campus = campus,
                        preferredType = preferredType,
                        lookingFor = year.trim().ifEmpty { "2026/27 Academic Year" },
                        maxBudget = budget.toIntOrNull() ?: 8000,
                        maxWalkMinutes = maxWalk.toIntOrNull() ?: 15,
                        isOnboarded = true
                    )
                    vm.saveProfile(newProfile)

                    when (val roleResult = vm.chooseRole(requestedRole)) {
                        is com.campusstays.app.data.RoleCreationResult.Success ->
                            Log.i("CampusStaysAuth", "New account role saved for UID $uid")
                        is com.campusstays.app.data.RoleCreationResult.AlreadyExists ->
                            Log.i("CampusStaysAuth", "Existing server role preserved: ${roleResult.existingRole}")
                        is com.campusstays.app.data.RoleCreationResult.Failure ->
                            Log.e("CampusStaysAuth", "Account created but role setup needs retry", roleResult.cause)
                    }
                    Toast.makeText(context, "Welcome, ${newProfile.name}!", Toast.LENGTH_SHORT).show()
                } else {
                    val existing = vm.getProfile()
                    val sameUidProfile = existing?.takeIf { it.accountUid == uid }
                    val sameEmailProfile = existing?.takeIf {
                        it.accountUid.isBlank() && it.email.equals(trimmedEmail, ignoreCase = true)
                    }
                    val profileToSave = sameUidProfile?.copy(
                        email = trimmedEmail,
                        isOnboarded = true
                    ) ?: UserProfile(
                        id = 1,
                        name = authenticatedUser.displayName?.takeIf { it.isNotBlank() }
                            ?: trimmedEmail.substringBefore("@").replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
                            },
                        email = trimmedEmail,
                        phone = sameEmailProfile?.phone.orEmpty(),
                        campus = sameEmailProfile?.campus ?: UNIVERSITIES.first(),
                        preferredType = sameEmailProfile?.preferredType ?: "Hostel",
                        lookingFor = sameEmailProfile?.lookingFor ?: "2026/27 Academic Year",
                        maxBudget = sameEmailProfile?.maxBudget ?: 8000,
                        maxWalkMinutes = sameEmailProfile?.maxWalkMinutes ?: 15,
                        role = "",
                        accountUid = uid,
                        isOnboarded = true
                    )
                    vm.saveProfile(profileToSave)
                    Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
                }

                onFinished()
            } catch (e: TimeoutCancellationException) {
                Log.w("CampusStaysAuth", "Firebase authentication request timed out", e)
                errorMessage = "Couldn't reach Firebase. Check your internet connection and try again. Previously signed-in users can reopen the app to restore their session."
            } catch (e: FirebaseAuthInvalidUserException) {
                Log.w("CampusStaysAuth", "Sign-in rejected: account does not exist", e)
                errorMessage = "No account found with this email address. Please sign up."
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Log.w("CampusStaysAuth", "Authentication rejected: invalid credentials", e)
                errorMessage = "Invalid credentials. Please check your password or email."
            } catch (e: FirebaseAuthUserCollisionException) {
                Log.w("CampusStaysAuth", "Sign-up rejected: email is already in use", e)
                errorMessage = "An account with this email already exists. Please sign in."
            } catch (e: FirebaseNetworkException) {
                Log.w("CampusStaysAuth", "Firebase authentication requires an internet connection", e)
                errorMessage = "An internet connection is required for this sign-in or registration. If you already have an active session on this device, close and reopen CampusStays to restore it."
            } catch (e: Exception) {
                Log.e("CampusStaysAuth", "Authentication/account setup failed", e)
                if (firebaseAuthSucceeded && FirebaseAuth.getInstance().currentUser != null) {
                    Toast.makeText(
                        context,
                        "Your account is authenticated. Some profile setup needs retrying.",
                        Toast.LENGTH_LONG
                    ).show()
                    onFinished()
                } else {
                    errorMessage = e.localizedMessage ?: "Authentication failed. Please try again."
                }
            } finally {
                isLoading = false
            }
        }
    }


    // Forgot Password Reset Handler
    fun handleSendPasswordReset() {
        val targetEmail = resetEmail.trim()
        if (targetEmail.isBlank() || !targetEmail.contains("@") || isSendingReset) return
        isSendingReset = true
        resetDialogError = null

        scope.launch {
            try {
                FirebaseAuth.getInstance().sendPasswordResetEmail(targetEmail).await()
                showForgotPasswordDialog = false
                snackbarHostState.showSnackbar("Password reset email sent to $targetEmail")
            } catch (_: FirebaseAuthInvalidUserException) {
                resetDialogError = "No account found with this email address."
            } catch (e: Exception) {
                resetDialogError = e.localizedMessage ?: "Failed to send reset email. Please try again."
            } finally {
                isSendingReset = false
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                // Welcome Header Icon & Title
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Tan),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.School,
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = if (authMode == AuthMode.SIGN_IN) "Welcome Back to Campus Stays" else "Welcome to Campus Stays",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (authMode == AuthMode.SIGN_IN)
                        "Sign in to access your saved hostels, preferences, and recommendations."
                    else
                        "Choose your account type to get started.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Requirement 1: Sign In / Sign Up Mode Switcher TabRow
                TabRow(
                    selectedTabIndex = if (authMode == AuthMode.SIGN_IN) 0 else 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Tab(
                        selected = authMode == AuthMode.SIGN_IN,
                        onClick = {
                            authMode = AuthMode.SIGN_IN
                            errorMessage = null
                        },
                        text = { Text("Sign In", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = authMode == AuthMode.SIGN_UP,
                        onClick = {
                            authMode = AuthMode.SIGN_UP
                            errorMessage = null
                        },
                        text = { Text("Sign Up", fontWeight = FontWeight.SemiBold) }
                    )
                }

                Spacer(Modifier.height(4.dp))

                if (authMode == AuthMode.SIGN_UP) {
                    SectionLabel("Account type")
                    listOf("student" to "Find accommodation and roommates", "caretaker" to "Publish and manage accommodation").forEach { (type, description) ->
                        OutlinedCard(onClick = { signupRole = type }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = if (signupRole == type) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = signupRole == type, onClick = { signupRole = type })
                                Column {
                                    Text(if (type == "student") "I'm a Student" else "I'm a Caretaker", fontWeight = FontWeight.Bold)
                                    Text(description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                if (authMode == AuthMode.SIGN_IN || signupRole.isNotBlank()) {
                // Credentials Fields (Email & Password - Common to both modes)
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    placeholder = { Text("you@example.com") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Mail, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                // Requirement 2: Password Field with Visibility Toggle
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    placeholder = { Text("Enter your password") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        val description = if (passwordVisible) "Hide password" else "Show password"
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = image, contentDescription = description)
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (authMode == AuthMode.SIGN_UP && password.isNotEmpty() && password.length < 6) {
                    Text(
                        text = "Password must be at least 6 characters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Requirement 3: "Forgot Password?" Button (Sign In Mode)
                if (authMode == AuthMode.SIGN_IN) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                resetEmail = email
                                resetDialogError = null
                                showForgotPasswordDialog = true
                            }
                        ) {
                            Text("Forgot Password?")
                        }
                    }
                }

                // Sign Up Profile Fields (Conditionally rendered in Sign Up mode)
                if (authMode == AuthMode.SIGN_UP) {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel("Personal Information")

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g. Abena Darko") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch in '0'..'9' }.take(10) },
                        label = { Text("Phone Number") },
                        placeholder = { Text("0241234567") },
                        supportingText = { Text("Enter exactly 10 digits") },
                        isError = phone.isNotEmpty() && phone.length != 10,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))
                    if (signupRole == "student") {
                    SectionLabel("School & Housing Preferences")

                    Text(
                        "Your School / University",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DropdownField(
                        value = campus,
                        options = UNIVERSITIES,
                        label = { it },
                        onSelect = { campus = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        "Preferred Housing Type",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Hostel", "Room", "Apartment", "Studio").forEach { t ->
                            SelectChip(t, preferredType == t) { preferredType = t }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = budget,
                            onValueChange = { budget = it.filter(Char::isDigit) },
                            label = { Text("Max Budget (GH₵/yr)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxWalk,
                            onValueChange = { maxWalk = it.filter(Char::isDigit) },
                            label = { Text("Max Walk (mins)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it },
                        label = { Text("Academic Year") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                }
                }
                // Error Feedback Banner
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Requirement 4: Submit Button with Loading Indicator
            Button(
                enabled = isFormValid && !isLoading,
                onClick = { handleAuthSubmit() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (authMode == AuthMode.SIGN_IN) "Sign In" else "Create Account",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    // Requirement 3: Forgot Password Dialog
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingReset) showForgotPasswordDialog = false
            },
            title = { Text("Reset Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your student email address below and we'll send you a password reset link.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email") },
                        placeholder = { Text("you@example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetDialogError != null) {
                        Text(
                            text = resetDialogError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = resetEmail.contains("@") && !isSendingReset,
                    onClick = { handleSendPasswordReset() }
                ) {
                    if (isSendingReset) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Send Reset Link")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSendingReset,
                    onClick = { showForgotPasswordDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
