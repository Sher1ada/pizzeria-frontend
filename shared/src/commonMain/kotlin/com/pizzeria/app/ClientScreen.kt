package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun ClientScreen(nombre: String, onLogout: () -> Unit) {
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    val cart = remember { mutableStateMapOf<Product, Int>() }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun loadMenu() {
        scope.launch { products = KtorClient.fetchProducts() }
    }

    LaunchedEffect(Unit) { loadMenu() }

    val total = cart.entries.sumOf { (p, q) -> p.price * q }

    Scaffold(
        topBar = {
            PizzeriaTopBar(title = "Bienvenido, $nombre", roleBadge = "Cliente", onLogout = onLogout)
        }
    ) { padding ->
        ResponsiveContainer(modifier = Modifier.padding(padding)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nuestro Menú", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                StatusBanner(message = statusMsg, isError = isError)

                if (cart.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Tu Pedido (${cart.values.sum()} artículos)", fontWeight = FontWeight.Bold)
                                Text("Total: $$total", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Button(onClick = {
                                scope.launch {
                                    val items = cart.mapNotNull { (p, q) -> p.id.toIntOrNull()?.let { OrderItemRequest(it, q) } }
                                    val res = KtorClient.createOrder(CreateOrderRequest("WEB-$nombre", items))
                                    isError = !res.success
                                    statusMsg = if (res.success) "¡Pedido enviado a cocina!" else res.message
                                    if (res.success) {
                                        cart.clear()
                                        loadMenu()
                                    }
                                }
                            }) {
                                Icon(Icons.Default.ShoppingBag, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Confirmar Pedido")
                            }
                        }
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(products) { prod ->
                        val qty = cart[prod] ?: 0
                        val canAdd = (prod.stock - qty) > 0
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(prod.description, style = MaterialTheme.typography.bodySmall, color = PizzeriaColors.TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Text("$${prod.price}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Button(
                                    onClick = { cart[prod] = qty + 1 },
                                    enabled = canAdd
                                ) {
                                    Text(if (!canAdd) "Agotado" else if (qty > 0) "En carrito ($qty)" else "Ordenar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}