package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Product
import com.example.model.StorageFolder
import com.example.model.StorageImage
import com.example.service.FirebaseService
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.Folder
import androidx.compose.ui.text.style.TextOverflow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    productId: String?, // Null when adding, ID when editing
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val context = LocalContext.current
    
    LaunchedEffect(Unit) {
        if (!FirebaseService.isAdminLoggedIn()) {
            Toast.makeText(context, "Unauthorized access. Please login first.", Toast.LENGTH_LONG).show()
            onBackClick()
        }
    }
    val categories by FirebaseService.getCategories().collectAsState(initial = emptyList())
    val allProducts by FirebaseService.getProducts(showInactive = true).collectAsState(initial = emptyList())

    // Form States
    var productName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageSource by remember { mutableStateOf("") }
    var packSize by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var composition by remember { mutableStateOf("") }
    var manufacturer by remember { mutableStateOf("") }
    var featured by remember { mutableStateOf(false) }

    var isEditMode by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    
    // Image Upload States
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0.0) }

    // Load existing product if editing
    LaunchedEffect(productId, allProducts) {
        if (!productId.isNullOrBlank()) {
            val existing = allProducts.find { it.id == productId }
            if (existing != null) {
                isEditMode = true
                productName = existing.productName
                selectedCategory = existing.category
                description = existing.description
                imageSource = existing.image
                packSize = existing.packSize
                price = existing.price
                active = existing.active
                composition = existing.composition
                manufacturer = existing.manufacturer
                featured = existing.featured
            }
        }
    }

    // Set first available category as default if none selected
    LaunchedEffect(categories) {
        if (selectedCategory.isBlank() && categories.isNotEmpty()) {
            selectedCategory = categories.first().name
        }
    }

    var showStoragePickerDialog by remember { mutableStateOf(false) }

    // Photo Gallery Launcher (with dynamic upload functionality)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploading = true
            uploadProgress = 0.0
            FirebaseService.uploadProductImage(
                imageUri = uri,
                onProgress = { progress ->
                    uploadProgress = progress
                },
                onResult = { success, downloadUrl ->
                    isUploading = false
                    if (success && downloadUrl != null) {
                        imageSource = downloadUrl
                        Toast.makeText(context, "Image uploaded successfully!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Image upload failed. Entering URI locally.", Toast.LENGTH_SHORT).show()
                        imageSource = uri.toString()
                    }
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Product" else "Add New Product", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B1D1A)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("add_edit_product_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF2E7D32)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAF8)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF8FAF8))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Product Name
            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Product Name *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Category Dropdown Selection
            var dropdownExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Product Category *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("add_product_category_select"),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategory = category.name
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Pack Size
            OutlinedTextField(
                value = packSize,
                onValueChange = { packSize = it },
                label = { Text("Pack Size (e.g. 10x10 Tablets, 100ml)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_pack_size_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Chemical Composition
            OutlinedTextField(
                value = composition,
                onValueChange = { composition = it },
                label = { Text("Chemical Composition (e.g. Amoxicillin Trihydrate IP)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_composition_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Manufacturer / Brand
            OutlinedTextField(
                value = manufacturer,
                onValueChange = { manufacturer = it },
                label = { Text("Manufacturer / Brand (e.g. GSK, Cipla)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_manufacturer_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Price (Optional)
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Estimated Price (Optional, e.g. ₹150)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_price_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Chemical / Product Description") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("add_product_description_input"),
                maxLines = 5,
                shape = RoundedCornerShape(12.dp)
            )

            // Product Image (Dual Option: Manual URL & Gallery Upload)
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Product Image",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = imageSource,
                        onValueChange = { imageSource = it },
                        label = { Text("Image URL or Placeholder") },
                        placeholder = { Text("e.g. prod_paracetamol or http://...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_product_image_url_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    // Upload Button
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Upload Photo")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Storage Picker Trigger Button
                TextButton(
                    onClick = { showStoragePickerDialog = true },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color(0xFF2E7D32)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose from Storage Manager", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }

                // Show live uploading progress
                AnimatedVisibility(visible = isUploading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (uploadProgress / 100.0).toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Uploading Image: ${uploadProgress.toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Active/Availability Toggle Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Product Availability Status",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Toggle to hide or show product in catalog",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    modifier = Modifier.testTag("add_product_active_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            // Featured Toggle Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Featured Product",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Toggle to display this product in the home screen banner slider",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = featured,
                    onCheckedChange = { featured = it },
                    modifier = Modifier.testTag("add_product_featured_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Button
            Button(
                onClick = {
                    if (productName.isBlank() || selectedCategory.isBlank()) {
                        Toast.makeText(context, "Please complete required fields (*)", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSaving = true

                    val localImage = imageSource.ifBlank { "prod_paracetamol" }
                    val product = Product(
                        id = productId ?: "",
                        productName = productName.trim(),
                        category = selectedCategory,
                        description = description.trim(),
                        image = localImage,
                        packSize = packSize.trim(),
                        price = price.trim(),
                        active = active,
                        composition = composition.trim(),
                        manufacturer = manufacturer.trim(),
                        featured = featured,
                        updatedAt = System.currentTimeMillis()
                    )

                    if (isEditMode) {
                        FirebaseService.updateProduct(product) { success, error ->
                            isSaving = false
                            if (success) {
                                Toast.makeText(context, "Product updated successfully!", Toast.LENGTH_SHORT).show()
                                onSaveSuccess()
                            } else {
                                Toast.makeText(context, "Error updating: $error", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        FirebaseService.addProduct(product) { success, error ->
                            isSaving = false
                            if (success) {
                                Toast.makeText(context, "Product added successfully!", Toast.LENGTH_SHORT).show()
                                onSaveSuccess()
                            } else {
                                Toast.makeText(context, "Error adding: $error", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_product_save_button"),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2E7D32)
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isEditMode) "Save Changes" else "Publish Product",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showStoragePickerDialog) {
        ImagePickerFromStorageDialog(
            onDismiss = { showStoragePickerDialog = false },
            onImageSelected = { selectedUrl ->
                imageSource = selectedUrl
            }
        )
    }
}

@Composable
fun ImagePickerFromStorageDialog(
    onDismiss: () -> Unit,
    onImageSelected: (String) -> Unit
) {
    val folders by FirebaseService.localFolders.collectAsState()
    val images by FirebaseService.localImages.collectAsState()
    var currentFolderPath by remember { mutableStateOf("products") }

    val currentFolders = remember(folders, currentFolderPath) {
        folders.filter { it.parentPath == currentFolderPath }
    }
    val currentImages = remember(images, currentFolderPath) {
        images.filter { it.folderPath == currentFolderPath }
    }

    val parentPath = remember(currentFolderPath) {
        if (currentFolderPath == "products") {
            "products"
        } else {
            val lastSlash = currentFolderPath.lastIndexOf('/')
            if (lastSlash == -1 || lastSlash == 0) "products" else currentFolderPath.substring(0, lastSlash)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose from Storage Manager", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
            ) {
                // Path header with back arrow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentFolderPath != "products") {
                        IconButton(
                            onClick = { currentFolderPath = parentPath },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF2E7D32))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(currentFolderPath, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Folders
                    if (currentFolders.isNotEmpty()) {
                        items(currentFolders) { folder ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { currentFolderPath = folder.path },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFF2E7D32))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(folder.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Images (displayed in chunks of 2 for grid layout inside LazyColumn)
                    if (currentImages.isNotEmpty()) {
                        val chunks = currentImages.chunked(2)
                        items(chunks) { rowImages ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowImages.forEach { img ->
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable {
                                                onImageSelected(img.url)
                                                onDismiss()
                                            },
                                        colors = CardDefaults.cardColors(containerColor = Color.White)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            com.example.ui.widgets.PharmaImage(
                                                imageSource = img.url,
                                                contentDescription = img.name,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .align(Alignment.BottomCenter)
                                                    .background(Color.Black.copy(alpha = 0.5f))
                                                    .padding(4.dp)
                                            ) {
                                                Text(
                                                    text = img.name,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowImages.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (currentFolders.isEmpty() && currentImages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("This folder is empty.", fontSize = 13.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
