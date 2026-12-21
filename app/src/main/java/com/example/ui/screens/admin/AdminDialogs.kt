package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.ImageUtils
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.Product
import com.example.data.formatInr
import com.example.data.formatPaiseDecimal
import com.example.data.rupeesInputToPaise
import com.example.ui.components.ProductImage
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.StatusEmerald

@Composable
fun ProductEditorDialog(
    initial: Product?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var selectedCatId by remember(initial, categories) {
        mutableStateOf(initial?.categoryId?.ifBlank { categories.firstOrNull()?.id.orEmpty() } ?: categories.firstOrNull()?.id.orEmpty())
    }
    var priceText by remember(initial) {
        mutableStateOf(if (initial != null && initial.pricePaise > 0) formatPaiseDecimal(initial.pricePaise) else "")
    }
    var mrpText by remember(initial) {
        mutableStateOf(if (initial != null && initial.mrpPaise > 0) formatPaiseDecimal(initial.mrpPaise) else "")
    }
    var stockText by remember(initial) { mutableStateOf((initial?.stockQty ?: 10L).toString()) }
    var unitLabel by remember(initial) { mutableStateOf(initial?.unitLabel ?: "1 Unit") }
    var sku by remember(initial) { mutableStateOf(initial?.sku.orEmpty()) }
    var imageUrl by remember(initial) { mutableStateOf(initial?.imageUrl ?: "res:pooja") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var featured by remember(initial) { mutableStateOf(initial?.featured ?: false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ImageUtils.uriToCompressedDataUri(context, uri)
                .onSuccess { dataUri -> imageUrl = dataUri }
                .onFailure { err -> onError(err.message ?: "Failed to process selected image.") }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Product" else "Edit Product") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductImage(
                            imageSource = imageUrl,
                            contentDescription = "Preview",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Photo")
                            }
                            Text(
                                "Auto-compressed for fast loading",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item {
                    Text("Or choose a studio preset:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ImageUtils.presetImages) { (key, label) ->
                            FilterChip(
                                selected = imageUrl == key,
                                onClick = { imageUrl = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = if (imageUrl.startsWith("data:")) "" else imageUrl,
                        onValueChange = { if (it.isNotBlank()) imageUrl = it.trim() },
                        label = { Text("Image URL (https://...) or preset key") },
                        placeholder = { Text(if (imageUrl.startsWith("data:")) "Uploaded photo attached" else "res:pooja") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mrpText,
                            onValueChange = { mrpText = it },
                            label = { Text("MRP (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it.filter(Char::isDigit) },
                            label = { Text("Stock Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it },
                            label = { Text("Unit / Pack") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Visible in Store")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Featured Product")
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val pricePaise = rupeesInputToPaise(priceText)
                val mrpPaise = rupeesInputToPaise(mrpText) ?: pricePaise
                val stock = stockText.toLongOrNull() ?: 0L
                val cat = categories.firstOrNull { it.id == selectedCatId }
                if (pricePaise == null || pricePaise <= 0L) {
                    onError("Enter a valid selling price in ₹.")
                    return@Button
                }
                if (cat == null) {
                    onError("Create or select a product category first.")
                    return@Button
                }
                onSave(
                    Product(
                        id = initial?.id.orEmpty(),
                        name = name,
                        description = description,
                        categoryId = cat.id,
                        categoryName = cat.name,
                        pricePaise = pricePaise,
                        mrpPaise = (mrpPaise ?: pricePaise).coerceAtLeast(pricePaise),
                        stockQty = stock,
                        unitLabel = unitLabel,
                        sku = sku,
                        imageUrl = imageUrl,
                        active = active,
                        featured = featured
                    )
                )
            }) {
                Text("Save Product")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CategoryEditorDialog(
    initial: Category?,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var sortText by remember(initial) { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var imageKey by remember(initial) { mutableStateOf(initial?.imageKey ?: "res:pooja") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Short Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = sortText,
                    onValueChange = { sortText = it.filter(Char::isDigit) },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ImageUtils.presetImages) { (key, label) ->
                        FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(label) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active in Store")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    Category(
                        id = initial?.id.orEmpty(),
                        name = name,
                        description = description,
                        imageKey = imageKey,
                        sortOrder = sortText.toLongOrNull() ?: 1L,
                        active = active
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CouponEditorDialog(
    initial: Coupon?,
    onDismiss: () -> Unit,
    onSave: (Coupon) -> Unit
) {
    var code by remember(initial) { mutableStateOf(initial?.code.orEmpty()) }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var percentText by remember(initial) { mutableStateOf((initial?.discountPercent ?: 0L).toString()) }
    var flatText by remember(initial) { mutableStateOf(if ((initial?.flatDiscountPaise ?: 0L) > 0) formatPaiseDecimal(initial!!.flatDiscountPaise) else "0") }
    var minOrderText by remember(initial) { mutableStateOf(if ((initial?.minOrderPaise ?: 0L) > 0) formatPaiseDecimal(initial!!.minOrderPaise) else "0") }
    var maxDiscountText by remember(initial) { mutableStateOf(if ((initial?.maxDiscountPaise ?: 0L) > 0) formatPaiseDecimal(initial!!.maxDiscountPaise) else "0") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Offer" else "Edit Offer") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Promo Code (e.g. JSR15)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Terms (Optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = percentText, onValueChange = { percentText = it.filter(Char::isDigit) }, label = { Text("% Off") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = flatText, onValueChange = { flatText = it }, label = { Text("Flat ₹ Off") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = minOrderText, onValueChange = { minOrderText = it }, label = { Text("Min Order ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxDiscountText, onValueChange = { maxDiscountText = it }, label = { Text("Max Cap ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Offer Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    Coupon(
                        id = initial?.id.orEmpty(),
                        code = code,
                        title = title,
                        description = description,
                        discountPercent = percentText.toLongOrNull() ?: 0L,
                        flatDiscountPaise = rupeesInputToPaise(flatText) ?: 0L,
                        minOrderPaise = rupeesInputToPaise(minOrderText) ?: 0L,
                        maxDiscountPaise = rupeesInputToPaise(maxDiscountText) ?: 0L,
                        active = active
                    )
                )
            }) { Text("Save Offer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminOrderEditorDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSave: (OrderStatus, PaymentStatus, String) -> Unit
) {
    var selectedStatus by remember(order) { mutableStateOf(order.orderStatusEnum) }
    var selectedPayment by remember(order) { mutableStateOf(order.paymentStatusEnum) }
    var trackingNote by remember(order) { mutableStateOf(order.trackingNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage ${order.orderNumber}") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Customer: ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                            Text("Phone: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                            Text("Email: ${order.customerEmail}", style = MaterialTheme.typography.bodySmall)
                            Text("Amount: ${formatInr(order.totalPaise)} (UPI Only)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("UTR / Ref: ${order.upiRefId.ifBlank { "Not submitted yet" }}", style = MaterialTheme.typography.bodySmall, color = SaffronPrimary)
                            Text("Address: ${order.shippingAddress}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (order.paymentStatusEnum != PaymentStatus.VERIFIED && order.orderStatusEnum != OrderStatus.CANCELLED) {
                    item {
                        Button(
                            onClick = {
                                selectedPayment = PaymentStatus.VERIFIED
                                selectedStatus = OrderStatus.PAYMENT_CONFIRMED
                                if (trackingNote.isBlank()) {
                                    trackingNote = "UPI payment verified on merchant bank statement."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify UPI & Confirm Order")
                        }
                    }
                }
                item {
                    Text("Order Status", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OrderStatus.entries) { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item {
                    Text("Payment Verification Status", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentStatus.entries) { ps ->
                            FilterChip(
                                selected = selectedPayment == ps,
                                onClick = { selectedPayment = ps },
                                label = { Text(ps.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = trackingNote,
                        onValueChange = { trackingNote = it },
                        label = { Text("Tracking / Verification Note") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, selectedPayment, trackingNote) },
                colors = ButtonDefaults.buttonColors(containerColor = EspressoDark)
            ) {
                Text("Update Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
