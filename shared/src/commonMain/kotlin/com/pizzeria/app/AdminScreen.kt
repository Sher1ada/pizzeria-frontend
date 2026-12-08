package com.pizzeria.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(nombre: String, onLogout: () -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf<List<UserDTO>>(emptyList()) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    // Campos formulario usuario
    var newUsername by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("VENDEDOR") }
    val roles = listOf("ADMIN", "SUPERVISOR", "VENDEDOR", "CLIENTE")

    // Campos formulario producto
    var prodName by remember { mutableStateOf("") }
    var prodDesc by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodStock by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    fun refreshAll() {
        scope.launch {
            isLoading = true
            users = KtorClient.fetchUsers()
            products = KtorClient.fetchProducts()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { refreshAll() }

    Scaffold(
        topBar = {
            PizzeriaTopBar(title = "Hola, $nombre", roleBadge = "Administrador", onLogout = onLogout)
        }
    ) { padding ->
        ResponsiveContainer(modifier = Modifier.padding(padding)) { isWide ->
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Usuarios (${users.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Productos (${products.size})") })
                }

                Spacer(Modifier.height(12.dp))
                StatusBanner(message = statusMsg, isError = isError)
                if (statusMsg != null) Spacer(Modifier.height(10.dp))

                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                }

                if (selectedTab == 0) {
                    // --- PESTAÑA USUARIOS ---
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Registrar Nuevo Usuario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = newUsername,
                                        onValueChange = { newUsername = it },
                                        label = { Text("Nombre de usuario") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newPassword,
                                        onValueChange = { newPassword = it },
                                        label = { Text("Contraseña (mín. 4 caracteres)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    // Selector de Rol
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        roles.forEach { role ->
                                            FilterChip(
                                                selected = selectedRole == role,
                                                onClick = { selectedRole = role },
                                                label = { Text(role) }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (newUsername.isBlank() || newPassword.length < 4) {
                                                isError = true
                                                statusMsg = "Ingresa un usuario y contraseña de al menos 4 caracteres."
                                                return@Button
                                            }
                                            scope.launch {
                                                val res = KtorClient.createUser(CreateUserRequest(newUsername, newPassword, selectedRole))
                                                isError = !res.success
                                                statusMsg = res.message
                                                if (res.success) {
                                                    newUsername = ""
                                                    newPassword = ""
                                                    refreshAll()
                                                }
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Crear Usuario")
                                    }
                                }
                            }
                        }

                        items(users) { user ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(user.username, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Rol: ${user.role}", color = PizzeriaColors.TextMuted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (user.username != "admin") {
                                        IconButton(onClick = {
                                            scope.launch {
                                                val res = KtorClient.deleteUser(user.username)
                                                isError = !res.success
                                                statusMsg = res.message
                                                refreshAll()
                                            }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // --- PESTAÑA PRODUCTOS ---
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Agregar Producto al Menú", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Nombre de pizza / bebida") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = prodDesc, onValueChange = { prodDesc = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(value = prodPrice, onValueChange = { prodPrice = it }, label = { Text("Precio ($)") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = prodStock, onValueChange = { prodStock = it }, label = { Text("Stock inicial") }, modifier = Modifier.weight(1f))
                                    }
                                    Button(
                                        onClick = {
                                            val priceVal = prodPrice.toDoubleOrNull()
                                            val stockVal = prodStock.toIntOrNull()
                                            if (prodName.isBlank() || priceVal == null || priceVal <= 0 || stockVal == null || stockVal < 0) {
                                                isError = true
                                                statusMsg = "Verifica nombre, precio mayor a 0 y stock válido."
                                                return@Button
                                            }
                                            scope.launch {
                                                val res = KtorClient.createProduct(ProductRequest(prodName, prodDesc, priceVal, "Pizzas", stockVal))
                                                isError = !res.success
                                                statusMsg = res.message
                                                if (res.success) {
                                                    prodName = ""; prodDesc = ""; prodPrice = ""; prodStock = ""
                                                    refreshAll()
                                                }
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Guardar Producto")
                                    }
                                }
                            }
                        }

                        items(products) { prod ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(prod.name, fontWeight = FontWeight.Bold)
                                        Text(prod.description, style = MaterialTheme.typography.bodySmall, color = PizzeriaColors.TextMuted)
                                        Text("$${prod.price}  •  Stock: ${prod.stock}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            val res = KtorClient.deleteProduct(prod.id)
                                            isError = !res.success
                                            statusMsg = res.message
                                            refreshAll()
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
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