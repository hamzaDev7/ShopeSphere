package com.example.ui.customer

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContactSupport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Address
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.Vendor
import com.example.data.model.VendorApplicationStatus
import com.example.data.model.formatShortDate
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShopSphereThemeTokens
import com.example.util.ShopNotificationHelper
import com.example.util.UserAvatar
import com.example.util.encodePickedImageToDataUri
import kotlinx.coroutines.launch

@Composable
private fun AccountTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("account_page_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    activeCity: String,
    darkMode: Boolean,
    orderAlerts: Boolean,
    promoAlerts: Boolean,
    reviewAlerts: Boolean,
    unreadNotificationCount: Int,
    addresses: List<Address>,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenCollectedInfo: () -> Unit,
    onOpenStoreBuilder: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectCity: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleOrderAlerts: (Boolean) -> Unit,
    onTogglePromoAlerts: (Boolean) -> Unit,
    onToggleReviewAlerts: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddAddress: (String, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onOpenHelpSupport: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSignOut: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val context = LocalContext.current
    var showAddAddress by remember { mutableStateOf(false) }
    var notificationsAllowed by remember {
        mutableStateOf(ShopNotificationHelper.hasNotificationPermission(context))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted || ShopNotificationHelper.hasNotificationPermission(context)
        if (notificationsAllowed) {
            ShopNotificationHelper.ensureNotificationChannels(context)
            onSendTestNotification()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AccountTopBar(
            title = "Settings & Account",
            subtitle = "Profile, preferences, collected info & policies",
            onBack = onBack
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Account Quick Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditProfile)
                            .testTag("settings_edit_profile_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrl = userProfile?.photoUrl.orEmpty(),
                                displayName = userProfile?.displayName ?: "Shopper",
                                size = 56.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { "ShopSphere User" } ?: "ShopSphere User",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = userProfile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Tap to update profile & photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Account & Data Section
                item {
                    Text(
                        text = "Account & Data Transparency",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column {
                            SettingsNavRow(
                                icon = Icons.Rounded.Person,
                                title = "Update Profile & Photo",
                                subtitle = "Edit name, phone, city, bio, gender & profile picture",
                                onClick = onEditProfile,
                                testTag = "settings_row_edit_profile"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Badge,
                                title = "Collected Information",
                                subtitle = "View & export all personal data stored in your account",
                                onClick = onOpenCollectedInfo,
                                testTag = "settings_row_collected_info"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Storefront,
                                title = "Build Your Store",
                                subtitle = "Apply to open a storefront (managed in upcoming Seller App)",
                                onClick = onOpenStoreBuilder,
                                testTag = "settings_row_store_builder"
                            )
                        }
                    }
                }

                // Preferences Section
                item {
                    Text(
                        text = "Preferences & Notifications",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            SettingsNavRow(
                                icon = Icons.Rounded.LocationOn,
                                title = "Delivery City",
                                subtitle = activeCity,
                                onClick = onSelectCity,
                                testTag = "settings_row_city"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsSwitchRow(
                                icon = Icons.Rounded.DarkMode,
                                title = "Dark Appearance",
                                subtitle = "Switch between light and dark theme",
                                checked = darkMode,
                                onCheckedChange = onToggleDarkMode,
                                testTag = "settings_switch_dark_mode"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = "Notifications Inbox & Controls",
                                subtitle = if (unreadNotificationCount > 0) {
                                    "$unreadNotificationCount unread alert(s) • Device alerts ${if (notificationsAllowed) "ON" else "OFF"}"
                                } else {
                                    "Manage alerts & send test notification • Device alerts ${if (notificationsAllowed) "ON" else "OFF"}"
                                },
                                onClick = onOpenNotifications,
                                testTag = "settings_row_notifications"
                            )
                            if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Button(
                                    onClick = {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .height(48.dp)
                                        .testTag("settings_enable_notifications_button")
                                ) {
                                    Text("Allow Device Notifications", fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsSwitchRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = "Order & Shipment Updates",
                                subtitle = "Alerts when sellers pack or dispatch parcels",
                                checked = orderAlerts,
                                onCheckedChange = { enabled ->
                                    onToggleOrderAlerts(enabled)
                                    if (enabled && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                testTag = "settings_switch_order_alerts"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsSwitchRow(
                                icon = Icons.Rounded.RocketLaunch,
                                title = "Deals & Coupon Drops",
                                subtitle = "Seasonal PKR flash sales & promo codes",
                                checked = promoAlerts,
                                onCheckedChange = { enabled ->
                                    onTogglePromoAlerts(enabled)
                                    if (enabled && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                testTag = "settings_switch_promo_alerts"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsSwitchRow(
                                icon = Icons.Rounded.RateReview,
                                title = "Reviews & Store Trust Alerts",
                                subtitle = "Alerts when your honest photo reviews are published",
                                checked = reviewAlerts,
                                onCheckedChange = { enabled ->
                                    onToggleReviewAlerts(enabled)
                                    if (enabled && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                testTag = "settings_switch_review_alerts"
                            )
                        }
                    }
                }

                // Saved Addresses Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Delivery Addresses (${addresses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { showAddAddress = true },
                            modifier = Modifier.testTag("settings_add_address")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add New")
                        }
                    }
                    if (addresses.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = "No saved delivery addresses yet. Add your home or office address for one-tap checkout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            addresses.forEach { addr ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = addr.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (addr.defaultAddress) {
                                                    Spacer(Modifier.width(8.dp))
                                                    StatusPill("Default", extended.successSoft, extended.success)
                                                }
                                            }
                                            Text(
                                                text = "${addr.recipientName} • ${addr.phone}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = addr.formattedLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete address",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Legal & Help Section
                item {
                    Text(
                        text = "Help & Legal Policies",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column {
                            SettingsNavRow(
                                icon = Icons.Rounded.ContactSupport,
                                title = "Help & Support",
                                subtitle = "FAQs and open support tickets",
                                onClick = onOpenHelpSupport,
                                testTag = "settings_row_help"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Description,
                                title = "Terms & Conditions",
                                subtitle = "Marketplace rules & seller onboarding terms",
                                onClick = onOpenTerms,
                                testTag = "settings_row_terms"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Policy,
                                title = "Privacy Policy",
                                subtitle = "How your personal data is protected",
                                onClick = onOpenPrivacy,
                                testTag = "settings_row_privacy"
                            )
                        }
                    }
                }

                // Sign Out
                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sign Out",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "ShopSphere Customer App v1.0 • Companion Seller & Admin App connects to the same cloud marketplace",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showAddAddress) {
        AddAddressDialog(
            defaultName = userProfile?.displayName.orEmpty(),
            onDismiss = { showAddAddress = false },
            onSave = { label, recipient, phone, street, city, province, postal ->
                onAddAddress(label, recipient, phone, street, city, province, postal, addresses.isEmpty())
                showAddAddress = false
            }
        )
    }
}

@Composable
fun EditProfileScreen(
    userProfile: UserProfile?,
    busy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (
        displayName: String,
        phone: String,
        city: String,
        province: String,
        bio: String,
        gender: String,
        dateOfBirth: String,
        photoUrl: String?,
        onDone: () -> Unit
    ) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember(userProfile?.displayName) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var phone by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var city by remember(userProfile?.city) { mutableStateOf(userProfile?.city?.ifBlank { "Lahore" } ?: "Lahore") }
    var province by remember(userProfile?.province) { mutableStateOf(userProfile?.province?.ifBlank { "Punjab" } ?: "Punjab") }
    var bio by remember(userProfile?.bio) { mutableStateOf(userProfile?.bio.orEmpty()) }
    var gender by remember(userProfile?.gender) { mutableStateOf(userProfile?.gender.orEmpty()) }
    var dob by remember(userProfile?.dateOfBirth) { mutableStateOf(userProfile?.dateOfBirth.orEmpty()) }
    var stagedPhotoUrl by remember(userProfile?.photoUrl) { mutableStateOf(userProfile?.photoUrl.orEmpty()) }
    var photoChanged by remember { mutableStateOf(false) }
    var processingPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingPhoto = true
                val encoded = encodePickedImageToDataUri(context, uri)
                processingPhoto = false
                encoded.fold(
                    onSuccess = { dataUri ->
                        stagedPhotoUrl = dataUri
                        photoChanged = true
                        onMessage("Photo selected — tap Save Changes to update your profile.")
                    },
                    onFailure = { err ->
                        onMessage(err.localizedMessage ?: "Could not load selected image")
                    }
                )
            }
        }
    }

    val genderOptions = listOf("Male", "Female", "Prefer not to say")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AccountTopBar(
            title = "Update Profile",
            subtitle = "Edit your personal details & profile photo",
            onBack = onBack
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Avatar Picker Hero
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                UserAvatar(
                                    photoUrl = stagedPhotoUrl,
                                    displayName = displayName.ifBlank { "Shopper" },
                                    size = 96.dp
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable(enabled = !processingPhoto) {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("edit_profile_upload_photo_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (processingPhoto) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.CameraAlt,
                                                contentDescription = "Upload profile photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !processingPhoto,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("edit_profile_change_photo_cta")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (processingPhoto) "Processing..." else "Upload Profile Photo")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Uses Android Photo Picker • Syncs securely to your account",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Editable Fields Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_name")
                            )

                            OutlinedTextField(
                                value = userProfile?.email.orEmpty(),
                                onValueChange = {},
                                enabled = false,
                                label = { Text("Google Account Email (Verified)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone Number (Pakistan)") },
                                placeholder = { Text("+92 300 1234567") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_phone")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { city = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = province,
                                    onValueChange = { province = it },
                                    label = { Text("Province") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Column {
                                Text(
                                    text = "Gender",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(genderOptions) { option ->
                                        FilterChip(
                                            selected = gender == option,
                                            onClick = { gender = option },
                                            label = { Text(option) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text("Date of Birth (Optional)") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it.take(240) },
                                label = { Text("Short Bio (Optional)") },
                                placeholder = { Text("Favorite styles, delivery notes...") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onSaveProfile(
                                        displayName,
                                        phone,
                                        city,
                                        province,
                                        bio,
                                        gender,
                                        dob,
                                        if (photoChanged) stagedPhotoUrl else null,
                                        onBack
                                    )
                                },
                                enabled = !busy && !processingPhoto && displayName.trim().isNotEmpty(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("edit_profile_save_button")
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Saving...")
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save Profile Changes", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CollectedInfoScreen(
    userProfile: UserProfile?,
    addresses: List<Address>,
    orderCount: Int,
    wishlistCount: Int,
    cartCount: Int,
    storeApplications: List<Vendor>,
    supportTicketCount: Int,
    darkMode: Boolean,
    orderAlerts: Boolean,
    promoAlerts: Boolean,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val clipboard = LocalClipboardManager.current

    val exportSummary = remember(
        userProfile, addresses, orderCount, wishlistCount, cartCount, storeApplications, supportTicketCount
    ) {
        buildString {
            appendLine("ShopSphere Account Data Summary")
            appendLine("UID: ${userProfile?.uid.orEmpty()}")
            appendLine("Name: ${userProfile?.displayName.orEmpty()}")
            appendLine("Email: ${userProfile?.email.orEmpty()}")
            appendLine("Phone: ${userProfile?.phone?.ifBlank { "Not provided" } ?: "Not provided"}")
            appendLine("Location: ${listOf(userProfile?.city.orEmpty(), userProfile?.province.orEmpty()).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Not provided" }}")
            appendLine("Gender: ${userProfile?.gender?.ifBlank { "Not provided" } ?: "Not provided"}")
            appendLine("Date of Birth: ${userProfile?.dateOfBirth?.ifBlank { "Not provided" } ?: "Not provided"}")
            appendLine("Bio: ${userProfile?.bio?.ifBlank { "Not provided" } ?: "Not provided"}")
            appendLine("Profile Photo Stored: ${if (!userProfile?.photoUrl.isNullOrBlank()) "Yes" else "No"}")
            appendLine("Terms Accepted: ${if (userProfile?.acceptedTerms == true) "Yes" else "No"}")
            appendLine("Saved Addresses: ${addresses.size}")
            appendLine("Orders Placed: $orderCount")
            appendLine("Wishlist Items: $wishlistCount | Cart Items: $cartCount")
            appendLine("Store Applications: ${storeApplications.size}")
            appendLine("Support Tickets: $supportTicketCount")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AccountTopBar(
            title = "Collected Information",
            subtitle = "Full transparency of data stored in your account",
            onBack = onBack
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = extended.mintSurface)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Data Privacy",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your Personal Data Record",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Every field below is isolated to your signed-in account in ShopSphere Cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Identity & Contact Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Identity & Contact Details",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onEditProfile) { Text("Edit") }
                            }
                            InfoKeyValueRow("Full Name", userProfile?.displayName?.ifBlank { "Not set" } ?: "Not set")
                            InfoKeyValueRow("Email Address", userProfile?.email.orEmpty())
                            InfoKeyValueRow("Account ID", userProfile?.uid?.take(18)?.plus("…").orEmpty())
                            InfoKeyValueRow("Phone Number", userProfile?.phone?.ifBlank { "Not provided" } ?: "Not provided")
                            InfoKeyValueRow(
                                "City / Province",
                                listOf(userProfile?.city.orEmpty(), userProfile?.province.orEmpty())
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                    .ifBlank { "Not provided" }
                            )
                            InfoKeyValueRow("Gender", userProfile?.gender?.ifBlank { "Not provided" } ?: "Not provided")
                            InfoKeyValueRow("Date of Birth", userProfile?.dateOfBirth?.ifBlank { "Not provided" } ?: "Not provided")
                            InfoKeyValueRow("Profile Photo", if (!userProfile?.photoUrl.isNullOrBlank()) "Uploaded / Synced" else "Default Monogram")
                            InfoKeyValueRow("Member Since", formatShortDate(userProfile?.createdAt))
                            InfoKeyValueRow("Terms & Privacy", if (userProfile?.acceptedTerms == true) "Accepted" else "Pending")
                        }
                    }
                }

                // Activity & Stored Collections Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Marketplace Activity & Preferences",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            InfoKeyValueRow("Saved Delivery Addresses", "${addresses.size} record(s)")
                            InfoKeyValueRow("Orders Placed", "$orderCount order(s)")
                            InfoKeyValueRow("Wishlist Items", "$wishlistCount saved")
                            InfoKeyValueRow("Active Cart Items", "$cartCount item(s)")
                            InfoKeyValueRow("Store Applications", "${storeApplications.size} submitted")
                            InfoKeyValueRow("Support Tickets", "$supportTicketCount ticket(s)")
                            InfoKeyValueRow("Appearance Mode", if (darkMode) "Dark Mode" else "Light Mode")
                            InfoKeyValueRow("Order Notifications", if (orderAlerts) "Enabled" else "Off")
                            InfoKeyValueRow("Promotional Alerts", if (promoAlerts) "Enabled" else "Off")
                        }
                    }
                }

                // Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportSummary))
                                onCopiedMessage("Account data summary copied to clipboard")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("collected_info_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Summary")
                        }
                        OutlinedButton(
                            onClick = onOpenPrivacy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Privacy Policy")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoreBuilderScreen(
    myStores: List<Vendor>,
    userProfile: UserProfile?,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
    onSubmitStore: (
        storeName: String,
        description: String,
        city: String,
        province: String,
        category: String,
        supportPhone: String,
        logoData: String,
        onDone: () -> Unit
    ) -> Unit,
    onMessage: (String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(userProfile?.city?.ifBlank { "Lahore" } ?: "Lahore") }
    var province by remember { mutableStateOf(userProfile?.province?.ifBlank { "Punjab" } ?: "Punjab") }
    var supportPhone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
    val storeCategories = listOf("Fashion", "Footwear", "Watches & Tech", "Bags & Accessories", "Home & Living")
    var selectedCategory by remember { mutableStateOf(storeCategories.first()) }
    var logoData by remember { mutableStateOf("") }
    var processingLogo by remember { mutableStateOf(false) }
    var agreedSellerTerms by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingLogo = true
                val res = encodePickedImageToDataUri(context, uri, maxDimension = 220)
                processingLogo = false
                res.fold(
                    onSuccess = {
                        logoData = it
                        onMessage("Store logo attached")
                    },
                    onFailure = { err ->
                        onMessage(err.localizedMessage ?: "Failed to load store logo")
                    }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AccountTopBar(
            title = "Build Your Store",
            subtitle = "Launch your ShopSphere storefront in Pakistan",
            onBack = onBack
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Companion App Banner
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = "Store Builder",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Start Selling on ShopSphere",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Build and register your store right here. Once approved, inventory, order fulfillment, and payouts will be managed in the dedicated ShopSphere Seller & Admin Companion App connected to this marketplace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Existing Store Applications (if any)
                if (myStores.isNotEmpty()) {
                    item {
                        Text(
                            text = "Your Registered Store(s)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(myStores, key = { it.id }) { store ->
                        val status = store.parsedStatus
                        val (bg, fg) = when (status) {
                            VendorApplicationStatus.APPROVED -> extended.successSoft to extended.success
                            VendorApplicationStatus.REJECTED, VendorApplicationStatus.SUSPENDED ->
                                MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                            else -> extended.warningSoft to extended.warning
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        photoUrl = store.logoData,
                                        displayName = store.storeName,
                                        size = 48.dp,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = store.storeName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${store.businessCategory} • ${store.city}, ${store.province}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(status.label, bg, fg)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = store.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (store.rejectionReason.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Review note: ${store.rejectionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = extended.mintSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Store ID: ${store.id} • Ready to connect with the ShopSphere Seller Companion App.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Store Creation Form
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (myStores.isEmpty()) "Create Your Storefront" else "Register Another Store",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // Store Logo Picker Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = logoData,
                                    displayName = storeName.ifBlank { "Store" },
                                    size = 58.dp,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Store Logo (Optional)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Displayed on your ShopSphere storefront",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        logoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !processingLogo,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("store_builder_upload_logo")
                                ) {
                                    Text(if (processingLogo) "…" else "Upload")
                                }
                            }

                            OutlinedTextField(
                                value = storeName,
                                onValueChange = { storeName = it },
                                label = { Text("Store Name *") },
                                placeholder = { Text("e.g., Indus Heritage Studio") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("store_builder_name")
                            )

                            Column {
                                Text(
                                    text = "Primary Category",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(storeCategories) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { city = it },
                                    label = { Text("City *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = province,
                                    onValueChange = { province = it },
                                    label = { Text("Province *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = supportPhone,
                                onValueChange = { supportPhone = it },
                                label = { Text("Business Phone (+92)") },
                                placeholder = { Text("+92 300 0000000") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("About Your Store *") },
                                placeholder = { Text("Describe your products, quality standards, and dispatch city...") },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("store_builder_description")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = agreedSellerTerms,
                                    onCheckedChange = { agreedSellerTerms = it },
                                    modifier = Modifier.testTag("store_builder_terms_checkbox")
                                )
                                Text(
                                    text = "I agree to the ShopSphere Seller Terms & Conditions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(onClick = onOpenTerms)
                                )
                            }

                            Button(
                                onClick = {
                                    onSubmitStore(
                                        storeName,
                                        description,
                                        city,
                                        province,
                                        selectedCategory,
                                        supportPhone,
                                        logoData
                                    ) {
                                        storeName = ""
                                        description = ""
                                        logoData = ""
                                        agreedSellerTerms = false
                                    }
                                },
                                enabled = !busy && !processingLogo && agreedSellerTerms &&
                                    storeName.trim().length >= 2 && description.trim().length >= 5,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extended.coralAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("store_builder_submit_button")
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Build & Submit Store", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = ShopSphereThemeTokens.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(extended.mintSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val extended = ShopSphereThemeTokens.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(extended.mintSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}
