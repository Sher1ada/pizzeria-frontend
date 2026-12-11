package com.pizzeria.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: (String, String) -> Unit,
    onBiometricClick: (() -> Unit)? = null,
    externalErrorMessage: String? = null
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    var showRegisterDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val activeError = externalErrorMessage ?: errorMessage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocalPizza,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pizzería Multiplataforma",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Inicia sesión para continuar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PizzeriaColors.TextMuted
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorMessage = ""
                        successMessage = ""
                    },
                    label = { Text("Usuario") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = ""
                        successMessage = ""
                    },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Mostrar contraseña"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = { showForgotDialog = true }) {
                        Text(
                            text = "¿Olvidaste tu usuario o contraseña?",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (activeError.isNotEmpty()) {
                    StatusBanner(message = activeError, isError = true)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (successMessage.isNotEmpty()) {
                    StatusBanner(message = successMessage, isError = false)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Button(
                    onClick = {
                        val cleanUser = username.trim()
                        val cleanPass = password.trim()
                        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
                            errorMessage = "Por favor completa usuario y contraseña."
                            return@Button
                        }

                        isLoading = true
                        errorMessage = ""
                        successMessage = ""

                        scope.launch {
                            val response = KtorClient.login(LoginRequest(cleanUser, cleanPass))
                            isLoading = false

                            if (response.success && !response.role.isNullOrBlank()) {
                                BiometricHelper.saveCredentials(cleanUser, cleanPass)
                                PushNotificationHelper.requestPermission()
                                onLoginSuccess(response.role, response.nombre ?: cleanUser)
                            } else {
                                errorMessage = response.message
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Conectando...")
                    } else {
                        Text("Ingresar", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        if (onBiometricClick != null) {
                            onBiometricClick()
                        } else {
                            errorMessage = ""
                            BiometricHelper.authenticate(
                                onSuccess = { creds ->
                                    isLoading = true
                                    scope.launch {
                                        val response = KtorClient.login(LoginRequest(creds.username, creds.password))
                                        isLoading = false
                                        if (response.success && !response.role.isNullOrBlank()) {
                                            PushNotificationHelper.requestPermission()
                                            onLoginSuccess(response.role, response.nombre ?: creds.username)
                                        } else {
                                            errorMessage = response.message
                                        }
                                    }
                                },
                                onError = { msg ->
                                    errorMessage = msg
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ingresar con Huella")
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("¿No tienes cuenta?", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { showRegisterDialog = true }) {
                        Text("Regístrate aquí", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        var regUser by remember { mutableStateOf("") }
        var regPass by remember { mutableStateOf("") }
        var regError by remember { mutableStateOf("") }
        var regLoading by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!regLoading) showRegisterDialog = false },
            title = { Text("Crear Cuenta Nueva", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Regístrate como cliente para ordenar tus pizzas.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = regUser,
                        onValueChange = { regUser = it; regError = "" },
                        label = { Text("Nuevo Usuario") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = regPass,
                        onValueChange = { regPass = it; regError = "" },
                        label = { Text("Contraseña (mín. 4 caracteres)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (regError.isNotEmpty()) {
                        Text(regError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !regLoading,
                    onClick = {
                        if (regUser.trim().length < 3 || regPass.trim().length < 4) {
                            regError = "Usuario (mín. 3 letras) y contraseña (mín. 4 caracteres) requeridos."
                            return@Button
                        }
                        regLoading = true
                        scope.launch {
                            val res = KtorClient.register(LoginRequest(regUser.trim(), regPass.trim()))
                            regLoading = false
                            if (res.success) {
                                username = regUser.trim()
                                password = ""
                                successMessage = res.message
                                errorMessage = ""
                                showRegisterDialog = false
                            } else {
                                regError = res.message
                            }
                        }
                    }
                ) {
                    Text(if (regLoading) "Registrando..." else "Registrarme")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegisterDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showForgotDialog) {
        var recUser by remember { mutableStateOf(username) }
        var newPass by remember { mutableStateOf("") }
        var recError by remember { mutableStateOf("") }
        var recLoading by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!recLoading) showForgotDialog = false },
            title = { Text("Recuperar Acceso", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Ingresa tu nombre de usuario para asignar una nueva contraseña. Si olvidaste tu usuario, contacta al Administrador.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = recUser,
                        onValueChange = { recUser = it; recError = "" },
                        label = { Text("Tu Usuario") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; recError = "" },
                        label = { Text("Nueva Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recError.isNotEmpty()) {
                        Text(recError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !recLoading,
                    onClick = {
                        if (recUser.trim().isEmpty() || newPass.trim().length < 4) {
                            recError = "Ingresa un usuario válido y una contraseña de mínimo 4 caracteres."
                            return@Button
                        }
                        recLoading = true
                        scope.launch {
                            val res = KtorClient.resetPassword(LoginRequest(recUser.trim(), newPass.trim()))
                            recLoading = false
                            if (res.success) {
                                username = recUser.trim()
                                password = ""
                                successMessage = res.message
                                errorMessage = ""
                                showForgotDialog = false
                            } else {
                                recError = res.message
                            }
                        }
                    }
                ) {
                    Text(if (recLoading) "Guardando..." else "Restablecer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancelar") }
            }
        )
    }
}