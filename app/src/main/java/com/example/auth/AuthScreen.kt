package com.example.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContactSupport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PendingSignUpData
import com.example.ui.customer.HelpAndSupportScreen
import com.example.ui.customer.PrivacyPolicyScreen
import com.example.ui.customer.TermsAndConditionsScreen
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ShopSphereThemeTokens
import kotlinx.coroutines.delay

private enum class AuthTab { LOGIN, SIGN_UP }
private enum class PreAuthPage { NONE, TERMS, PRIVACY, HELP }

@Composable
fun AuthScreen(
    onAuthSuccess: (PendingSignUpData?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val extended = ShopSphereThemeTokens.extended

    var showOnboarding by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var preAuthPage by remember { mutableStateOf(PreAuthPage.NONE) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Shopper Sign-In Form State
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberDevice by remember { mutableStateOf(true) }

    // Sign-Up Onboarding Form State (persisted to Firestore upon Google registration)
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    val cityPairs = listOf(
        "Lahore" to "Punjab",
        "Karachi" to "Sindh",
        "Islamabad" to "ICT",
        "Rawalpindi" to "Punjab",
        "Faisalabad" to "Punjab",
        "Peshawar" to "KPK",
        "Multan" to "Punjab"
    )
    var selectedCityPair by remember { mutableStateOf(cityPairs.first()) }
    var acceptedPolicies by remember { mutableStateOf(true) }

    BackHandler(enabled = preAuthPage != PreAuthPage.NONE || !showOnboarding) {
        if (preAuthPage != PreAuthPage.NONE) {
            preAuthPage = PreAuthPage.NONE
        } else {
            showOnboarding = true
        }
    }

    // Silent auto-sign-in runs only after user completes the Shop Showcase onboarding
    LaunchedEffect(showOnboarding) {
        if (!showOnboarding) {
            withFrameNanos { }
            delay(220L)
            if (!isLoading && preAuthPage == PreAuthPage.NONE) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { onAuthSuccess(null) },
                    onUnauthenticated = { },
                    scope = scope
                )
            }
        }
    }

    // Full Legal & Support Pages accessible directly before signing in
    when (preAuthPage) {
        PreAuthPage.TERMS -> {
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                TermsAndConditionsScreen(onBack = { preAuthPage = PreAuthPage.NONE })
            }
            return
        }
        PreAuthPage.PRIVACY -> {
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                PrivacyPolicyScreen(onBack = { preAuthPage = PreAuthPage.NONE })
            }
            return
        }
        PreAuthPage.HELP -> {
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                HelpAndSupportScreen(
                    isSignedIn = false,
                    supportTickets = emptyList(),
                    busy = false,
                    onBack = { preAuthPage = PreAuthPage.NONE },
                    onSubmitTicket = { _, _, _, _ -> }
                )
            }
            return
        }
        PreAuthPage.NONE -> Unit
    }

    // Step 1 -> 2 -> 3 Shop Showcase Onboarding before Login & Sign Up
    if (showOnboarding) {
        ShopOnboardingScreen(
            onFinished = {
                showOnboarding = false
                errorMessage = null
            }
        )
        return
    }

    fun launchGoogleAuth(signUpPayload: PendingSignUpData?) {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(signUpPayload)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    val trimmedEmail = loginEmail.trim()
    val isLoginEmailValid = trimmedEmail.length >= 5 &&
        trimmedEmail.contains("@") &&
        trimmedEmail.substringAfter("@").contains(".")
    val isLoginPasswordValid = loginPassword.length >= 6

    val isNameValid = fullName.trim().length >= 2
    val isPhoneValid = phone.trim().length >= 7
    val completedSteps = (if (isNameValid) 1 else 0) +
        (if (isPhoneValid) 1 else 0) +
        (if (acceptedPolicies) 1 else 0)
    val animatedProgress by animateFloatAsState(
        targetValue = completedSteps / 3f,
        label = "signup_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Editorial Hero Header with Back Button to Shop Showcase
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_marketplace_1795710587887,
                    contentDescription = "ShopSphere curated marketplace showcase",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldDeep.copy(alpha = 0.78f),
                                    EmeraldDeep.copy(alpha = 0.36f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { showOnboarding = true },
                                modifier = Modifier.testTag("auth_back_to_onboarding")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to shop overview",
                                    tint = Color.White
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(extended.coralAccent)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "SHOPSPHERE PAKISTAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = if (selectedTab == AuthTab.LOGIN) "Shopper Sign In" else "Create Your Account",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (selectedTab == AuthTab.LOGIN)
                                "Enter your credentials or continue with Google to shop & track parcels."
                            else
                                "Set up your shopper profile for instant Cash on Delivery orders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Segmented Login / Sign Up Switcher
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthModeTabButton(
                        label = "Sign In",
                        selected = selectedTab == AuthTab.LOGIN,
                        onClick = {
                            selectedTab = AuthTab.LOGIN
                            errorMessage = null
                        },
                        testTag = "auth_tab_login",
                        modifier = Modifier.weight(1f)
                    )
                    AuthModeTabButton(
                        label = "Create Account",
                        selected = selectedTab == AuthTab.SIGN_UP,
                        onClick = {
                            selectedTab = AuthTab.SIGN_UP
                            errorMessage = null
                        },
                        testTag = "auth_tab_signup",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Interactive Form Card with Smooth Tab Transition
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val direction = if (targetState == AuthTab.SIGN_UP) 1 else -1
                        (slideInHorizontally { width -> direction * width / 4 } + fadeIn())
                            .togetherWith(slideOutHorizontally { width -> -direction * width / 4 } + fadeOut())
                    },
                    label = "auth_tab_transition"
                ) { tab ->
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (tab == AuthTab.LOGIN) {
                            // PROPER INTERACTIVE SHOPPER SIGN-IN FORM
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(extended.mintSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Shopper Sign In",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Shopper Sign-In Form",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Verified securely with Android Credential Manager",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = loginEmail,
                                onValueChange = {
                                    loginEmail = it
                                    errorMessage = null
                                },
                                label = { Text("Email Address *") },
                                placeholder = { Text("shopper@gmail.com") },
                                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                trailingIcon = {
                                    if (isLoginEmailValid) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Valid email",
                                            tint = extended.success
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shopper_login_email_input")
                            )

                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = {
                                    loginPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Password *") },
                                placeholder = { Text("Enter at least 6 characters") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.testTag("shopper_login_toggle_password")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                supportingText = {
                                    Text(
                                        text = if (isLoginPasswordValid)
                                            "Ready — tap Shopper Sign In to verify your Google session"
                                        else
                                            "Minimum 6 characters required"
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shopper_login_password_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { rememberDevice = !rememberDevice }
                                ) {
                                    Checkbox(
                                        checked = rememberDevice,
                                        onCheckedChange = { rememberDevice = it },
                                        modifier = Modifier.testTag("login_remember_checkbox")
                                    )
                                    Text(
                                        text = "Remember me",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                TextButton(
                                    onClick = { preAuthPage = PreAuthPage.HELP },
                                    modifier = Modifier.testTag("login_help_button")
                                ) {
                                    Text(
                                        text = "Need help?",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (errorMessage != null) {
                                AuthErrorBanner(errorMessage ?: "")
                            }

                            // Primary Shopper Sign In Submit Button (validates form, then verifies via Google Credential Manager)
                            Button(
                                onClick = {
                                    when {
                                        !isLoginEmailValid -> {
                                            errorMessage = "Please enter a valid shopper email address."
                                        }
                                        !isLoginPasswordValid -> {
                                            errorMessage = "Please enter your password (at least 6 characters)."
                                        }
                                        else -> {
                                            launchGoogleAuth(null)
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("shopper_sign_in_submit_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Verifying shopper...", style = MaterialTheme.typography.labelLarge)
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Shopper Sign In",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Divider + One-Tap Continue with Google
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f))
                                Text(
                                    text = "OR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f))
                            }

                            OutlinedButton(
                                onClick = { launchGoogleAuth(null) },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "New to ShopSphere?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = {
                                    selectedTab = AuthTab.SIGN_UP
                                    errorMessage = null
                                }) {
                                    Text("Create Account", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // INTERACTIVE SIGN UP FORM
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Shopper Registration",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Complete your profile, then verify with Google.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (completedSteps == 3) extended.successSoft else extended.mintSurface
                                ) {
                                    Text(
                                        text = "$completedSteps / 3 Ready",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (completedSteps == 3) extended.success else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = if (completedSteps == 3) extended.success else extended.coralAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50.dp))
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    errorMessage = null
                                },
                                label = { Text("Full Name *") },
                                placeholder = { Text("e.g., Ayesha Siddiqui") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                trailingIcon = {
                                    if (isNameValid) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Name looks good",
                                            tint = extended.success
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_name_input")
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    errorMessage = null
                                },
                                label = { Text("Phone Number (Pakistan) *") },
                                placeholder = { Text("+92 300 1234567") },
                                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                trailingIcon = {
                                    if (isPhoneValid) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Phone looks good",
                                            tint = extended.success
                                        )
                                    }
                                },
                                supportingText = {
                                    Text("Used on your COD PDF receipt & courier delivery calls")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_phone_input")
                            )

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationCity,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Default Delivery City (${selectedCityPair.first}, ${selectedCityPair.second})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(cityPairs) { pair ->
                                        FilterChip(
                                            selected = selectedCityPair == pair,
                                            onClick = { selectedCityPair = pair },
                                            label = { Text(pair.first) }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = acceptedPolicies,
                                    onCheckedChange = { acceptedPolicies = it },
                                    modifier = Modifier.testTag("signup_terms_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "I accept ShopSphere's Terms & Conditions and Privacy Policy.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "Read Terms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { preAuthPage = PreAuthPage.TERMS }
                                        )
                                        Text(
                                            text = "Read Privacy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { preAuthPage = PreAuthPage.PRIVACY }
                                        )
                                    }
                                }
                            }

                            if (errorMessage != null) {
                                AuthErrorBanner(errorMessage ?: "")
                            }

                            Button(
                                onClick = {
                                    when {
                                        !isNameValid -> {
                                            errorMessage = "Please enter your full name (at least 2 characters)."
                                        }
                                        !isPhoneValid -> {
                                            errorMessage = "Please enter a valid Pakistan phone number."
                                        }
                                        !acceptedPolicies -> {
                                            errorMessage = "Please accept the Terms & Conditions and Privacy Policy to continue."
                                        }
                                        else -> {
                                            launchGoogleAuth(
                                                PendingSignUpData(
                                                    displayName = fullName.trim(),
                                                    phone = phone.trim(),
                                                    city = selectedCityPair.first,
                                                    province = selectedCityPair.second,
                                                    acceptedTerms = true
                                                )
                                            )
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extended.coralAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("google_sign_up_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Creating account...")
                                } else {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Sign Up with Google",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Already registered?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = {
                                    selectedTab = AuthTab.LOGIN
                                    errorMessage = null
                                }) {
                                    Text("Sign In", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Footer Legal & Support Quick Links
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FooterPolicyChip(
                    icon = Icons.Rounded.Description,
                    label = "Terms",
                    onClick = { preAuthPage = PreAuthPage.TERMS },
                    testTag = "auth_terms_link"
                )
                FooterPolicyChip(
                    icon = Icons.Rounded.Policy,
                    label = "Privacy",
                    onClick = { preAuthPage = PreAuthPage.PRIVACY },
                    testTag = "auth_privacy_link"
                )
                FooterPolicyChip(
                    icon = Icons.Rounded.ContactSupport,
                    label = "Support",
                    onClick = { preAuthPage = PreAuthPage.HELP },
                    testTag = "auth_help_link"
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Your profile, wishlist, addresses, PDF receipts & live tracking sync securely across devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun AuthModeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun FooterPolicyChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
