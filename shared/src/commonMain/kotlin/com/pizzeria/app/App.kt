package com.pizzeria.app

import androidx.compose.runtime.*

@Composable
fun App(
    onBiometricClick: ((onSuccess: (role: String, name: String) -> Unit) -> Unit)? = null
) {
    var userRole by remember { mutableStateOf<String?>(null) }
    var userName by remember { mutableStateOf<String?>(null) }

    PizzeriaTheme {
        if (userRole == null || userName == null) {
            LoginScreen(
                onLoginSuccess = { role, nombre ->
                    val cleanRole = role.uppercase().trim()
                    KtorClient.currentUserRole = cleanRole
                    userRole = cleanRole
                    userName = nombre
                },
                onBiometricClick = onBiometricClick?.let { triggerBiometric ->
                    {
                        triggerBiometric { role, nombre ->
                            val cleanRole = role.uppercase().trim()
                            KtorClient.currentUserRole = cleanRole
                            userRole = cleanRole
                            userName = nombre
                        }
                    }
                }
            )
        } else {
            val logoutAction = {
                KtorClient.logout()
                userRole = null
                userName = null
            }

            when (userRole!!) {
                "ADMINISTRADOR", "ADMIN" -> AdminScreen(nombre = userName!!, onLogout = logoutAction)
                "SUPERVISOR" -> SupervisorScreen(nombre = userName!!, onLogout = logoutAction)
                "VENDEDOR" -> VendedorScreen(nombre = userName!!, onLogout = logoutAction)
                "CLIENTE" -> ClientScreen(nombre = userName!!, onLogout = logoutAction)
                else -> ClientScreen(nombre = userName!!, onLogout = logoutAction)
            }
        }
    }
}