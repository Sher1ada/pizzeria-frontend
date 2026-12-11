package com.pizzeria.app

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()
actual object BiometricHelper {
    actual fun saveCredentials(username: String, password: String) {}
    actual fun hasSavedCredentials(): Boolean = false
    actual fun authenticate(onSuccess: (SavedCredentials) -> Unit, onError: (String) -> Unit) {
        onError("Biometría no disponible en esta plataforma.")
    }
}

actual object PushNotificationHelper {
    actual fun requestPermission() {}
    actual fun showNotification(title: String, body: String) {}
}