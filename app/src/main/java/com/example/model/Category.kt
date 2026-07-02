package com.example.model

import androidx.compose.runtime.Stable

@Stable
data class Category(
    val name: String = "",
    val image: String = "", // Cover image URL or local asset name
    val icon: String = ""   // Icon identifier name
)
