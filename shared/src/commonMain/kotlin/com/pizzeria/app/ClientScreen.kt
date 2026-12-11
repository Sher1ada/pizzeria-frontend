package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

data class ChatBubble(
    val text: String,
    val isUser: Boolean,
    val isOrderConfirmation: Boolean = false
)

@Composable
fun ClientScreen(nombre: String, onLogout: () -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    val cart = remember { mutableStateMapOf<Product, Int>() }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val chatMessages = remember {
        mutableStateListOf(
            ChatBubble(
                text = "¡Hola $nombre! Soy tu asistente de IA. Dime qué pizzas o bebidas te gustaría pedir y yo enviaré tu orden directo al vendedor.",
                isUser = false
            )
        )
    }
    var chatInput by remember { mutableStateOf("") }
    var isAiTyping by remember { mutableStateOf(false) }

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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Asistente IA (Pedidos)") },
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Menú Manual") },
                        icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null) }
                    )
                }

                if (selectedTab == 0) {
                    // --- PESTAÑA ASISTENTE DE IA ---
                    Card(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(chatMessages) { msg ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            msg.isUser -> MaterialTheme.colorScheme.primary
                                            msg.isOrderConfirmation -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.widthIn(max = 520.dp)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            modifier = Modifier.padding(12.dp),
                                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (isAiTyping) {
                                item {
                                    Text(
                                        "El asistente está preparando tu respuesta...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PizzeriaColors.TextMuted
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Ej: Quiero 2 pizzas pepperoni y 1 refresco") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            enabled = chatInput.isNotBlank() && !isAiTyping,
                            onClick = {
                                val userMsg = chatInput.trim()
                                chatInput = ""
                                chatMessages.add(ChatBubble(userMsg, isUser = true))
                                isAiTyping = true

                                scope.launch {
                                    val res = KtorClient.askAiAssistant(nombre, userMsg)
                                    isAiTyping = false
                                    chatMessages.add(
                                        ChatBubble(
                                            text = res.reply,
                                            isUser = false,
                                            isOrderConfirmation = res.orderCreated
                                        )
                                    )
                                    if (res.orderCreated) {
                                        loadMenu()
                                    }
                                }
                            },
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                        }
                    }
                } else {
                    // --- PESTAÑA MENÚ MANUAL ---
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
                                        statusMsg = res.message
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
                            val isPizza = prod.category.equals("Pizzas", ignoreCase = true) ||
                                    prod.name.lowercase().contains("pizza") ||
                                    prod.stock >= 900
                            val canAdd = isPizza || (prod.stock - qty) > 0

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
                                        Text(
                                            text = if (isPizza) "$${prod.price}  •  Preparada al momento"
                                            else "$${prod.price}  •  Disponibles: ${prod.stock - qty}",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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
}