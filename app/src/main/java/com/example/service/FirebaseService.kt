package com.example.service

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.Category
import com.example.model.Product
import com.example.model.StorageFolder
import com.example.model.StorageImage
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

object FirebaseService {
    private const val TAG = "FirebaseService"
    
    private var isFirebaseInitialized = false
    
    // Fallback Local States
    private val _localCategories = MutableStateFlow<List<Category>>(emptyList())
    val localCategories: StateFlow<List<Category>> = _localCategories.asStateFlow()
    
    private val _localProducts = MutableStateFlow<List<Product>>(emptyList())
    val localProducts: StateFlow<List<Product>> = _localProducts.asStateFlow()

    private val _localIsLoggedIn = MutableStateFlow(false)
    val localIsLoggedIn: StateFlow<Boolean> = _localIsLoggedIn.asStateFlow()

    // Storage Manager Local States
    private val _localFolders = MutableStateFlow<List<StorageFolder>>(emptyList())
    val localFolders: StateFlow<List<StorageFolder>> = _localFolders.asStateFlow()

    private val _localImages = MutableStateFlow<List<StorageImage>>(emptyList())
    val localImages: StateFlow<List<StorageImage>> = _localImages.asStateFlow()

    init {
        // Populate local fallback data
        setupLocalFallbackData()
    }

    fun initialize(context: Context) {
        try {
            val apps = FirebaseApp.getApps(context)
            val app = if (apps.isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            }
            
            // Validate options
            val options = app?.options
            if (options != null && !options.projectId.isNullOrBlank() && options.projectId != "placeholder") {
                // Try to get Firestore to be 100% sure it's initialized and configured
                FirebaseFirestore.getInstance()
                isFirebaseInitialized = true
                Log.d(TAG, "Firebase and Firestore successfully verified")
            } else {
                isFirebaseInitialized = false
                Log.w(TAG, "Firebase options are missing or invalid.")
            }
        } catch (e: Exception) {
            isFirebaseInitialized = false
            Log.e(TAG, "Firebase verification failed, running in Fallback Demo Mode: ${e.message}")
        }
    }

    fun isFirebaseAvailable(): Boolean = isFirebaseInitialized

    // --- AUTHENTICATION ---
    
