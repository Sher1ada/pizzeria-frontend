package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun Product.isPizzaOnDemand(): Boolean {
    val n = name.lowercase()
    return n.contains("pizza") || stock >= 900
}

@Composable
fun VendedorScreen(nombre: String, onLogout: () -> Unit) {
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var pendingOrders by remember { mutableStateOf<List<OrderDTO>>(emptyList()) }
    val cart = remember { mutableStateMapOf<Product, Int>() }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isProcessingCart by remember { mutableStateOf(false) }
    var processingOrderId by remember { mutableStateOf<Int?>(null) }
    var knownPendingIds by remember { mutableStateOf<Set<Int>?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshData() {
        scope.launch {
            try {
                products = KtorClient.fetchProducts()
                val latestPending = KtorClient.fetchOrders().filter { it.status == "PENDIENTE" }
                knownPendingIds = latestPending.map { it.id }.toSet()
                pendingOrders = latestPending
            } catch (_: Exception) { }
        }
    }

    LaunchedEffect(Unit) {
        PushNotificationHelper.requestPermission()
        while (true) {
            try {
                val fetchedProducts = KtorClient.fetchProducts()
                if (fetchedProducts.isNotEmpty()) products = fetchedProducts

                val latestPending = KtorClient.fetchOrders().filter { it.status == "PENDIENTE" }
                val currentIds = latestPending.map { it.id }.toSet()

                val prevIds = knownPendingIds
                if (prevIds != null) {
                    val brandNewOrders = latestPending.filter { it.id !in prevIds }
                    if (brandNewOrders.isNotEmpty()) {
                        val first = brandNewOrders.first()
                        isError = false
                        statusMsg = "¡Nuevo pedido (#${first.id})! ${first.quantity}x ${first.productName} (${first.sellerUsername})"

                        brandNewOrders.forEach { order ->
                            PushNotificationHelper.showNotification(
                                title = "Nuevo Pedido Entrante (#${order.id})",
                                body = "${order.quantity}x ${order.productName} (${order.sellerUsername}) - $${order.total}"
                            )
                        }
                    }
                }

                knownPendingIds = currentIds
                pendingOrders = latestPending
            } catch (_: Exception) { }
            delay(5_000)
        }
    }

    val totalCobro = cart.entries.sumOf { (prod, qty) -> prod.price * qty }

    Scaffold(
        topBar = {
            PizzeriaTopBar(title = "Caja: $nombre", roleBadge = "Vendedor", onLogout = onLogout)
        }
    ) { padding ->
        ResponsiveContainer(modifier = Modifier.padding(padding)) { isWide ->
            val catalogSection: @Composable (Modifier) -> Unit = { mod ->
                LazyColumn(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        StatusBanner(message = statusMsg, isError = isError)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pedidos Entrantes (${pendingOrders.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(onClick = {
                                    PushNotificationHelper.requestPermission()
                                    PushNotificationHelper.showNotification(
                                        title = "Alertas Activadas",
                                        body = "Recibirás avisos aquí cuando lleguen nuevos pedidos."
                                    )
                                }) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = "Probar notificaciones")
                                }
                                IconButton(onClick = { refreshData() }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar pedidos")
                                }
                            }
                        }
                    }

                    if (pendingOrders.isEmpty()) {
                        item {
                            Text(
                                text = "No hay pedidos pendientes de clientes o IA.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PizzeriaColors.TextMuted
                            )
                        }
                    } else {
                        items(pendingOrders, key = { "order_${it.id}" }) { order ->
                            val isThisOrderProcessing = processingOrderId == order.id
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "${order.quantity}x ${order.productName}",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Origen: ${order.sellerUsername}  •  Total: $${order.total}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            processingOrderId = order.id
                                            scope.launch {
                                                try {
                                                    val res = KtorClient.completeOrder(order.id, nombre)
                                                    isError = !res.success
                                                    statusMsg = res.message
                                                    if (res.success) {
                                                        pendingOrders = pendingOrders.filterNot { it.id == order.id }
                                                        refreshData()
                                                    }
                                                } finally {
                                                    processingOrderId = null
                                                }
                                            }
                                        },
                                        enabled = processingOrderId == null
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isThisOrderProcessing) "Cobrando..." else "Cobrar")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Menú Disponible",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(products, key = { "prod_${it.id}" }) { prod ->
                        val inCart = cart[prod] ?: 0
                        val isPrepared = prod.isPizzaOnDemand()
                        val available = prod.stock - inCart
                        val canAdd = isPrepared || available > 0

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(prod.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (isPrepared) "$${prod.price}  •  Preparada al momento"
                                        else "$${prod.price}  •  Disponibles: $available",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PizzeriaColors.TextMuted
                                    )
                                }
                                Button(
                                    onClick = { cart[prod] = inCart + 1 },
                                    enabled = canAdd
                                ) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Agregar")
                                }
                            }
                        }
                    }
                }
            }

            val ticketSection: @Composable (Modifier) -> Unit = { mod ->
                Card(modifier = mod, elevation = CardDefaults.cardElevation(4.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Orden Actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        if (cart.isEmpty()) {
                            Text("Selecciona productos del menú para cobrar.", color = PizzeriaColors.TextMuted)
                        } else {
                            cart.entries.forEach { (prod, qty) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${qty}x ${prod.name}", modifier = Modifier.weight(1f))
                                    Text("$${prod.price * qty}", fontWeight = FontWeight.SemiBold)
                                    IconButton(onClick = { cart.remove(prod) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Quitar")
                                    }
                                }
                            }
                            HorizontalDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("TOTAL A COBRAR:", fontWeight = FontWeight.Bold)
                                Text(
                                    "$${totalCobro}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = {
                                    isProcessingCart = true
                                    scope.launch {
                                        try {
                                            val items = cart.mapNotNull { (p, q) ->
                                                p.id.toIntOrNull()?.let { OrderItemRequest(it, q) }
                                            }
                                            val res = KtorClient.createOrder(CreateOrderRequest(nombre, items))
                                            isError = !res.success
                                            statusMsg = res.message
                                            if (res.success) {
                                                cart.clear()
                                                refreshData()
                                            }
                                        } finally {
                                            isProcessingCart = false
                                        }
                                    }
                                },
                                enabled = !isProcessingCart,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.PointOfSale, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isProcessingCart) "Registrando..." else "Cobrar y Registrar Venta")
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                    catalogSection(Modifier.weight(1.3f).fillMaxHeight())
                    ticketSection(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
                    ticketSection(Modifier.fillMaxWidth())
                    catalogSection(Modifier.weight(1f))
                }
            }
        }
    }
}