package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Category
import com.example.model.Product
import com.example.service.FirebaseService
import com.example.ui.widgets.PharmaImage
import com.example.ui.widgets.WhatsAppUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    onCategoryClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onAdminClick: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // Connect to Firebase live streams
    val categories by FirebaseService.getCategories().collectAsState(initial = emptyList())
    val products by FirebaseService.getProducts(showInactive = false).collectAsState(initial = emptyList())
    
    var searchQuery by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }

    // Dynamic Filter for Products based on search query
    val filteredProducts = remember(searchQuery, products) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            products.filter {
                it.productName.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                it.composition.contains(searchQuery, ignoreCase = true) ||
                it.manufacturer.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Pull-to-refresh effect simulator
    val refreshTrigger = {
        coroutineScope.launch {
            isRefreshing = true
            delay(1000) // Simulate check
            isRefreshing = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        // Company Green Cross Logo in rounded-xl box
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2E7D32)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalPharmacy,
                                contentDescription = "Sri Sai Eswar Logo",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Sri Sai Eswar",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B1D1A),
                                maxLines = 1
                            )
                            Text(
                                text = "Pharma Catalog",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2E7D32),
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { refreshTrigger() },
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF2E7D32))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh data",
                                tint = Color(0xFF2E7D32)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    // Styled circular container matching HTML design right side badge
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9))
                            .clickable { onAdminClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Login",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAF8)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { WhatsAppUtils.initiateGeneralInquiry(context) },
                containerColor = Color(0xFF25D366), // Official WhatsApp Green
                contentColor = Color.White,
                modifier = Modifier
                    .testTag("whatsapp_home_fab")
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp) // 2rem / rounded-2xl feel
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = "WhatsApp")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Chat with Us", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF8FAF8))
        ) {
            // Search Bar Component - styled as modern pill in #EFF2EF
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_bar_input"),
                    placeholder = { Text("Search products (e.g. Paracetamol)", color = Color(0xFF1B1D1A).copy(alpha = 0.5f)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF1B1D1A).copy(alpha = 0.6f)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = Color(0xFF1B1D1A).copy(alpha = 0.6f)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF2E7D32),
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFEFF2EF),
                        unfocusedContainerColor = Color(0xFFEFF2EF),
                        focusedTextColor = Color(0xFF1B1D1A),
                        unfocusedTextColor = Color(0xFF1B1D1A)
                    )
                )
            }

            // Search Results overlay vs Standard Category Grid
            if (searchQuery.isNotBlank()) {
                SearchResultsList(
                    searchResults = filteredProducts,
                    onProductClick = onProductClick,
                    query = searchQuery
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        val featured = remember(products) {
                            products.filter { it.featured && it.active }
                        }
                        
                        val bannerCount = if (featured.isNotEmpty()) featured.size else 3
                        val bannerPagerState = rememberPagerState(pageCount = { bannerCount })

                        // Automatic transition every 4 seconds
                        LaunchedEffect(bannerCount) {
                            if (bannerCount > 1) {
                                while (true) {
                                    delay(4000)
                                    val nextPage = (bannerPagerState.currentPage + 1) % bannerCount
                                    bannerPagerState.animateScrollToPage(nextPage)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFE8F5E9)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HorizontalPager(
                                    state = bannerPagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    if (featured.isNotEmpty()) {
                                        // Display Featured Product Slide
                                        val product = featured[page]
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { onProductClick(product.id) }
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF2E7D32))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "FEATURED",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = product.productName,
                                                    color = Color(0xFF1B1D1A),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = product.description.ifBlank { "High quality formulation" },
                                                    color = Color(0xFF2E7D32),
                                                    fontSize = 11.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 14.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.7f)
                                                    .aspectRatio(1.2f)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                PharmaImage(
                                                    imageSource = product.image,
                                                    contentDescription = product.productName,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                    } else {
                                        // Display Fallback Promo Slides
                                        val (title, subtitle, bgColor) = when (page) {
                                            0 -> Triple(
                                                "Your Trusted Healthcare Partner",
                                                "Explore our digital pharmaceutical catalog. Leading formulations in human & veterinary medicine.",
                                                Color(0xFFE8F5E9)
                                            )
                                            1 -> Triple(
                                                "Quality Medical & Pet Products",
                                                "Surgical equipment, sterile gloves, pet dewormers, vitamins, and healthcare supplies.",
                                                Color(0xFFF1F8E9)
                                            )
                                            else -> Triple(
                                                "Direct WhatsApp Inquiry",
                                                "Click on any product to directly inquire about packing sizes and estimated pricing on WhatsApp.",
                                                Color(0xFFE0F2F1)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(bgColor)
                                                .padding(20.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Column {
                                                Text(
                                                    text = title,
                                                    color = Color(0xFF1B1D1A),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = subtitle,
                                                    color = Color(0xFF2E7D32),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                // Banner Indicators
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    repeat(bannerCount) { index ->
                                        val active = bannerPagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .size(if (active) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) Color(0xFF2E7D32)
                                                    else Color(0xFF2E7D32).copy(alpha = 0.3f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Product Categories",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1B1D1A),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    // Display Category Cards
                    items(categories) { category ->
                        // Calculate count
                        val count = products.count { it.category == category.name }
                        CategoryCard(
                            category = category,
                            productCount = count,
                            onClick = { onCategoryClick(category.name) }
                        )
                    }
                    
                    item {
                        Spacer(modifier = Modifier.height(80.dp)) // Safe padding for WhatsApp FAB
                    }
                }
            }
        }
    }
}

fun getCategoryColors(categoryName: String): Pair<Color, Color> {
    return when {
        categoryName.contains("human", ignoreCase = true) -> Pair(Color(0xFFE8F5E9), Color(0xFF2E7D32))
        categoryName.contains("vet", ignoreCase = true) || categoryName.contains("veterinary", ignoreCase = true) -> Pair(Color(0xFFF1F8E9), Color(0xFF33691E))
        categoryName.contains("surgical", ignoreCase = true) -> Pair(Color(0xFFE0F2F1), Color(0xFF006064))
        categoryName.contains("pet", ignoreCase = true) -> Pair(Color(0xFFF9FBE7), Color(0xFFE65100))
        else -> Pair(Color(0xFFEFF2EF), Color(0xFF2E7D32))
    }
}

@Composable
fun CategoryCard(
    category: Category,
    productCount: Int,
    onClick: () -> Unit
) {
    val (bgColor, accentColor) = getCategoryColors(category.name)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable(onClick = onClick)
            .testTag("category_card_${category.name.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(32.dp), // Extremely rounded shape as in the HTML design
        colors = CardDefaults.cardColors(
            containerColor = bgColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Category Cover Image
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
            ) {
                PharmaImage(
                    imageSource = category.image,
                    contentDescription = category.name,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Info Section
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = getCategoryIcon(category.icon)
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = category.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF1B1D1A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$productCount Products",
                    color = Color(0xFF1B1D1A).copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SearchResultsList(
    searchResults: List<Product>,
    onProductClick: (String) -> Unit,
    query: String
) {
    if (searchResults.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No products found for \"$query\"",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Try searching with a different chemical name or category",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Found ${searchResults.size} matches",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            items(searchResults) { product ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProductClick(product.id) }
                        .testTag("search_result_card_${product.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            PharmaImage(
                                imageSource = product.image,
                                contentDescription = product.productName,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = product.productName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = product.category,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = product.packSize,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

fun getCategoryIcon(iconName: String): ImageVector {
    return when (iconName.lowercase()) {
        "medical_services" -> Icons.Default.MedicalServices
        "pets" -> Icons.Default.Pets
        "healing" -> Icons.Default.Healing
        "category" -> Icons.Default.LocalPharmacy
        else -> Icons.Default.LocalPharmacy
    }
}
