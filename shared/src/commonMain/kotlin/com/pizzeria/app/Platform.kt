package com.pizzeria.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

data class SavedCredentials(val username: String, val password: String)

expect object BiometricHelper {
    fun saveCredentials(username: String, password: String)
    fun hasSavedCredentials(): Boolean
    fun authenticate(
        onSuccess: (SavedCredentials) -> Unit,
        onError: (String) -> Unit
    )
}

expect object PushNotificationHelper {
    fun requestPermission()
    fun showNotification(title: String, body: String)
}