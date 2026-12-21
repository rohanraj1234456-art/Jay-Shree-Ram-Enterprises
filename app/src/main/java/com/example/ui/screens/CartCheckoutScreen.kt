package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Address
import com.example.data.ResolvedCartItem
import com.example.data.UiState
import com.example.data.UpiApp
import com.example.data.formatInr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.viewmodel.StoreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutScreen(
    viewModel: StoreViewModel,
    isBuyNowMode: Boolean,
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onOrderCreated: (String) -> Unit
) {
    if (isBuyNowMode) {
        BackHandler {
            viewModel.clearBuyNow()
            onBack()
        }
    }

    val cartItems by viewModel.resolvedCart.collectAsStateWithLifecycle()
    val buyNowItem by viewModel.buyNowItem.collectAsStateWithLifecycle()
    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val appliedCouponCode by viewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val addressesState by viewModel.addressesState.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val checkoutItems: List<ResolvedCartItem> = if (isBuyNowMode && buyNowItem != null) {
        listOf(buyNowItem!!)
    } else cartItems

    val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var couponInput by remember(appliedCouponCode) { mutableStateOf(appliedCouponCode) }

    val activeCoupons = (couponsState as? UiState.Success)?.data?.filter { it.active } ?: emptyList()
    val appliedCoupon = activeCoupons.firstOrNull { it.code.equals(appliedCouponCode, ignoreCase = true) }

    val subtotal = checkoutItems.sumOf { it.lineTotalPaise }
    val discount = appliedCoupon?.calculateDiscountPaise(subtotal) ?: 0L
    val deliveryFee = if (subtotal == 0L || subtotal - discount >= storeConfig.freeDeliveryAbovePaise) {
        0L
    } else storeConfig.deliveryFeePaise
    val totalPayable = (subtotal - discount + deliveryFee).coerceAtLeast(0L)

    val selectedAddress = addresses.firstOrNull { it.id == selectedAddressId } ?: addresses.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isBuyNowMode) "Express UPI Checkout" else "Cart & Checkout",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    if (isBuyNowMode) {
                        IconButton(onClick = {
                            viewModel.clearBuyNow()
                            onBack()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EspressoDark,
                    titleContentColor = IvoryCanvas,
                    navigationIconContentColor = IvoryCanvas
                )
            )
        },
        bottomBar = {
            if (checkoutItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Total (UPI Only)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatInr(totalPayable),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                        }
                        Button(
                            onClick = {
                                if (selectedAddress == null) {
                                    showAddAddressDialog = true
                                    viewModel.emitMessage("Add a delivery address first.", true)
                                } else {
                                    viewModel.placeOrder(
                                        items = checkoutItems,
                                        address = selectedAddress,
                                        couponCode = appliedCouponCode,
                                        clearCart = !isBuyNowMode,
                                        onOrderCreated = onOrderCreated
                                    )
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("proceed_upi_payment_button")
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBusy) "Creating Order…" else "Proceed to UPI Pay")
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (checkoutItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.ShoppingCart,
                    title = "Your cart is empty",
                    subtitle = "Explore handcrafted brassware, pure spices, and pooja essentials from Jay Shree Ram Enterprises.",
                    actionLabel = "Browse Store",
                    onAction = onContinueShopping
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Order Items
            item {
                Text("Order Items (${checkoutItems.sumOf { it.quantity }})", style = MaterialTheme.typography.titleMedium)
            }

            items(checkoutItems, key = { it.product.id }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductImage(
                            imageSource = item.product.imageUrl,
                            contentDescription = item.product.name,
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.product.unitLabel} • ${formatInr(item.product.pricePaise)} each",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatInr(item.lineTotalPaise),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark
                                )
                                if (!isBuyNowMode) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.product.id, item.quantity - 1) }
                                        ) {
                                            Icon(
                                                imageVector = if (item.quantity <= 1) Icons.Filled.Delete else Icons.Filled.Remove,
                                                contentDescription = stringResource(R.string.cd_decrease_qty),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "${item.quantity}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.product.id, item.quantity + 1) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = stringResource(R.string.cd_increase_qty),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else {
                                    StatusPill(
                                        text = "Qty: ${item.quantity}",
                                        bgColor = MaterialTheme.colorScheme.primaryContainer,
                                        fgColor = EspressoDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Offers / Coupons
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = SaffronPrimary)
                            Text("Offers & Promo Code", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = couponInput,
                                onValueChange = { couponInput = it.uppercase() },
                                placeholder = { Text("Enter code") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coupon_input")
                            )
                            Button(
                                onClick = { viewModel.applyCoupon(couponInput) },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("apply_coupon_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Apply")
                            }
                        }
                        if (activeCoupons.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeCoupons, key = { it.id }) { c ->
                                    val isApplied = c.code.equals(appliedCouponCode, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isApplied) StatusEmeraldBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, if (isApplied) StatusEmerald else SaffronPrimary.copy(alpha = 0.4f)),
                                        modifier = Modifier.clickable {
                                            couponInput = c.code
                                            viewModel.applyCoupon(c.code)
                                        }
                                    ) {
                                        Text(
                                            text = if (isApplied) "${c.code} Applied" else "Tap: ${c.code}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isApplied) StatusEmerald else EspressoDark,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Delivery Address Selection
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SaffronPrimary)
                                Text("Delivery Address", style = MaterialTheme.typography.titleSmall)
                            }
                            TextButton(
                                onClick = { showAddAddressDialog = true },
                                modifier = Modifier.testTag("checkout_add_address_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add New")
                            }
                        }

                        if (addresses.isEmpty()) {
                            Text(
                                "No saved address yet. Tap 'Add New' to enter your delivery address.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            addresses.forEach { addr ->
                                val selected = addr.id == selectedAddress?.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) SaffronPrimary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedAddressId = addr.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { selectedAddressId = addr.id }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${addr.label} • ${addr.recipientName}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                addr.formatFull(),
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
            }

            // Payment Method — Strictly UPI Only, NO COD
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, SaffronPrimary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = SaffronPrimary)
                                Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                            }
                            StatusPill(
                                text = "UPI Only",
                                bgColor = StatusEmeraldBg,
                                fgColor = StatusEmerald,
                                icon = Icons.Filled.Lock
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(UpiApp.entries.filter { it != UpiApp.ANY }) { app ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = StatusCrimsonBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.cod_disabled_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Bill Summary
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Price Details", style = MaterialTheme.typography.titleSmall)
                        BillRow("Item Subtotal", formatInr(subtotal))
                        if (discount > 0L) {
                            BillRow("Coupon Discount (${appliedCoupon?.code})", "- ${formatInr(discount)}", StatusEmerald)
                        }
                        BillRow(
                            "Delivery Fee",
                            if (deliveryFee == 0L) "FREE" else formatInr(deliveryFee),
                            if (deliveryFee == 0L) StatusEmerald else MaterialTheme.colorScheme.onSurface
                        )
                        if (deliveryFee > 0L) {
                            Text(
                                "Free delivery on orders above ${formatInr(storeConfig.freeDeliveryAbovePaise)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(formatInr(totalPayable), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EspressoDark)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showAddAddressDialog) {
        AddressEditorDialog(
            initial = null,
            onDismiss = { showAddAddressDialog = false },
            onSave = { newAddr ->
                viewModel.saveAddress(newAddr.copy(defaultAddress = addresses.isEmpty() || newAddr.defaultAddress)) {
                    showAddAddressDialog = false
                }
            }
        )
    }
}

@Composable
private fun BillRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
fun AddressEditorDialog(
    initial: Address?,
    onDismiss: () -> Unit,
    onSave: (Address) -> Unit
) {
    var label by remember(initial) { mutableStateOf(initial?.label ?: "Home") }
    var recipient by remember(initial) { mutableStateOf(initial?.recipientName.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var line1 by remember(initial) { mutableStateOf(initial?.line1.orEmpty()) }
    var line2 by remember(initial) { mutableStateOf(initial?.line2.orEmpty()) }
    var city by remember(initial) { mutableStateOf(initial?.city.orEmpty()) }
    var state by remember(initial) { mutableStateOf(initial?.state.orEmpty()) }
    var pincode by remember(initial) { mutableStateOf(initial?.pincode.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Delivery Address" else "Edit Address") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home/Work)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = line1, onValueChange = { line1 = it }, label = { Text("House / Street / Area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = line2, onValueChange = { line2 = it }, label = { Text("Landmark (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(
                        value = pincode,
                        onValueChange = { if (it.length <= 6) pincode = it.filter(Char::isDigit) },
                        label = { Text("6-digit PIN Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    Address(
                        id = initial?.id.orEmpty(),
                        label = label,
                        recipientName = recipient,
                        phone = phone,
                        line1 = line1,
                        line2 = line2,
                        city = city,
                        state = state,
                        pincode = pincode,
                        defaultAddress = initial?.defaultAddress ?: false
                    )
                )
            }) {
                Text("Save Address")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
