package com.pizzeria.app

import platform.UIKit.UIDevice

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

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