    fun isAdminLoggedIn(): Boolean {
        return if (isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().currentUser != null
            } catch (e: Exception) {
                _localIsLoggedIn.value
            }
        } else {
            _localIsLoggedIn.value
        }
    }

    fun loginAdmin(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            val exception = task.exception
                            if (email.trim() == "admin@srisai.com" && password == "admin123" &&
                                (exception is com.google.firebase.auth.FirebaseAuthInvalidUserException ||
                                 exception?.message?.contains("no user record", ignoreCase = true) == true ||
                                 exception?.message?.contains("user-not-found", ignoreCase = true) == true)) {
                                // Default admin doesn't exist yet, auto-create under Firebase Auth
                                FirebaseAuth.getInstance().createUserWithEmailAndPassword(email.trim(), password)
                                    .addOnCompleteListener { signUpTask ->
                                        if (signUpTask.isSuccessful) {
                                            onResult(true, null)
                                        } else {
                                            onResult(false, signUpTask.exception?.localizedMessage ?: "Failed to auto-create default admin")
                                        }
                                    }
                            } else {
                                onResult(false, exception?.localizedMessage ?: "Login failed")
                            }
                        }
                    }
            } catch (e: Exception) {
                // Fallback login
                performFallbackLogin(email, password, onResult)
            }
        } else {
            performFallbackLogin(email, password, onResult)
        }
    }

    private fun performFallbackLogin(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        // Predefined fallback credentials
        if (email.trim() == "admin@srisai.com" && password == "admin123") {
            _localIsLoggedIn.value = true
            onResult(true, null)
        } else {
            onResult(false, "Invalid credentials. Use admin@srisai.com / admin123")
        }
    }

    fun logoutAdmin() {
        if (isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Exception) {
                Log.e(TAG, "FirebaseAuth signout error: ${e.message}")
            }
        }
        _localIsLoggedIn.value = false
    }

    // --- CATEGORIES ---

    fun getCategories(): Flow<List<Category>> {
        if (isFirebaseAvailable()) {
            return callbackFlow {
                var listenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
                try {
                    listenerRegistration = FirebaseFirestore.getInstance().collection("Categories")
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                close(error)
                                return@addSnapshotListener
                            }
                            val categories = snapshot?.documents?.mapNotNull { doc ->
                                doc.toObject(Category::class.java)
                            } ?: emptyList()
                            trySend(categories)
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "Firestore error, falling back to local categories: ${e.message}")
                    trySend(_localCategories.value)
                }
                awaitClose {
                    listenerRegistration?.remove()
                }
            }
        } else {
            return _localCategories
        }
    }

    fun addCategory(category: Category, onResult: (Boolean, String?) -> Unit) {
        if (!isAdminLoggedIn()) {
            onResult(false, "Unauthorized: Admin session required.")
            return
        }
        if (isFirebaseAvailable()) {
            try {
                FirebaseFirestore.getInstance().collection("Categories")
                    .document(category.name)
                    .set(category)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            onResult(false, task.exception?.localizedMessage)
                        }
                    }
            } catch (e: Exception) {
                addLocalCategory(category, onResult)
            }
        } else {
            addLocalCategory(category, onResult)
        }
    }

    private fun addLocalCategory(category: Category, onResult: (Boolean, String?) -> Unit) {
        val current = _localCategories.value.toMutableList()
        if (current.any { it.name.equals(category.name, ignoreCase = true) }) {
            onResult(false, "Category already exists locally")
        } else {
            current.add(category)
            _localCategories.value = current
            onResult(true, null)
        }
    }

    // --- PRODUCTS ---

    fun getProducts(showInactive: Boolean = true): Flow<List<Product>> {
        if (isFirebaseAvailable()) {
            return callbackFlow {
                var listenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null
                try {
                    val query = FirebaseFirestore.getInstance().collection("Products")
                        .orderBy("createdAt", Query.Direction.DESCENDING)

                    listenerRegistration = query.addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }
                        val products = snapshot?.documents?.mapNotNull { doc ->
                            val prod = doc.toObject(Product::class.java)
                            prod?.copy(id = doc.id)
                        } ?: emptyList()
                        
                        val filtered = if (showInactive) products else products.filter { it.active }
                        trySend(filtered)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Firestore error, falling back to local products: ${e.message}")
                    trySend(filterLocalProducts(showInactive))
                }
                awaitClose {
                    listenerRegistration?.remove()
                }
            }
        } else {
            return _localProducts.map { products ->
                if (showInactive) products else products.filter { it.active }
            }
        }
    }

    private fun filterLocalProducts(showInactive: Boolean): List<Product> {
        val list = _localProducts.value
        return if (showInactive) list else list.filter { it.active }
    }

    fun addProduct(product: Product, onResult: (Boolean, String?) -> Unit) {
        if (!isAdminLoggedIn()) {
            onResult(false, "Unauthorized: Admin session required.")
            return
        }
        if (isFirebaseAvailable()) {
            try {
                val db = FirebaseFirestore.getInstance()
                val docRef = db.collection("Products").document()
                val productWithId = product.copy(id = docRef.id, createdAt = System.currentTimeMillis())
                docRef.set(productWithId)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            onResult(false, task.exception?.localizedMessage)
                        }
                    }
            } catch (e: Exception) {
                addLocalProduct(product, onResult)
            }
        } else {
            addLocalProduct(product, onResult)
        }
    }

    private fun addLocalProduct(product: Product, onResult: (Boolean, String?) -> Unit) {
        val current = _localProducts.value.toMutableList()
        val newProd = product.copy(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis()
        )
        current.add(0, newProd)
        _localProducts.value = current
        onResult(true, null)
    }

    fun updateProduct(product: Product, onResult: (Boolean, String?) -> Unit) {
        if (!isAdminLoggedIn()) {
            onResult(false, "Unauthorized: Admin session required.")
            return
        }
        if (isFirebaseAvailable() && product.id.isNotBlank()) {
            try {
                FirebaseFirestore.getInstance().collection("Products")
                    .document(product.id)
                    .set(product)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            onResult(false, task.exception?.localizedMessage)
                        }
                    }
            } catch (e: Exception) {
                updateLocalProduct(product, onResult)
            }
        } else {
            updateLocalProduct(product, onResult)
        }
    }

    private fun updateLocalProduct(product: Product, onResult: (Boolean, String?) -> Unit) {
        val current = _localProducts.value.toMutableList()
        val index = current.indexOfFirst { it.id == product.id }
        if (index != -1) {
            current[index] = product
            _localProducts.value = current
            onResult(true, null)
        } else {
            onResult(false, "Product not found locally")
        }
    }

    fun deleteProduct(productId: String, onResult: (Boolean, String?) -> Unit) {
        if (!isAdminLoggedIn()) {
            onResult(false, "Unauthorized: Admin session required.")
            return
        }
        if (isFirebaseAvailable() && productId.isNotBlank()) {
            try {
                 FirebaseFirestore.getInstance().collection("Products")
                    .document(productId)
                    .delete()
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            onResult(false, task.exception?.localizedMessage)
                        }
                    }
            } catch (e: Exception) {
                deleteLocalProduct(productId, onResult)
            }
        } else {
            deleteLocalProduct(productId, onResult)
        }
    }

    private fun deleteLocalProduct(productId: String, onResult: (Boolean, String?) -> Unit) {
        val current = _localProducts.value.toMutableList()
        val removed = current.removeIf { it.id == productId }
        _localProducts.value = current
        if (removed) {
            onResult(true, null)
        } else {
            onResult(false, "Product not found locally")
        }
    }

    // --- IMAGE STORAGE ---

    fun uploadProductImage(imageUri: Uri, onProgress: (Double) -> Unit, onResult: (Boolean, String?) -> Unit) {
        if (!isAdminLoggedIn()) {
            onResult(false, "Unauthorized: Admin session required.")
            return
        }
        if (isFirebaseAvailable()) {
            try {
                val storageRef = FirebaseStorage.getInstance().reference
                val filename = "products/${UUID.randomUUID()}.jpg"
                val fileRef = storageRef.child(filename)

                val uploadTask = fileRef.putFile(imageUri)
                uploadTask.addOnProgressListener { taskSnapshot ->
                    val progress = (100.0 * taskSnapshot.bytesTransferred) / taskSnapshot.totalByteCount
                    onProgress(progress)
                }.addOnSuccessListener {
                    fileRef.downloadUrl.addOnSuccessListener { uri ->
                        onResult(true, uri.toString())
                    }.addOnFailureListener { e ->
                        onResult(false, "Failed to get download URL: ${e.localizedMessage}")
                    }
                }.addOnFailureListener { e ->
                    onResult(false, "Upload failed: ${e.localizedMessage}")
                }
            } catch (e: Exception) {
                // Fallback upload (just returns the uri as a mock url string)
                onResult(true, imageUri.toString())
            }
        } else {
            // Local fallback simulates loading and returns the local uri string
            onProgress(100.0)
            onResult(true, imageUri.toString())
        }
    }

    // --- STORAGE MANAGER API ---

    fun createFolder(name: String, parentPath: String = "products", onResult: (Boolean, String?) -> Unit) {
        val path = if (parentPath.isEmpty()) name else "$parentPath/$name"
        val existing = _localFolders.value.any { it.path.equals(path, ignoreCase = true) }
        if (existing) {
            onResult(false, "Folder already exists")
            return
        }
        val newFolder = StorageFolder(name, path, parentPath)
        _localFolders.value = _localFolders.value + newFolder
        onResult(true, null)
    }

    fun renameFolder(oldPath: String, newName: String, onResult: (Boolean, String?) -> Unit) {
        val folders = _localFolders.value.toMutableList()
        val index = folders.indexOfFirst { it.path == oldPath }
        if (index == -1) {
            onResult(false, "Folder not found")
            return
        }
        val oldFolder = folders[index]
        val parent = oldFolder.parentPath
        val newPath = if (parent.isEmpty()) newName else "$parent/$newName"
        
        // Update folder name and path
        folders[index] = oldFolder.copy(name = newName, path = newPath)
        _localFolders.value = folders

        // Update any images inside this folder to point to the new folderPath
        val updatedImages = _localImages.value.map { img ->
            if (img.folderPath == oldPath) {
                img.copy(folderPath = newPath)
            } else {
                img
            }
        }
        _localImages.value = updatedImages

        onResult(true, null)
    }

    fun deleteFolder(path: String, onResult: (Boolean, String?) -> Unit) {
        val folders = _localFolders.value.toMutableList()
        val index = folders.indexOfFirst { it.path == path }
        if (index == -1) {
            onResult(false, "Folder not found")
            return
        }
        folders.removeAt(index)
        _localFolders.value = folders

        // Delete all images inside that folder as well
        val updatedImages = _localImages.value.filter { it.folderPath != path }
        _localImages.value = updatedImages

        onResult(true, null)
    }

    fun uploadImageToFolder(
        folderPath: String,
        name: String,
        imageUri: Uri,
        onProgress: (Double) -> Unit,
        onResult: (Boolean, String?) -> Unit
    ) {
        uploadProductImage(imageUri, onProgress) { success, url ->
            if (success && url != null) {
                val newImg = StorageImage(
                    id = UUID.randomUUID().toString(),
                    name = name.ifBlank { "Image_${System.currentTimeMillis()}" },
                    url = url,
                    folderPath = folderPath
                )
                _localImages.value = _localImages.value + newImg
                onResult(true, url)
            } else {
                onResult(false, url ?: "Upload failed")
            }
        }
    }

    fun deleteImages(imageIds: List<String>, onResult: (Boolean, String?) -> Unit) {
        val before = _localImages.value.size
        _localImages.value = _localImages.value.filter { it.id !in imageIds }
        val deleted = before - _localImages.value.size
        if (deleted > 0) {
            onResult(true, null)
        } else {
            onResult(false, "No images deleted")
        }
    }

    fun moveImages(imageIds: List<String>, targetFolderPath: String, onResult: (Boolean, String?) -> Unit) {
        val updated = _localImages.value.map { img ->
            if (img.id in imageIds) {
                img.copy(folderPath = targetFolderPath)
            } else {
                img
            }
        }
        _localImages.value = updated
        onResult(true, null)
    }

    // --- SETUP FALLBACK DATA ---

    private fun setupLocalFallbackData() {
        // Standard Categories
        val cats = listOf(
            Category("Human Medicines", "cover_human", "medical_services"),
            Category("Veterinary Medicines", "cover_vet", "pets"),
            Category("Surgical Products", "cover_surgical", "healing"),
            Category("Pet Products", "cover_pet", "category"),
            Category("Redwin Products", "cover_redwin", "medication")
        )
        _localCategories.value = cats

        // Standard Products
        val prods = listOf(
            // Human Medicines
            Product(
                id = "h1",
                productName = "Paracetamol Tablets IP 500mg",
                category = "Human Medicines",
                description = "Effective relief from pain and fever. Formulated strictly according to Pharmacopoeia standards. Suitable for adults and children over 12.",
                image = "prod_paracetamol",
                packSize = "10 x 10 Tablets Strip",
                price = "₹120",
                active = true
            ),
            Product(
                id = "h2",
                productName = "Amoxicillin Capsules 500mg",
                category = "Human Medicines",
                description = "Broad-spectrum prescription antibiotic used to treat bacterial infections of the respiratory tract, urinary tract, and skin.",
                image = "prod_amox",
                packSize = "10 Capsules Strip",
                price = "₹280",
                active = true
            ),
            Product(
                id = "h3",
                productName = "Metformin Hydrochloride 500mg",
                category = "Human Medicines",
                description = "Oral anti-diabetic medication used for managing Type 2 Diabetes. Helps control blood sugar levels in combination with diet and exercise.",
                image = "prod_metformin",
                packSize = "15 Tablets Strip",
                price = "₹85",
                active = true
            ),
            Product(
                id = "h4",
                productName = "Cetirizine Hydrochloride 10mg",
                category = "Human Medicines",
                description = "Non-drowsy 24-hour antihistamine providing rapid relief from seasonal allergies, hay fever, sneezing, runny nose, and itchy eyes.",
                image = "prod_cetirizine",
                packSize = "10 Tablets Strip",
                price = "₹45",
                active = true
            ),

            // Veterinary Medicines
            Product(
                id = "v1",
                productName = "Ivermectin Oral Solution 1% w/v",
                category = "Veterinary Medicines",
                description = "Highly effective anti-parasitic treatment for livestock including sheep, cattle, and goats. Controls internal and external parasites.",
                image = "prod_ivermectin",
                packSize = "100ml Bottle",
                price = "₹350",
                active = true
            ),
            Product(
                id = "v2",
                productName = "Albendazole Oral Suspension 2.5%",
                category = "Veterinary Medicines",
                description = "Broad-spectrum dewormer for cattle and livestock. Eliminates roundworms, lungworms, tapeworms, and fluke infections.",
                image = "prod_albendazole",
                packSize = "500ml Bottle",
                price = "₹220",
                active = true
            ),
            Product(
                id = "v3",
                productName = "Enrofloxacin Injection 10%",
                category = "Veterinary Medicines",
                description = "Powerful injectable anti-infective antibiotic for livestock. Highly effective for respiratory, enteric, and secondary infections.",
                image = "prod_enro",
                packSize = "50ml Vial",
                price = "₹180",
                active = true
            ),

            // Surgical Products
            Product(
                id = "s1",
                productName = "Sterile Latex Surgical Gloves",
                category = "Surgical Products",
                description = "Pre-powdered sterile gloves for medical and surgical settings. Provides extreme sensitivity and fits comfortably like a second skin.",
                image = "prod_gloves",
                packSize = "50 Pairs Box",
                price = "₹750",
                active = true
            ),
            Product(
                id = "s2",
                productName = "3-Ply Surgical Face Masks",
                category = "Surgical Products",
                description = "High-filtration face masks with comfortable elastic earloops and adjustable nose clip. Fluid-resistant and skin-friendly fabric.",
                image = "prod_mask",
                packSize = "50 Masks Box",
                price = "₹150",
                active = true
            ),
            Product(
                id = "s3",
                productName = "Sterile Gauze Swabs 10cm x 10cm",
                category = "Surgical Products",
                description = "Absorbing medical cotton gauze pads. Sterile and free from loose threads, perfect for wound dressing, padding, and cleansing.",
                image = "prod_gauze",
                packSize = "100 Swabs Box",
                price = "₹320",
                active = true
            ),

            // Pet Products
            Product(
                id = "p1",
                productName = "Broad-Spectrum Pet Dewormer",
                category = "Pet Products",
                description = "Oral chewable tablets for dogs and cats. Safely and effectively treats major intestinal parasites including tapeworms and hookworms.",
                image = "prod_dewormer",
                packSize = "6 Tablets Pack",
                price = "₹450",
                active = true
            ),
            Product(
                id = "p2",
                productName = "Flea and Tick Dog Collar",
                category = "Pet Products",
                description = "8-month continuous prevention collar. Waterproof, non-greasy, and releases natural active ingredients to repel pests effectively.",
                image = "prod_collar",
                packSize = "1 Unit Pack",
                price = "₹890",
                active = true
            ),
            Product(
                id = "p3",
                productName = "Pet Calcium & Vitamin D3 Syrup",
                category = "Pet Products",
                description = "Highly palatable liquid nutritional supplement. Supports bone growth, joint flexibility, and healthy teeth in puppies and dogs.",
                image = "prod_calcium",
                packSize = "200ml Bottle",
                price = "₹190",
                active = true
            ),
            
            // Redwin Products
            Product(
                id = "r1",
                productName = "Redwin Sorbolene Moisturiser with Vitamin E",
                category = "Redwin Products",
                description = "Australia's leading Sorbolene brand. Protects skin moisture, ideal for dry and sensitive skin. Free from fragrance, colour, and parabens.",
                image = "prod_redwin_sorbolene",
                packSize = "500ml Pump Bottle",
                price = "₹650",
                active = true,
                composition = "Sorbolene, Vitamin E, Glycerin",
                manufacturer = "Redwin Australia",
                featured = true
            ),
            Product(
                id = "r2",
                productName = "Redwin Coal Tar Shampoo for Dry Scalp",
                category = "Redwin Products",
                description = "Specifically formulated to reduce flaking, soothe itching, and cleanse the scalp. Restores healthy scalp condition and leaves hair soft.",
                image = "prod_redwin_coaltar",
                packSize = "250ml Bottle",
                price = "₹450",
                active = true,
                composition = "Coal Tar, Aloe Vera Extract",
                manufacturer = "Redwin Australia",
                featured = false
            ),
            Product(
                id = "r3",
                productName = "Redwin Coconut Balm with 100% Organic Coconut Oil",
                category = "Redwin Products",
                description = "Deeply moisturizing multi-purpose balm. Perfect for dry lips, hands, elbows, and heels. Formulated with organic coconut oil.",
                image = "prod_redwin_coconut",
                packSize = "25g Tube",
                price = "₹290",
                active = true,
                composition = "Organic Coconut Oil, Jojoba Oil",
                manufacturer = "Redwin Australia",
                featured = false
            )
        )
        _localProducts.value = prods

        val folders = listOf(
            StorageFolder("Human Medicines", "products/Human Medicines"),
            StorageFolder("Veterinary Medicines", "products/Veterinary Medicines"),
            StorageFolder("Surgical Products", "products/Surgical Products"),
            StorageFolder("Pet Products", "products/Pet Products"),
            StorageFolder("Redwin Products", "products/Redwin Products")
        )
        _localFolders.value = folders

        val images = listOf(
            // Human Medicines
            StorageImage("i1", "Paracetamol", "prod_paracetamol", "products/Human Medicines"),
            StorageImage("i2", "Amoxicillin", "prod_amox", "products/Human Medicines"),
            StorageImage("i3", "Metformin", "prod_metformin", "products/Human Medicines"),
            StorageImage("i4", "Cetirizine", "prod_cetirizine", "products/Human Medicines"),
            
            // Veterinary Medicines
            StorageImage("i5", "Enrofloxacin", "prod_enro", "products/Veterinary Medicines"),
            StorageImage("i6", "Ivermectin", "prod_ivermectin", "products/Veterinary Medicines"),
            StorageImage("i7", "Albendazole", "prod_albendazole", "products/Veterinary Medicines"),
            
            // Surgical Products
            StorageImage("i8", "Surgical Gloves", "prod_gloves", "products/Surgical Products"),
            StorageImage("i9", "Face Mask", "prod_mask", "products/Surgical Products"),
            StorageImage("i10", "Sterile Gauze", "prod_gauze", "products/Surgical Products"),
            
            // Pet Products
            StorageImage("i11", "Dewormer", "prod_dewormer", "products/Pet Products"),
            StorageImage("i12", "Flea Collar", "prod_collar", "products/Pet Products"),
            StorageImage("i13", "Calcium Syrup", "prod_calcium", "products/Pet Products"),

            // Redwin Products
            StorageImage("i14", "Sorbolene Moisturiser", "prod_redwin_sorbolene", "products/Redwin Products"),
            StorageImage("i15", "Coal Tar Shampoo", "prod_redwin_coaltar", "products/Redwin Products"),
            StorageImage("i16", "Coconut Balm", "prod_redwin_coconut", "products/Redwin Products")
        )
        _localImages.value = images
    }
}
