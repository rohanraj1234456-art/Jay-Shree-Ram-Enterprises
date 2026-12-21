package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Category
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JsrBrandBadge
import com.example.ui.components.LoadingPane
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductImage
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TempleGoldLight
import com.example.viewmodel.ProductSort
import com.example.viewmodel.StoreViewModel

@Composable
fun HomeScreen(
    viewModel: StoreViewModel,
    onProductClick: (String) -> Unit,
    onCartClick: () -> Unit,
    onAdminClick: () -> Unit
) {
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val cartItems by viewModel.resolvedCart.collectAsStateWithLifecycle()
    val cartBadge by viewModel.cartBadgeCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val inStockOnly by viewModel.inStockOnly.collectAsStateWithLifecycle()
    val featuredOnly by viewModel.featuredOnly.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val cartQtyMap = cartItems.associate { it.product.id to it.quantity }
    val activeCategories = (categoriesState as? UiState.Success)?.data?.filter { it.active } ?: emptyList()
    val activeCoupons = (couponsState as? UiState.Success)?.data?.filter { it.active } ?: emptyList()
    val totalCatalogCount = (productsState as? UiState.Success)?.data?.count { it.active } ?: 0

    Column(modifier = Modifier.fillMaxSize()) {
        // Branded Dark Espresso Store Header
        Surface(
            color = EspressoDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        JsrBrandBadge(size = 42.dp)
                        Column {
                            Text(
                                text = stringResource(R.string.brand_full_name),
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryCanvas,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Official Store • UPI Only",
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleGoldLight,
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onAdminClick,
                                modifier = Modifier.testTag("home_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Open Admin Dashboard",
                                    tint = TempleGoldLight
                                )
                            }
                        }
                        IconButton(
                            onClick = onCartClick,
                            modifier = Modifier.testTag("home_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartBadge > 0) {
                                        Badge(containerColor = SaffronPrimary, contentColor = Color.White) {
                                            Text("$cartBadge")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingBag,
                                    contentDescription = "Open cart",
                                    tint = IvoryCanvas
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = {
                        Text(
                            "Search diyas, saffron, brassware…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = SaffronPrimary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = IvoryCanvas,
                        focusedTextColor = EspressoDark,
                        unfocusedTextColor = EspressoDark,
                        focusedBorderColor = SaffronPrimary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_input")
                )
            }
        }

        if (productsState is UiState.Loading) {
            LoadingPane("Loading Jay Shree Ram Enterprises catalog…")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Editorial Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp)
                        .height(190.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1797874756152),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to EspressoDark.copy(alpha = 0.92f),
                                    0.58f to EspressoDark.copy(alpha = 0.65f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = SaffronPrimary,
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.upi_only_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                            Text(
                                text = "Authentic Heritage Essentials",
                                style = MaterialTheme.typography.headlineSmall,
                                color = IvoryCanvas
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pure pooja samagri, spices & handcrafted brass direct from our house.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryCanvas.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Active Coupon Banner
            if (activeCoupons.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeCoupons, key = { it.id }) { coupon ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable {
                                    viewModel.applyCoupon(coupon.code)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocalOffer,
                                        contentDescription = null,
                                        tint = SaffronPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "CODE: ${coupon.code}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EspressoDark
                                        )
                                        Text(
                                            text = coupon.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EspressoDark.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Shelf
            if (activeCategories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Shop by Category",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (selectedCategoryId != null) {
                                Text(
                                    text = "Show All",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SaffronPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.selectedCategoryId.value = null }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(activeCategories, key = { it.id }) { cat ->
                                CategoryChipCard(
                                    category = cat,
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        viewModel.selectedCategoryId.value =
                                            if (selectedCategoryId == cat.id) null else cat.id
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Filter & Sort Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = featuredOnly,
                            onClick = { viewModel.featuredOnly.value = !featuredOnly },
                            label = { Text("Featured") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EspressoDark,
                                selectedLabelColor = IvoryCanvas
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = inStockOnly,
                            onClick = { viewModel.inStockOnly.value = !inStockOnly },
                            label = { Text("In Stock") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EspressoDark,
                                selectedLabelColor = IvoryCanvas
                            )
                        )
                    }
                    items(ProductSort.entries) { sort ->
                        FilterChip(
                            selected = sortOption == sort,
                            onClick = { viewModel.sortOption.value = sort },
                            label = { Text(sort.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SaffronPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Empty catalog state vs Product Grid
            if (productsState is UiState.Error) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Inventory2,
                        title = "Unable to load store",
                        subtitle = (productsState as UiState.Error).message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else if (totalCatalogCount == 0) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Storefront,
                        title = "Store Catalog Coming Soon",
                        subtitle = if (isAdmin) {
                            "Welcome owner! Add your products or load the starter Jay Shree Ram Enterprises catalog from the Admin Dashboard."
                        } else {
                            "Jay Shree Ram Enterprises is updating its authentic collection. Please check back shortly."
                        },
                        actionLabel = if (isAdmin) "Open Admin Dashboard" else null,
                        onAction = if (isAdmin) onAdminClick else null,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else if (filteredProducts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SearchOff,
                        title = "No matching products",
                        subtitle = "Try clearing your search or selecting another category filter.",
                        actionLabel = "Clear Filters",
                        onAction = {
                            viewModel.searchQuery.value = ""
                            viewModel.selectedCategoryId.value = null
                            viewModel.inStockOnly.value = false
                            viewModel.featuredOnly.value = false
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                item {
                    Text(
                        text = if (selectedCategoryId != null) {
                            activeCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Products"
                        } else {
                            "Our Collection (${filteredProducts.size})"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 2-column paired rows for smooth LazyColumn scrolling
                val rows = filteredProducts.chunked(2)
                items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { product ->
                            val qty = cartQtyMap[product.id] ?: 0
                            ProductCard(
                                product = product,
                                cartQuantity = qty,
                                onClick = { onProductClick(product.id) },
                                onAddClick = { viewModel.addToCart(product, 1) },
                                onDecreaseClick = { viewModel.updateCartQty(product.id, qty - 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Single-Vendor Authenticity Trust Footer
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EspressoDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = null,
                                tint = TempleGoldLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Single-Vendor Guarantee",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Every item is packed & shipped directly by Jay Shree Ram Enterprises. No third-party sellers. UPI-only checkout.",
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

@Composable
private fun CategoryChipCard(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(126.dp)
            .testTag("category_card_${category.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) EspressoDark else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SaffronPrimary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ProductImage(
                imageSource = category.imageKey,
                contentDescription = category.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) IvoryCanvas else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}
