package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.service.FirebaseService
import com.example.ui.screens.AddEditProductScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.CategoryScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.ProductDetailsScreen

object PharmaRoutes {
    const val CUSTOMER_HOME = "customer_home"
    const val CATEGORY_SCREEN = "category_screen/{categoryName}"
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val ADMIN_LOGIN = "admin_login"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADD_EDIT_PRODUCT = "add_edit_product?productId={productId}"

    fun categoryScreen(categoryName: String) = "category_screen/$categoryName"
    fun productDetail(productId: String) = "product_detail/$productId"
    fun addEditProduct(productId: String? = null) = if (productId != null) "add_edit_product?productId=$productId" else "add_edit_product"
}

@Composable
fun PharmaNavigation() {
    val navController = rememberNavController()

    // Determine default start destination (If admin is already signed in, go directly to dashboard or start with customer view)
    // Starting with Customer view is standard, as described in specs: "Customers do NOT need to login."
    val startDestination = PharmaRoutes.CUSTOMER_HOME

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // 1. Customer Home Screen
        composable(PharmaRoutes.CUSTOMER_HOME) {
            CustomerHomeScreen(
                onCategoryClick = { categoryName ->
                    navController.navigate(PharmaRoutes.categoryScreen(categoryName))
                },
                onProductClick = { productId ->
                    navController.navigate(PharmaRoutes.productDetail(productId))
                },
                onAdminClick = {
                    if (FirebaseService.isAdminLoggedIn()) {
                        navController.navigate(PharmaRoutes.ADMIN_DASHBOARD)
                    } else {
                        navController.navigate(PharmaRoutes.ADMIN_LOGIN)
                    }
                }
            )
        }

        // 2. Category Screen (3-column responsive product grid)
        composable(
            route = PharmaRoutes.CATEGORY_SCREEN,
            arguments = listOf(navArgument("categoryName") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            CategoryScreen(
                categoryName = categoryName,
                onProductClick = { productId ->
                    navController.navigate(PharmaRoutes.productDetail(productId))
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // 3. Product Details Screen (Image pager + Pinch to zoom + Order Button)
        composable(
            route = PharmaRoutes.PRODUCT_DETAIL,
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: ""
            ProductDetailsScreen(
                productId = productId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Secure Admin Login Screen
        composable(PharmaRoutes.ADMIN_LOGIN) {
            AdminLoginScreen(
                onLoginSuccess = {
                    // Navigate to Dashboard & clear backstack of Login
                    navController.navigate(PharmaRoutes.ADMIN_DASHBOARD) {
                        popUpTo(PharmaRoutes.ADMIN_LOGIN) { inclusive = true }
                    }
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // 5. Admin Dashboard Panel
        composable(PharmaRoutes.ADMIN_DASHBOARD) {
            AdminDashboardScreen(
                onAddProductClick = {
                    navController.navigate(PharmaRoutes.addEditProduct())
                },
                onEditProductClick = { productId ->
                    navController.navigate(PharmaRoutes.addEditProduct(productId))
                },
                onLogoutSuccess = {
                    // Return to customer home, clearing admin dashboard from history
                    navController.navigate(PharmaRoutes.CUSTOMER_HOME) {
                        popUpTo(PharmaRoutes.ADMIN_DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        // 6. Add or Edit Product Form Screen
        composable(
            route = PharmaRoutes.ADD_EDIT_PRODUCT,
            arguments = listOf(
                navArgument("productId") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId")
            AddEditProductScreen(
                productId = productId,
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                }
            )
        }
    }
}
