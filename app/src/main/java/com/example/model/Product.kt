package com.example.model

import androidx.compose.runtime.Stable

@Stable
data class Product(
    val id: String = "",
    val productName: String = "",
    val category: String = "",
    val description: String = "",
    val image: String = "", // Comma-separated or single image URL / fallback resource
    val packSize: String = "",
    val price: String = "",
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val composition: String = "",
    val manufacturer: String = "",
    val featured: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    // Helper to get list of images for Swipe Gallery
    val imageList: List<String>
        get() = if (image.isBlank()) {
            emptyList()
        } else {
            image.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }
}
