package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun VendedorScreen(nombre: String, onLogout: () -> Unit) {
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    val cart = remember { mutableStateMapOf<Product, Int>() }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refreshProducts() {
        scope.launch { products = KtorClient.fetchProducts() }
    }

    LaunchedEffect(Unit) { refreshProducts() }

    val totalCobro = cart.entries.sumOf { (prod, qty) -> prod.price * qty }

    Scaffold(
        topBar = {
            PizzeriaTopBar(title = "Caja: $nombre", roleBadge = "Vendedor", onLogout = onLogout)
        }
    ) { padding ->
        ResponsiveContainer(modifier = Modifier.padding(padding)) { isWide ->
            val catalogSection: @Composable (Modifier) -> Unit = { mod ->
                Column(mod) {
                    Text("Menú Disponible", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(products) { prod ->
                            val inCart = cart[prod] ?: 0
                            val available = prod.stock - inCart
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(prod.name, fontWeight = FontWeight.Bold)
                                        Text("$${prod.price}  •  Disponibles: $available", style = MaterialTheme.typography.bodySmall, color = PizzeriaColors.TextMuted)
                                    }
                                    Button(
                                        onClick = { cart[prod] = inCart + 1 },
                                        enabled = available > 0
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
            }

            val ticketSection: @Composable (Modifier) -> Unit = { mod ->
                Card(modifier = mod, elevation = CardDefaults.cardElevation(4.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Orden Actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusBanner(message = statusMsg, isError = isError)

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
                                Text("$${totalCobro}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Button(
                                onClick = {
                                    isProcessing = true
                                    scope.launch {
                                        val items = cart.mapNotNull { (p, q) ->
                                            p.id.toIntOrNull()?.let { OrderItemRequest(it, q) }
                                        }
                                        val res = KtorClient.createOrder(CreateOrderRequest(nombre, items))
                                        isProcessing = false
                                        isError = !res.success
                                        statusMsg = res.message
                                        if (res.success) {
                                            cart.clear()
                                            refreshProducts()
                                        }
                                    }
                                },
                                enabled = !isProcessing,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.PointOfSale, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isProcessing) "Registrando..." else "Cobrar y Registrar Venta")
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