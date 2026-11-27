package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.ShopSphereThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Safely scales and compresses a user-picked image URI into a compact JPEG data URI
 * (< 80 KB) off the main thread so avatars & store logos persist directly in Firestore
 * without requiring broad storage permissions or an external Storage bucket.
 */
suspend fun encodePickedImageToDataUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 240,
    jpegQuality: Int = 76
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported image format" }

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDimension * 2 ||
            (bounds.outHeight / sampleSize) > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Could not read selected image")

        val scale = min(
            1f,
            maxDimension.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1).toFloat()
        )
        val scaled = if (scale < 1f) {
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
        scaled.recycle()
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val dataUri = "data:image/jpeg;base64,$encoded"
        require(dataUri.length <= 115000) { "Selected image is too large; please choose another photo." }
        dataUri
    }
}

@Composable
fun UserAvatar(
    photoUrl: String,
    displayName: String,
    size: Dp = 64.dp,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    val initials = displayName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "S" }

    val decodedBase64 by produceState<ImageBitmap?>(initialValue = null, key1 = photoUrl) {
        value = if (photoUrl.startsWith("data:image/") && photoUrl.contains(",")) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val raw = photoUrl.substringAfter(",")
                    val bytes = Base64.decode(raw, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(extended.mintSurface),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBase64 != null -> {
                Image(
                    bitmap = decodedBase64!!,
                    contentDescription = "$displayName profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            photoUrl.startsWith("https://") || photoUrl.startsWith("http://") -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$displayName profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = if (size >= 72.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
