package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.ReceiptLong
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.UiState
import com.example.data.UpiApp
import com.example.data.UpiHelper
import com.example.data.formatDate
import com.example.data.formatInr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingPane
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderTimeline
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.ProductImage
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.StatusCrimson
import com.example.viewmodel.StoreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    viewModel: StoreViewModel,
    onOrderClick: (String) -> Unit,
    onBrowseShop: () -> Unit
) {
    val ordersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Orders & Tracking", style = MaterialTheme.typography.titleMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EspressoDark,
                    titleContentColor = IvoryCanvas
                )
            )
        }
    ) { padding ->
        when (val state = ordersState) {
            is UiState.Loading -> LoadingPane("Loading your orders…")
            is UiState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Could not load orders",
                    subtitle = state.message
                )
            }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "No orders yet",
                            subtitle = "When you order from Jay Shree Ram Enterprises, your live order status and UPI payment receipt will appear here.",
                            actionLabel = "Start Shopping",
                            onAction = onBrowseShop
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.data, key = { it.id }) { order ->
                            OrderSummaryCard(order = order, onClick = { onOrderClick(order.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(order: Order, onClick: () -> Unit) {
    val firstItem = order.parsedItems.firstOrNull()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
            .clickable(onClick = onClick),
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
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        formatDate(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatInr(order.totalPaise),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrderStatusBadge(order.orderStatusEnum)
                PaymentStatusBadge(order.paymentStatusEnum)
            }
            if (firstItem != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductImage(
                        imageSource = firstItem.imageUrl,
                        contentDescription = firstItem.name,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(firstItem.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        val extra = order.parsedItems.size - 1
                        Text(
                            if (extra > 0) "Qty ${firstItem.quantity} + $extra more item(s)"
                            else "Qty ${firstItem.quantity} • ${firstItem.unitLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (order.paymentStatusEnum == PaymentStatus.PENDING_PAYMENT && order.orderStatusEnum == OrderStatus.ORDER_PLACED) {
                Text(
                    "Tap to complete UPI payment and submit UTR reference →",
                    style = MaterialTheme.typography.labelMedium,
                    color = SaffronPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailPaymentScreen(
    orderId: String,
    viewModel: StoreViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val ordersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val order = remember(ordersState, adminOrdersState, orderId) { viewModel.findOrder(orderId) }
    var utrInput by remember(order?.upiRefId) { mutableStateOf(order?.upiRefId.orEmpty()) }
    var upiAppMessage by remember { mutableStateOf<String?>(null) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val parsed = UpiHelper.parseUpiResponse(result.data)
        upiAppMessage = parsed.rawMessage
        if (parsed.approvalRefNo.isNotBlank()) {
            utrInput = parsed.approvalRefNo
        }
        if (result.resultCode == Activity.RESULT_CANCELED && parsed.txnRef.isBlank()) {
            upiAppMessage = "UPI app closed before completing payment. If amount was debited, enter your 12-digit UTR below."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(order?.orderNumber ?: "Order Tracking", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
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
        if (order == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Order not found",
                    subtitle = "We couldn't locate this order in your account.",
                    actionLabel = "Go Back",
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Summary
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(formatInr(order.totalPaise), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SaffronPrimary)
                    }
                    Text("Placed ${formatDate(order.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrderStatusBadge(order.orderStatusEnum)
                        PaymentStatusBadge(order.paymentStatusEnum)
                    }
                    if (order.trackingNote.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Store Update: ${order.trackingNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EspressoDark,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // UPI Payment Launch & Verification Section (shown while ORDER_PLACED and not verified)
            if (order.orderStatusEnum == OrderStatus.ORDER_PLACED &&
                order.paymentStatusEnum != PaymentStatus.VERIFIED
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.5.dp, SaffronPrimary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = SaffronPrimary)
                            Text("Complete UPI Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            "Pay ${formatInr(order.totalPaise)} directly to Jay Shree Ram Enterprises via any UPI app. Orders are confirmed only after payment verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EspressoDark
                        )

                        // Copy Merchant UPI ID Row
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Merchant UPI ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(storeConfig.upiId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("UPI ID", storeConfig.upiId))
                                        viewModel.emitMessage("UPI ID copied: ${storeConfig.upiId}")
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy))
                                }
                            }
                        }

                        // Real UPI Intent Buttons
                        Text("Launch a UPI App", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                UpiApp.GPAY to UpiApp.PHONEPE,
                                UpiApp.PAYTM to UpiApp.BHIM
                            ).forEach { (left, right) ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(left, right).forEach { app ->
                                        OutlinedButton(
                                            onClick = {
                                                val intent = UpiHelper.buildUpiIntent(
                                                    upiId = storeConfig.upiId,
                                                    merchantName = storeConfig.upiMerchantName,
                                                    amountPaise = order.totalPaise,
                                                    orderNumber = order.orderNumber,
                                                    targetApp = app
                                                )
                                                if (UpiHelper.isAppAvailable(context, intent)) {
                                                    upiLauncher.launch(intent)
                                                } else {
                                                    val fallback = UpiHelper.buildUpiIntent(
                                                        upiId = storeConfig.upiId,
                                                        merchantName = storeConfig.upiMerchantName,
                                                        amountPaise = order.totalPaise,
                                                        orderNumber = order.orderNumber,
                                                        targetApp = UpiApp.ANY
                                                    )
                                                    if (UpiHelper.isAppAvailable(context, fallback)) {
                                                        upiLauncher.launch(fallback)
                                                    } else {
                                                        upiAppMessage = "${app.displayName} is not installed on this device. Pay to ${storeConfig.upiId} from any UPI app and enter your 12-digit UTR below."
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("upi_launch_${app.name.lowercase()}")
                                        ) {
                                            Text(app.displayName, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        if (upiAppMessage != null) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = upiAppMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EspressoDark,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EspressoDark, modifier = Modifier.size(18.dp))
                            Text("Submit UPI Transaction Ref / UTR", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "No fake auto-confirmations: after paying, submit your UTR number below. Our team verifies it against the bank statement before confirming.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { utrInput = it.trim() },
                            label = { Text("12-digit UTR / Ref ID") },
                            placeholder = { Text("e.g. 435612345678") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_utr_input")
                        )
                        Button(
                            onClick = { viewModel.submitUpiReference(order.id, utrInput) },
                            enabled = !isBusy && utrInput.length >= 6,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_utr_button")
                        ) {
                            Text(if (isBusy) "Submitting…" else "Submit UTR for Verification")
                        }
                    }
                }
            }

            // Order Timeline (All 7 Statuses)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Live Order Progress", style = MaterialTheme.typography.titleMedium)
                    OrderTimeline(status = order.orderStatusEnum)
                }
            }

            // Receipt & Shipping Details
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Order Items & Receipt", style = MaterialTheme.typography.titleMedium)
                    order.parsedItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${item.quantity} × ${formatInr(item.pricePaise)} (${item.unitLabel})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(formatInr(item.pricePaise * item.quantity), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider()
                    ReceiptRow("Subtotal", formatInr(order.subtotalPaise))
                    if (order.discountPaise > 0L) ReceiptRow("Discount ${order.couponCode}", "- ${formatInr(order.discountPaise)}")
                    ReceiptRow("Delivery", if (order.deliveryFeePaise == 0L) "FREE" else formatInr(order.deliveryFeePaise))
                    ReceiptRow("Total (UPI Only)", formatInr(order.totalPaise), bold = true)
                    if (order.upiRefId.isNotBlank()) {
                        ReceiptRow("UPI Ref / UTR", order.upiRefId)
                    }
                    HorizontalDivider()
                    Text("Shipping To", style = MaterialTheme.typography.labelLarge)
                    Text(order.shippingAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (order.orderStatusEnum in listOf(OrderStatus.ORDER_PLACED, OrderStatus.PAYMENT_CONFIRMED)) {
                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    border = BorderStroke(1.dp, StatusCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_order_button")
                ) {
                    Text("Cancel Order", color = StatusCrimson)
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Order?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Are you sure you want to cancel ${order?.orderNumber}?")
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Reason (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelOrder(orderId, cancelReason) {
                            showCancelDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson)
                ) {
                    Text("Confirm Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep Order") }
            }
        )
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) EspressoDark else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
