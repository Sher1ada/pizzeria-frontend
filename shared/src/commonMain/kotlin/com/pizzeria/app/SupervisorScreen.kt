package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun SupervisorScreen(nombre: String, onLogout: () -> Unit) {
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var orders by remember { mutableStateOf<List<OrderDTO>>(emptyList()) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadData() {
        scope.launch {
            products = KtorClient.fetchProducts()
            orders = KtorClient.fetchOrders()
        }
    }

    LaunchedEffect(Unit) { loadData() }

    val totalIngresos = orders.sumOf { it.total }
    val inventoryProducts = products.filter { prod ->
        val isPizza = prod.category.equals("Pizzas", ignoreCase = true) ||
                prod.name.lowercase().contains("pizza") ||
                prod.stock >= 900
        !isPizza
    }

    Scaffold(
        topBar = {
            PizzeriaTopBar(title = "Hola, $nombre", roleBadge = "Supervisor", onLogout = onLogout)
        }
    ) { padding ->
        ResponsiveContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resumen Operativo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { loadData() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                        }
                    }
                }

                // Tarjetas de métricas
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Ventas Totales", style = MaterialTheme.typography.labelMedium)
                                Text("$${totalIngresos}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Pedidos Registrados", style = MaterialTheme.typography.labelMedium)
                                Text("${orders.size}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }

                item {
                    StatusBanner(message = statusMsg, isError = false)
                }

                item {
                    Text("Control de Inventario (Bebidas e Insumos)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (inventoryProducts.isEmpty()) {
                    item {
                        Text(
                            text = "No hay bebidas o productos con control de inventario registrados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PizzeriaColors.TextMuted
                        )
                    }
                } else {
                    items(inventoryProducts) { prod ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(prod.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Stock actual: ${prod.stock} unidades",
                                        color = if (prod.stock < 5) MaterialTheme.colorScheme.error else PizzeriaColors.SuccessGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        val res = KtorClient.updateProduct(
                                            prod.id,
                                            ProductRequest(prod.name, prod.description, prod.price, prod.category, prod.stock + 5)
                                        )
                                        statusMsg = if (res.success) "+5 unidades agregadas a ${prod.name}" else res.message
                                        loadData()
                                    }
                                }) {
                                    Icon(Icons.Default.AddCircle, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("+5 Stock")
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Últimas Ventas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(orders.take(10)) { order ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${order.quantity}x ${order.productName}", fontWeight = FontWeight.SemiBold)
                                Text("Atendió: ${order.sellerUsername}", style = MaterialTheme.typography.bodySmall, color = PizzeriaColors.TextMuted)
                            }
                            Text("$${order.total}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}