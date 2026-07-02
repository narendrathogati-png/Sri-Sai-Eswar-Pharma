package com.example.model

data class StorageFolder(
    val name: String,
    val path: String, // e.g. "products/Human Medicines"
    val parentPath: String = "products"
)

data class StorageImage(
    val id: String,
    val name: String,
    val url: String, // local identifier/Uri or Firebase download URL
    val folderPath: String // e.g. "products/Human Medicines"
)
