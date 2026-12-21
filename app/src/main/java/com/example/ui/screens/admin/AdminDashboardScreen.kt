package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.Product
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatDate
import com.example.data.formatInr
import com.example.data.formatPaiseDecimal
import com.example.data.rupeesInputToPaise
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.theme.TempleGold
import com.example.viewmodel.StoreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: StoreViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val customersState by viewModel.adminCustomersState.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    if (!isAdmin) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Restricted Area") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = EspressoDark,
                        titleContentColor = IvoryCanvas,
                        navigationIconContentColor = IvoryCanvas
                    )
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.Lock,
                    title = "Owner Access Only",
                    subtitle = "Customers cannot access Jay Shree Ram Enterprises admin controls.",
                    actionLabel = "Return to Store",
                    onAction = onBack
                )
            }
        }
        return
    }

    val tabs = listOf("Overview", "Orders", "Products", "Categories", "Offers & UPI")
    var selectedTab by remember { mutableIntStateOf(0) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()

    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showNewProduct by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showNewCategory by remember { mutableStateOf(false) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var showNewCoupon by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var confirmDeleteProduct by remember { mutableStateOf<Product?>(null) }
    var orderStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Owner Dashboard", style = MaterialTheme.typography.titleMedium)
                        Text("Jay Shree Ram Enterprises", style = MaterialTheme.typography.labelSmall, color = IvoryCanvas.copy(alpha = 0.72f))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EspressoDark,
                    titleContentColor = IvoryCanvas,
                    navigationIconContentColor = IvoryCanvas
                )
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                2 -> FloatingActionButton(
                    onClick = { showNewProduct = true },
                    containerColor = SaffronPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_product_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add product") }
                3 -> FloatingActionButton(
                    onClick = { showNewCategory = true },
                    containerColor = SaffronPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_category_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add category") }
                4 -> FloatingActionButton(
                    onClick = { showNewCoupon = true },
                    containerColor = SaffronPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_coupon_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add offer") }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = SaffronPrimary,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    orders = orders,
                    products = products,
                    customers = customers,
                    onSeedCatalog = { viewModel.seedStarterCatalog() },
                    onOpenPendingOrders = {
                        orderStatusFilter = OrderStatus.ORDER_PLACED
                        selectedTab = 1
                    }
                )
                1 -> AdminOrdersTab(
                    orders = orders,
                    filter = orderStatusFilter,
                    onFilterChange = { orderStatusFilter = it },
                    onOrderClick = { editingOrder = it }
                )
                2 -> AdminProductsTab(
                    products = products,
                    onEdit = { editingProduct = it },
                    onDelete = { confirmDeleteProduct = it }
                )
                3 -> AdminCategoriesTab(
                    categories = categories,
                    onEdit = { editingCategory = it },
                    onDelete = { viewModel.deleteCategory(it.id) }
                )
                4 -> AdminOffersAndStoreTab(
                    coupons = coupons,
                    storeConfig = storeConfig,
                    onEditCoupon = { editingCoupon = it },
                    onDeleteCoupon = { viewModel.deleteCoupon(it.id) },
                    onSaveConfig = { viewModel.saveStoreConfig(it) }
                )
            }
        }
    }

    if (showNewProduct || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = categories,
            onDismiss = { showNewProduct = false; editingProduct = null },
            onSave = { p ->
                viewModel.saveProduct(p) { showNewProduct = false; editingProduct = null }
            },
            onError = { viewModel.emitMessage(it, true) }
        )
    }

    if (showNewCategory || editingCategory != null) {
        CategoryEditorDialog(
            initial = editingCategory,
            onDismiss = { showNewCategory = false; editingCategory = null },
            onSave = { c ->
                viewModel.saveCategory(c) { showNewCategory = false; editingCategory = null }
            }
        )
    }

    if (showNewCoupon || editingCoupon != null) {
        CouponEditorDialog(
            initial = editingCoupon,
            onDismiss = { showNewCoupon = false; editingCoupon = null },
            onSave = { c ->
                viewModel.saveCoupon(c) { showNewCoupon = false; editingCoupon = null }
            }
        )
    }

    if (editingOrder != null) {
        AdminOrderEditorDialog(
            order = editingOrder!!,
            onDismiss = { editingOrder = null },
            onSave = { status, payment, note ->
                viewModel.updateOrderStatusAdmin(editingOrder!!.id, status, payment, note) {
                    editingOrder = null
                }
            }
        )
    }

    if (confirmDeleteProduct != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteProduct = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove '${confirmDeleteProduct?.name}' permanently from your store?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProduct(confirmDeleteProduct!!.id)
                        confirmDeleteProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteProduct = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    orders: List<Order>,
    products: List<Product>,
    customers: List<UserProfile>,
    onSeedCatalog: () -> Unit,
    onOpenPendingOrders: () -> Unit
) {
    val verifiedRevenue = orders
        .filter { it.paymentStatusEnum == PaymentStatus.VERIFIED && it.orderStatusEnum != OrderStatus.CANCELLED }
        .sumOf { it.totalPaise }
    val pendingVerification = orders.count {
        it.paymentStatusEnum == PaymentStatus.PENDING_VERIFICATION ||
            (it.orderStatusEnum == OrderStatus.ORDER_PLACED && it.paymentStatusEnum == PaymentStatus.PENDING_PAYMENT)
    }
    val lowStock = products.count { it.stockQty <= 10L }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (products.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Bootstrap Your Store Catalog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Load 3 curated categories, 6 heritage products, 2 festive offers, and default UPI settings directly into Firestore. You can edit or delete anything afterward.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onSeedCatalog,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("admin_seed_catalog_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Load Starter Catalog")
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Verified Revenue", formatInr(verifiedRevenue), StatusEmerald, Modifier.weight(1f))
                MetricCard("Total Orders", "${orders.size}", EspressoDark, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    "Pending Verify",
                    "$pendingVerification",
                    StatusAmber,
                    Modifier.weight(1f).clickable { onOpenPendingOrders() }
                )
                MetricCard("Low Stock (≤10)", "$lowStock", StatusCrimson, Modifier.weight(1f))
            }
        }

        // Orders by Status Native Canvas Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Orders by Status", style = MaterialTheme.typography.titleMedium)
                    val counts = OrderStatus.activeFlow.map { st -> st to orders.count { it.orderStatusEnum == st } }
                    val maxCount = (counts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    counts.forEach { (status, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(status.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(120.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                val fraction = count.toFloat() / maxCount.toFloat()
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        color = if (status == OrderStatus.DELIVERED) StatusEmerald else SaffronPrimary,
                                        size = Size(size.width * fraction, size.height),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                        }
                    }
                }
            }
        }

        // Registered Customers
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Registered Customers (${customers.size})", style = MaterialTheme.typography.titleMedium)
                    if (customers.isEmpty()) {
                        Text("Customer accounts appear here after signing in.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        customers.take(20).forEachIndexed { idx, cust ->
                            if (idx > 0) HorizontalDivider()
                            Column {
                                Text(cust.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(cust.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (cust.phone.isNotBlank()) {
                                    Text("Ph: ${cust.phone}", style = MaterialTheme.typography.labelSmall, color = SaffronPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<Order>,
    filter: OrderStatus?,
    onFilterChange: (OrderStatus?) -> Unit,
    onOrderClick: (Order) -> Unit
) {
    val visible = if (filter == null) orders else orders.filter { it.orderStatusEnum == filter }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = filter == null, onClick = { onFilterChange(null) }, label = { Text("All (${orders.size})") })
                }
                items(OrderStatus.entries) { st ->
                    FilterChip(
                        selected = filter == st,
                        onClick = { onFilterChange(if (filter == st) null else st) },
                        label = { Text(st.label) }
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                Text("No orders match this filter.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(visible, key = { it.id }) { order ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOrderClick(order) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(formatInr(order.totalPaise), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SaffronPrimary)
                        }
                        Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        Text(formatDate(order.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (order.upiRefId.isNotBlank()) {
                            Text("UTR: ${order.upiRefId}", style = MaterialTheme.typography.labelSmall, color = EspressoDark, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrderStatusBadge(order.orderStatusEnum)
                            PaymentStatusBadge(order.paymentStatusEnum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProductsTab(
    products: List<Product>,
    onEdit: (Product) -> Unit,
    onDelete: (Product) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (products.isEmpty()) {
            item {
                Text("No products yet. Tap '+' to add your first product.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(products, key = { it.id }) { p ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductImage(
                        imageSource = p.imageUrl,
                        contentDescription = p.name,
                        modifier = Modifier.size(62.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${p.categoryName} • ${formatInr(p.pricePaise)}", style = MaterialTheme.typography.bodySmall, color = SaffronPrimary, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = "Stock: ${p.stockQty}",
                                bgColor = if (p.stockQty <= 10L) StatusAmberBg else StatusEmeraldBg,
                                fgColor = if (p.stockQty <= 10L) StatusAmber else StatusEmerald
                            )
                            if (!p.active) {
                                StatusPill("Hidden", StatusCrimsonBg, StatusCrimson)
                            }
                        }
                    }
                    IconButton(onClick = { onEdit(p) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                    }
                    IconButton(onClick = { onDelete(p) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete product", tint = StatusCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesTab(
    categories: List<Category>,
    onEdit: (Category) -> Unit,
    onDelete: (Category) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(categories, key = { it.id }) { cat ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductImage(
                        imageSource = cat.imageKey,
                        contentDescription = cat.name,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                        Text("Order: ${cat.sortOrder} • ${if (cat.active) "Active" else "Hidden"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEdit(cat) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit category") }
                    IconButton(onClick = { onDelete(cat) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = StatusCrimson) }
                }
            }
        }
    }
}

@Composable
private fun AdminOffersAndStoreTab(
    coupons: List<Coupon>,
    storeConfig: StoreConfig,
    onEditCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (Coupon) -> Unit,
    onSaveConfig: (StoreConfig) -> Unit
) {
    var businessName by remember(storeConfig) { mutableStateOf(storeConfig.businessName) }
    var upiId by remember(storeConfig) { mutableStateOf(storeConfig.upiId) }
    var merchantName by remember(storeConfig) { mutableStateOf(storeConfig.upiMerchantName) }
    var phone by remember(storeConfig) { mutableStateOf(storeConfig.supportPhone) }
    var email by remember(storeConfig) { mutableStateOf(storeConfig.supportEmail) }
    var address by remember(storeConfig) { mutableStateOf(storeConfig.address) }
    var gstin by remember(storeConfig) { mutableStateOf(storeConfig.gstin) }
    var hours by remember(storeConfig) { mutableStateOf(storeConfig.businessHours) }
    var deliveryFee by remember(storeConfig) { mutableStateOf(formatPaiseDecimal(storeConfig.deliveryFeePaise)) }
    var freeAbove by remember(storeConfig) { mutableStateOf(formatPaiseDecimal(storeConfig.freeDeliveryAbovePaise)) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Discounts & Offers (${coupons.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(coupons, key = { it.id }) { c ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${c.code} — ${c.title}", style = MaterialTheme.typography.titleSmall, color = EspressoDark)
                        Text(
                            "Min ${formatInr(c.minOrderPaise)} • ${if (c.active) "Active" else "Paused"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditCoupon(c) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit offer") }
                    IconButton(onClick = { onDeleteCoupon(c) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete offer", tint = StatusCrimson) }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("UPI & Store Settings (COD Permanently Disabled)", style = MaterialTheme.typography.titleMedium)
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = upiId, onValueChange = { upiId = it.trim() }, label = { Text("Merchant UPI ID (VPA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = merchantName, onValueChange = { merchantName = it }, label = { Text("UPI Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Store Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Business Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deliveryFee,
                            onValueChange = { deliveryFee = it },
                            label = { Text("Delivery Fee ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = freeAbove,
                            onValueChange = { freeAbove = it },
                            label = { Text("Free Above ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveConfig(
                                StoreConfig(
                                    businessName = businessName,
                                    upiId = upiId,
                                    upiMerchantName = merchantName,
                                    supportPhone = phone,
                                    supportEmail = email,
                                    address = address,
                                    gstin = gstin,
                                    businessHours = hours,
                                    deliveryFeePaise = rupeesInputToPaise(deliveryFee) ?: 0L,
                                    freeDeliveryAbovePaise = rupeesInputToPaise(freeAbove) ?: 0L
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Save Store & UPI Settings")
                    }
                }
            }
        }
    }
}
