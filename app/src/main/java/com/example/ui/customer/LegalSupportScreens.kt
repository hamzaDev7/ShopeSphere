package com.example.ui.customer

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.ContactSupport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SupportTicket
import com.example.data.model.formatDateTime
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShopSphereThemeTokens

private data class PolicySection(
    val number: String,
    val title: String,
    val body: String
)

private data class FaqItem(
    val question: String,
    val answer: String,
    val topic: String
)

@Composable
private fun LegalTopBar(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onBack: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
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
                modifier = Modifier.testTag("legal_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Go back"
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extended.mintSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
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
fun TermsAndConditionsScreen(
    onBack: () -> Unit
) {
    val sections = remember {
        listOf(
            PolicySection(
                "01",
                "Acceptance & Account Eligibility",
                "By creating a ShopSphere account or placing an order, you agree to these Terms & Conditions. You must be at least 18 years old or shopping under parental supervision, and provide accurate contact and delivery information in Pakistan."
            ),
            PolicySection(
                "02",
                "Multi-Vendor Marketplace Structure",
                "ShopSphere connects customers with independent verified merchants across Pakistan. When you order from multiple stores in a single checkout, your order is split into individual seller shipments so each store can pack and dispatch independently."
            ),
            PolicySection(
                "03",
                "Pricing, Currency & Cash on Delivery (COD)",
                "All listed prices are in Pakistani Rupees (PKR / Rs). ShopSphere accepts Cash on Delivery (COD) exclusively so you pay safely in cash when your parcel arrives at your doorstep. Every confirmed order immediately generates an official digital receipt and unique tracking ID."
            ),
            PolicySection(
                "04",
                "Shipping, Cancellation & Returns",
                "Orders may be cancelled before a seller dispatches the parcel. Once delivered, eligible items can be requested for return within 7 days if defective, damaged, or significantly different from the listing description."
            ),
            PolicySection(
                "05",
                "Building a Store on ShopSphere",
                "Customers may apply to open a storefront directly inside this app via the Store Builder. Store applications are reviewed for authenticity by our operations team. Once approved, store inventory, order fulfillment, and payouts are managed through the dedicated ShopSphere Seller & Admin Companion App."
            ),
            PolicySection(
                "06",
                "Prohibited Conduct & Intellectual Property",
                "Counterfeit products, fraudulent orders, abusive reviews, or unauthorized scraping of marketplace content are strictly prohibited and may result in immediate account suspension."
            ),
            PolicySection(
                "07",
                "Governing Law & Dispute Resolution",
                "These Terms are governed by the applicable e-commerce and consumer protection laws of the Islamic Republic of Pakistan. For unresolved disputes, contact support@shopsphere.pk."
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LegalTopBar(
            title = "Terms & Conditions",
            subtitle = "Effective November 2026 • ShopSphere Pakistan",
            icon = Icons.Rounded.Description,
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ShopSphereThemeTokens.extended.mintSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Plain-Language Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Shop transparently in PKR across verified local stores. Each seller ships their own items, COD is ready immediately, and store owners manage approved shops in our separate Seller & Admin Companion App.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(sections) { section ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = section.number,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    val sections = remember {
        listOf(
            PolicySection(
                "01",
                "Information We Collect",
                "We collect only the information needed to run your ShopSphere account: your Google Sign-In identity (name, email, UID), profile details you provide (phone number, city, province, bio, gender, date of birth, profile photo), saved delivery addresses, shopping cart, wishlist, order history, support tickets, and any store builder applications you submit."
            ),
            PolicySection(
                "02",
                "How We Use Collected Information",
                "Your contact and address data is used to fulfill orders, route split parcels to the right sellers, provide live tracking updates, verify store applications, and answer Help & Support tickets. We never sell your personal data to third-party brokers."
            ),
            PolicySection(
                "03",
                "Zero-Permission Photo Uploads",
                "When you upload a profile avatar or a store logo, ShopSphere uses the system Android Photo Picker. The app receives access strictly to the single photo you choose and never requests broad device gallery or storage permissions."
            ),
            PolicySection(
                "04",
                "Cloud Security & Per-User Isolation",
                "All records are encrypted in transit and stored in Google Cloud Firestore behind strict zero-trust security rules. Other shoppers cannot view your profile, addresses, cart, wishlist, orders, or support tickets."
            ),
            PolicySection(
                "05",
                "Your Transparency & Control Rights",
                "You can inspect all collected information anytime in Settings → Collected Information, update your personal profile or profile photo, delete saved addresses, or request account deletion by submitting a Support Ticket."
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LegalTopBar(
            title = "Privacy Policy",
            subtitle = "Zero-trust data protection • Updated Nov 2026",
            icon = Icons.Rounded.Policy,
            onBack = onBack
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ShopSphereThemeTokens.extended.successSoft)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GppGood,
                                contentDescription = "Protected Privacy",
                                tint = ShopSphereThemeTokens.extended.success,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Privacy-First Architecture",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ShopSphereThemeTokens.extended.success
                                )
                                Text(
                                    text = "Your profile, orders, and tickets are isolated to your signed-in account and inspectable anytime in Collected Information.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                items(sections) { section ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${section.number}. ${section.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpAndSupportScreen(
    isSignedIn: Boolean,
    supportTickets: List<SupportTicket>,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitTicket: (category: String, subject: String, message: String, onDone: () -> Unit) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var faqQuery by remember { mutableStateOf("") }
    var expandedIndex by remember { mutableStateOf<Int?>(0) }

    val categories = listOf("Order Issue", "Delivery", "Payment", "Store Builder", "Account & Privacy")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val faqs = remember {
        listOf(
            FaqItem(
                "How does multi-vendor checkout and shipping work?",
                "You can add products from multiple verified Pakistani stores into one shopping bag. At checkout, your order automatically splits per store so each seller ships directly with their own live tracking timeline.",
                "Delivery"
            ),
            FaqItem(
                "How do I build and manage my own store?",
                "Open Profile → Build Your Store to submit your store name, category, city, contact number, and logo. Once reviewed, you will manage inventory, orders, and payouts from the upcoming ShopSphere Seller & Admin Companion App connected to the same cloud database.",
                "Store Builder"
            ),
            FaqItem(
                "What payment methods are accepted and where is my receipt?",
                "ShopSphere uses Cash on Delivery (COD) exclusively — pay in cash when your courier delivers your parcel. Right after placing an order, a digital receipt and live Tracking ID are automatically generated and remain available anytime under Profile → My Orders.",
                "Payment"
            ),
            FaqItem(
                "How can I update my profile photo or view my collected data?",
                "Go to Profile → Settings → Update Profile to upload a new profile picture or edit your contact details. Open Collected Information to inspect every data record associated with your account.",
                "Account & Privacy"
            ),
            FaqItem(
                "Can I cancel an order or request a return?",
                "Open Profile → My Orders and tap any order. You can cancel before dispatch, or request a return once delivered directly from the Order Tracking screen.",
                "Order Issue"
            )
        )
    }

    val filteredFaqs = remember(faqQuery) {
        val q = faqQuery.trim().lowercase()
        if (q.isEmpty()) faqs else faqs.filter {
            it.question.lowercase().contains(q) || it.answer.lowercase().contains(q) || it.topic.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LegalTopBar(
            title = "Help & Support",
            subtitle = "FAQs, live support tickets & assistance",
            icon = Icons.Rounded.ContactSupport,
            onBack = onBack
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick Contact Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SupportContactCard(
                            icon = Icons.Rounded.Email,
                            title = "Email Desk",
                            detail = "support@shopsphere.pk",
                            modifier = Modifier.weight(1f)
                        )
                        SupportContactCard(
                            icon = Icons.Rounded.Phone,
                            title = "Helpline (PK)",
                            detail = "9 AM – 9 PM PKT",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // FAQ Search
                item {
                    Text(
                        text = "Frequently Asked Questions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = faqQuery,
                        onValueChange = { faqQuery = it },
                        placeholder = { Text("Search orders, store builder, payments...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search FAQs") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_faq_search")
                    )
                }

                items(filteredFaqs.size) { index ->
                    val faq = filteredFaqs[index]
                    val expanded = expandedIndex == index
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedIndex = if (expanded) null else index }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HelpOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand"
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Submit Support Ticket Form (when signed in)
                if (isSignedIn) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Open a Support Ticket",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tickets sync to ShopSphere Cloud and are answered by our support team.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(categories) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = subject,
                                    onValueChange = { subject = it },
                                    label = { Text("Subject") },
                                    placeholder = { Text("e.g., Delivery question for Order #SS-...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("support_ticket_subject")
                                )

                                OutlinedTextField(
                                    value = message,
                                    onValueChange = { message = it },
                                    label = { Text("How can we help?") },
                                    placeholder = { Text("Share order numbers or details...") },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("support_ticket_message")
                                )

                                Button(
                                    onClick = {
                                        onSubmitTicket(selectedCategory, subject, message) {
                                            subject = ""
                                            message = ""
                                        }
                                    },
                                    enabled = !busy && subject.trim().length >= 3 && message.trim().length >= 5,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("support_ticket_submit")
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Submit Support Ticket", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (supportTickets.isNotEmpty()) {
                        item {
                            Text(
                                text = "My Support Tickets (${supportTickets.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(supportTickets, key = { it.id }) { ticket ->
                            val (bg, fg) = when (ticket.status) {
                                "RESOLVED" -> extended.successSoft to extended.success
                                "IN_PROGRESS" -> extended.warningSoft to extended.warning
                                else -> extended.adminIndigoSoft to extended.adminIndigo
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ticket.category,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(ticket.status.replace('_', ' '), bg, fg)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = ticket.subject,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ticket.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (ticket.adminReply.isNotBlank()) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                        Text(
                                            text = "Support Reply: ${ticket.adminReply}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.success,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatDateTime(ticket.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
private fun SupportContactCard(
    icon: ImageVector,
    title: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(extended.mintSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
