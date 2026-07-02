package com.example.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

@Composable
fun PharmaImage(
    imageSource: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val isNetworkUrl = imageSource.startsWith("http://") || 
                       imageSource.startsWith("https://") || 
                       imageSource.startsWith("content://") || 
                       imageSource.startsWith("file://")

    if (isNetworkUrl) {
        // Coil network lazy loading with custom transitions and placeholders
        SubcomposeAsyncImage(
            model = imageSource,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            loading = {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                }
            },
            error = {
                // Fallback to error box
                PharmaFallbackPlaceholder(
                    name = contentDescription ?: "Product",
                    category = "Product",
                    modifier = Modifier.fillMaxSize()
                )
            }
        )
    } else {
        // Fallback Vector Art for demo mode
        PharmaFallbackPlaceholder(
            name = contentDescription ?: "Product",
            category = imageSource,
            modifier = modifier
        )
    }
}

@Composable
private fun PharmaFallbackPlaceholder(
    name: String,
    category: String,
    modifier: Modifier = Modifier
) {
    // Generate beautiful custom gradients based on the local identifier
    val (gradient, icon, label) = getFallbackAssets(category, name)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(colors = gradient)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp).align(Alignment.Center),
                tint = Color.White.copy(alpha = 0.85f)
            )
            
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private fun getFallbackAssets(identifier: String, name: String): Triple<List<Color>, ImageVector, String> {
    val colors = when (identifier) {
        "cover_human" -> listOf(Color(0xFF1B5E20), Color(0xFF2E7D32))
        "cover_vet" -> listOf(Color(0xFF33691E), Color(0xFF558B2F))
        "cover_surgical" -> listOf(Color(0xFF006064), Color(0xFF00838F))
        "cover_pet" -> listOf(Color(0xFFE65100), Color(0xFFEF6C00))
        "cover_redwin" -> listOf(Color(0xFFC62828), Color(0xFFE53935)) // Deep Red-themed gradient for Redwin Products
        
        "prod_paracetamol" -> listOf(Color(0xFF2E7D32), Color(0xFF4CAF50))
        "prod_amox" -> listOf(Color(0xFF0277BD), Color(0xFF039BE5))
        "prod_metformin" -> listOf(Color(0xFF00695C), Color(0xFF00897B))
        "prod_cetirizine" -> listOf(Color(0xFFD84315), Color(0xFFF4511E))
        
        "prod_ivermectin" -> listOf(Color(0xFF558B2F), Color(0xFF7CB342))
        "prod_albendazole" -> listOf(Color(0xFF9E9D24), Color(0xFFC0CA33))
        "prod_enro" -> listOf(Color(0xFF00838F), Color(0xFF00ACC1))
        
        "prod_gloves" -> listOf(Color(0xFF37474F), Color(0xFF546E7A))
        "prod_mask" -> listOf(Color(0xFF1565C0), Color(0xFF1E88E5))
        "prod_gauze" -> listOf(Color(0xFF4E342E), Color(0xFF6D4C41))
        
        "prod_dewormer" -> listOf(Color(0xFFAD1457), Color(0xFFD81B60))
        "prod_collar" -> listOf(Color(0xFF6A1B9A), Color(0xFF8E24AA))
        "prod_calcium" -> listOf(Color(0xFFE65100), Color(0xFFF4511E))

        "prod_redwin_sorbolene" -> listOf(Color(0xFFE53935), Color(0xFFEF5350))
        "prod_redwin_coaltar" -> listOf(Color(0xFF37474F), Color(0xFF455A64))
        "prod_redwin_coconut" -> listOf(Color(0xFF00796B), Color(0xFF4DB6AC))

        else -> {
            // Hash the name to pick a stable nice gradient
            val hash = name.hashCode().absoluteValue
            val themeColors = listOf(
                listOf(Color(0xFF2E7D32), Color(0xFF66BB6A)),
                listOf(Color(0xFF00796B), Color(0xFF26A69A)),
                listOf(Color(0xFF1976D2), Color(0xFF42A5F5)),
                listOf(Color(0xFFD84315), Color(0xFFFF7043))
            )
            themeColors[hash % themeColors.size]
        }
    }

    val icon = when {
        identifier.contains("human") || identifier.contains("paracetamol") || identifier.contains("cetirizine") -> Icons.Default.MedicalServices
        identifier.contains("vet") || identifier.contains("ivermectin") || identifier.contains("albendazole") -> Icons.Default.Pets
        identifier.contains("surgical") || identifier.contains("gloves") || identifier.contains("mask") || identifier.contains("gauze") -> Icons.Default.Healing
        identifier.contains("pet") || identifier.contains("dewormer") || identifier.contains("collar") || identifier.contains("calcium") -> Icons.Default.Category
        identifier.contains("amox") || identifier.contains("metformin") || identifier.contains("redwin") -> Icons.Default.Medication
        identifier.contains("enro") -> Icons.Default.Vaccines
        else -> Icons.Default.Science
    }

    val label = when {
        identifier.contains("cover") -> "Category Cover"
        identifier.contains("prod") -> "Product Spec"
        else -> "Sri Sai Eswar"
    }

    return Triple(colors, icon, label)
}

private val Int.absoluteValue: Int
    get() = if (this < 0) -this else this
