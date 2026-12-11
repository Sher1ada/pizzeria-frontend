package com.pizzeria.app

class WasmPlatform : Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

@JsFun("(key, value) => { window.localStorage.setItem(key, value); }")
private external fun jsSetStorage(key: String, value: String)

@JsFun("(key) => window.localStorage.getItem(key)")
private external fun jsGetStorage(key: String): String?

@JsFun("""
(username, onOk, onErr) => {
    if (!window.PublicKeyCredential) {
        onErr("Este navegador no soporta autenticación biométrica WebAuthn.");
        return;
    }
    const challenge = new Uint8Array(32);
    window.crypto.getRandomValues(challenge);
    const userId = new TextEncoder().encode(username);

    navigator.credentials.create({
        publicKey: {
            challenge: challenge,
            rp: { name: "Pizzeria Multiplataforma" },
            user: { id: userId, name: username, displayName: username },
            pubKeyCredParams: [{ alg: -7, type: "public-key" }, { alg: -257, type: "public-key" }],
            authenticatorSelection: { authenticatorAttachment: "platform", userVerification: "required" },
            timeout: 30000
        }
    }).then(() => {
        onOk();
    }).catch((err) => {
        onErr("No se pudo verificar la huella/biometría en el navegador: " + err.message);
    });
}
""")
private external fun triggerWebBiometric(
    username: String,
    onOk: () -> Unit,
    onErr: (String) -> Unit
)

@JsFun("() => { if ('Notification' in window && Notification.permission === 'default') { Notification.requestPermission(); } }")
private external fun requestWebNotificationPermission()

@JsFun("""
(title, body) => {
    if ('Notification' in window && Notification.permission === 'granted') {
        new Notification(title, { body: body });
    }
}
""")
private external fun showWebNotification(title: String, body: String)

actual object BiometricHelper {
    actual fun saveCredentials(username: String, password: String) {
        jsSetStorage("pizzeria_bio_user", username)
        jsSetStorage("pizzeria_bio_pass", password)
    }

    actual fun hasSavedCredentials(): Boolean {
        return !jsGetStorage("pizzeria_bio_user").isNullOrEmpty()
    }

    actual fun authenticate(
        onSuccess: (SavedCredentials) -> Unit,
        onError: (String) -> Unit
    ) {
        val savedUser = jsGetStorage("pizzeria_bio_user")
        val savedPass = jsGetStorage("pizzeria_bio_pass")

        if (savedUser.isNullOrEmpty() || savedPass.isNullOrEmpty()) {
            onError("Primero inicia sesión una vez con tu usuario y contraseña para vincular tu huella.")
            return
        }

        triggerWebBiometric(
            username = savedUser,
            onOk = { onSuccess(SavedCredentials(savedUser, savedPass)) },
            onErr = { msg -> onError(msg) }
        )
    }
}

actual object PushNotificationHelper {
    actual fun requestPermission() {
        requestWebNotificationPermission()
    }

    actual fun showNotification(title: String, body: String) {
        showWebNotification(title, body)
    }
}