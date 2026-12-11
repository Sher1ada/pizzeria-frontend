package com.pizzeria.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

fun initAndroidPlatformHelpers(activity: FragmentActivity) {
    BiometricHelper.init(activity)
    PushNotificationHelper.init(activity)
}

actual object BiometricHelper {
    private var activityRef: WeakReference<FragmentActivity>? = null

    fun init(activity: FragmentActivity) {
        activityRef = WeakReference(activity)
    }

    actual fun saveCredentials(username: String, password: String) {
        val ctx: Context = activityRef?.get() ?: return
        val prefs = ctx.getSharedPreferences("pizzeria_biometric", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putString("bio_user", username)
        editor.putString("bio_pass", password)
        editor.apply()
    }

    actual fun hasSavedCredentials(): Boolean {
        val ctx: Context = activityRef?.get() ?: return false
        val prefs = ctx.getSharedPreferences("pizzeria_biometric", Context.MODE_PRIVATE)
        return !prefs.getString("bio_user", null).isNullOrEmpty()
    }

    actual fun authenticate(
        onSuccess: (SavedCredentials) -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = activityRef?.get()
        if (activity == null) {
            onError("No se pudo acceder a la actividad de Android.")
            return
        }

        val prefs = activity.getSharedPreferences("pizzeria_biometric", Context.MODE_PRIVATE)
        val savedUser = prefs.getString("bio_user", null)
        val savedPass = prefs.getString("bio_pass", null)

        if (savedUser.isNullOrEmpty() || savedPass.isNullOrEmpty()) {
            onError("Primero inicia sesión una vez con tu usuario y contraseña para vincular tu huella.")
            return
        }

        val biometricManager = BiometricManager.from(activity)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onError("Tu dispositivo no tiene huella digital configurada.")
            return
        }

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess(SavedCredentials(savedUser, savedPass))
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError("Autenticación cancelada o fallida: $errString")
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Huella no reconocida. Intenta de nuevo.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Ingreso Biométrico - Pizzería")
            .setSubtitle("Usa tu huella digital para entrar como $savedUser")
            .setNegativeButtonText("Cancelar")
            .build()

        prompt.authenticate(promptInfo)
    }
}

actual object PushNotificationHelper {
    private const val CHANNEL_ID = "pizzeria_orders_channel"
    private var appContext: Context? = null
    private var notifId = 100

    fun init(activity: FragmentActivity) {
        appContext = activity.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pedidos y Ventas Pizzería",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de nuevos pedidos de clientes y asistente IA"
            }
            val manager = appContext?.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
    }

    actual fun requestPermission() {}

    actual fun showNotification(title: String, body: String) {
        val ctx = appContext ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notifId++, notification)
    }
}