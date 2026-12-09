package com.pizzeria.app

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// DTOs adicionales para soportar CRUD completo en el frontend
@Serializable
data class ProductRequest(
    val name: String,
    val description: String = "",
    val price: Double,
    val category: String = "Pizzas",
    val stock: Int = 0
)

@Serializable
data class UserDTO(
    val username: String,
    val role: String
)

@Serializable
data class CreateUserRequest(
    val username: String,
    val password: String,
    val role: String
)

@Serializable
data class OrderItemRequest(
    val productId: Int,
    val quantity: Int
)

@Serializable
data class CreateOrderRequest(
    val sellerUsername: String,
    val items: List<OrderItemRequest>
)

@Serializable
data class OrderDTO(
    val id: Int,
    val productName: String,
    val quantity: Int,
    val total: Double,
    val sellerUsername: String,
    val status: String
)

@Serializable
data class ApiResponse(
    val success: Boolean,
    val message: String
)

object KtorClient {
    private const val BASE_URL = "https://pizzeria-backend-ez13.onrender.com"

    // Rol activo de la sesión para enviarlo en el header X-User-Role
    var currentUserRole: String = ""

    val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = true
            })
        }
        // Timeout de 60s para soportar el despertar en frío de la capa gratuita de Render
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 60_000
            socketTimeoutMillis = 60_000
        }
        // Evita compresión Gzip/Brotli incompatible con el chequeo de Content-Length en WasmJs
        defaultRequest {
            header(HttpHeaders.AcceptEncoding, "identity")
        }
    }

    // --- AUTENTICACIÓN ---
    suspend fun login(request: LoginRequest): LoginResponse {
        return try {
            val response: LoginResponse = client.post("$BASE_URL/login") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()

            if (response.success && response.role != null) {
                currentUserRole = response.role
            }
            response
        } catch (e: Exception) {
            e.printStackTrace()
            LoginResponse(
                success = false,
                message = "No se pudo conectar con el servidor (puede estar despertando en Render, intenta en unos segundos)."
            )
        }
    }

    fun logout() {
        currentUserRole = ""
    }

    // --- PRODUCTOS ---
    suspend fun fetchProducts(): List<Product> {
        return try {
            client.get("$BASE_URL/products").body()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun createProduct(request: ProductRequest): ApiResponse {
        return try {
            client.post("$BASE_URL/products") {
                contentType(ContentType.Application.Json)
                header("X-User-Role", currentUserRole)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al crear producto: ${e.message}")
        }
    }

    suspend fun updateProduct(id: String, request: ProductRequest): ApiResponse {
        return try {
            client.put("$BASE_URL/products/$id") {
                contentType(ContentType.Application.Json)
                header("X-User-Role", currentUserRole)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al actualizar producto: ${e.message}")
        }
    }

    suspend fun deleteProduct(id: String): ApiResponse {
        return try {
            client.delete("$BASE_URL/products/$id") {
                header("X-User-Role", currentUserRole)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al eliminar producto: ${e.message}")
        }
    }

    // --- VENTAS / PEDIDOS ---
    suspend fun fetchOrders(): List<OrderDTO> {
        return try {
            client.get("$BASE_URL/orders") {
                header("X-User-Role", currentUserRole)
            }.body()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun createOrder(request: CreateOrderRequest): ApiResponse {
        return try {
            client.post("$BASE_URL/orders") {
                contentType(ContentType.Application.Json)
                header("X-User-Role", currentUserRole)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al registrar pedido: ${e.message}")
        }
    }

    // --- USUARIOS (Solo ADMIN) ---
    suspend fun fetchUsers(): List<UserDTO> {
        return try {
            client.get("$BASE_URL/users") {
                header("X-User-Role", currentUserRole)
            }.body()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun createUser(request: CreateUserRequest): ApiResponse {
        return try {
            client.post("$BASE_URL/users") {
                contentType(ContentType.Application.Json)
                header("X-User-Role", currentUserRole)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al crear usuario: ${e.message}")
        }
    }

    suspend fun deleteUser(username: String): ApiResponse {
        return try {
            client.delete("$BASE_URL/users/$username") {
                header("X-User-Role", currentUserRole)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error al eliminar usuario: ${e.message}")
        }
    }

    // --- REGISTRO Y RECUPERACIÓN ---
    suspend fun register(request: LoginRequest): ApiResponse {
        return try {
            client.post("$BASE_URL/register") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error de conexión al registrar: ${e.message}")
        }
    }

    suspend fun resetPassword(request: LoginRequest): ApiResponse {
        return try {
            client.post("$BASE_URL/reset-password") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            ApiResponse(false, "Error de conexión al restablecer: ${e.message}")
        }
    }
}