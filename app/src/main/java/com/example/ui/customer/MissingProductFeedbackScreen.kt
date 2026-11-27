package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductRequest
import com.example.data.model.formatShortDate
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ShopSphereThemeTokens

@Composable
fun MissingProductFeedbackScreen(
    existingRequests: List<ProductRequest>,
    busy: Boolean,
    initialQuery: String = "",
    onBack: () -> Unit,
    onSubmitRequest: (
        requestType: String,
        missingCategory: String,
        missingProductName: String,
        preferredPriceRange: String,
        details: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended

    val requestTypes = listOf(
        "CATEGORY" to "Missing Category",
        "PRODUCT" to "Missing Product",
        "BOTH" to "Both"
    )
    val popularMissingCategories = listOf(
        "Smartphones",
        "Kitchen Appliances",
        "Books & Stationery",
        "Kids & Toys",
        "Gaming Gear",
        "Groceries",
        "Pet Supplies",
        "Automotive"
    )
    val budgetOptions = listOf(
        "Under Rs 2,000",
        "Rs 2,000 - 5,000",
        "Rs 5,000 - 15,000",
        "Rs 15,000+"
    )

    var selectedType by remember { mutableStateOf("BOTH") }
    var missingCategory by remember { mutableStateOf("") }
    var missingProductName by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedBudget by remember { mutableStateOf(budgetOptions[1]) }
    var details by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with 48dp Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("product_request_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Go Back"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Suggest Missing Items",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tell us what category or product to add next",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Prompt Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(EmeraldDeep, Color(0xFF176B5B))
                                )
                            )
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = extended.mintHighlight,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Help Us Improve ShopSphere",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Couldn't find a category or specific product? Share it below and our merchandising team will onboard verified sellers for it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                }
            }

            // Suggestion Form Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "What is missing from the store?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(requestTypes) { (code, label) ->
                                FilterChip(
                                    selected = selectedType == code,
                                    onClick = {
                                        selectedType = code
                                        validationError = null
                                    },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }

                        if (selectedType == "CATEGORY" || selectedType == "BOTH") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Popular requested categories (tap to fill)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(popularMissingCategories) { chip ->
                                        FilterChip(
                                            selected = missingCategory.equals(chip, ignoreCase = true),
                                            onClick = {
                                                missingCategory = chip
                                                validationError = null
                                            },
                                            label = { Text(chip) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = missingCategory,
                                    onValueChange = {
                                        missingCategory = it
                                        validationError = null
                                    },
                                    label = { Text("Missing Product Category") },
                                    placeholder = { Text("e.g., Kitchen Appliances, Smartphones, Books") },
                                    leadingIcon = { Icon(Icons.Rounded.Category, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("missing_category_input")
                                )
                            }
                        }

                        if (selectedType == "PRODUCT" || selectedType == "BOTH") {
                            OutlinedTextField(
                                value = missingProductName,
                                onValueChange = {
                                    missingProductName = it
                                    validationError = null
                                },
                                label = { Text("Specific Missing Product") },
                                placeholder = { Text("e.g., Digital Air Fryer 5L, Wireless Powerbank 20000mAh") },
                                leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("missing_product_input")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Expected Budget Range (PKR)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(budgetOptions) { budget ->
                                    FilterChip(
                                        selected = selectedBudget == budget,
                                        onClick = { selectedBudget = budget },
                                        label = { Text(budget) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it },
                            label = { Text("Brand Preference or Extra Details (Optional)") },
                            placeholder = { Text("Tell us preferred brand, color, warranty, or size...") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("missing_product_details_input")
                        )

                        if (validationError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = validationError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val cat = missingCategory.trim()
                                val prod = missingProductName.trim()
                                when {
                                    selectedType == "CATEGORY" && cat.length < 2 -> {
                                        validationError = "Please enter the missing category name."
                                    }
                                    selectedType == "PRODUCT" && prod.length < 2 -> {
                                        validationError = "Please enter the missing product name."
                                    }
                                    selectedType == "BOTH" && cat.length < 2 && prod.length < 2 -> {
                                        validationError = "Please enter at least a missing category or product name."
                                    }
                                    else -> {
                                        onSubmitRequest(
                                            selectedType,
                                            if (selectedType == "PRODUCT") "" else cat,
                                            if (selectedType == "CATEGORY") "" else prod,
                                            selectedBudget,
                                            details.trim()
                                        ) {
                                            missingCategory = ""
                                            missingProductName = ""
                                            details = ""
                                        }
                                    }
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.coralAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("submit_product_request_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Submitting...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Submit Store Suggestion", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // User's Previous Suggestions List
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Your Store Improvement Suggestions (${existingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (existingRequests.isEmpty()) {
                item {
                    Text(
                        text = "You haven't submitted a missing item request yet. Your feedback directly guides what products we add next!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(existingRequests, key = { it.id }) { req ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = when (req.status) {
                                        "ADDED" -> "Added to Store"
                                        "UNDER_REVIEW" -> "Under Review"
                                        else -> "Received"
                                    },
                                    containerColor = if (req.status == "ADDED") extended.successSoft else extended.mintSurface,
                                    contentColor = if (req.status == "ADDED") extended.success else MaterialTheme.colorScheme.primary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatShortDate(req.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { onDeleteRequest(req.id) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete suggestion",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (req.missingProductName.isNotBlank()) {
                                Text(
                                    text = "Product: ${req.missingProductName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (req.missingCategory.isNotBlank()) {
                                Text(
                                    text = "Category: ${req.missingCategory}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (req.preferredPriceRange.isNotBlank()) {
                                Text(
                                    text = "Budget: ${req.preferredPriceRange}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (req.details.isNotBlank()) {
                                Text(
                                    text = req.details,
                                    style = MaterialTheme.typography.bodySmall,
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
