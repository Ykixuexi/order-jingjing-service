package com.example.ordersystem.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * 后端统一返回结构: { code: Int, message: String, data: T }
 */
data class ApiResponse<T>(
    val code: Int,
    val message: String,
    val data: T?
)

/** 登录请求 */
data class LoginRequest(
    val username: String,
    val password: String
)

/** 注册请求 */
data class RegisterRequest(
    val username: String,
    val password: String,
    val role: String          // "customer" | "chef"
)

/** 登录/注册返回的 data */
data class AuthData(
    val token: String,
    val user: UserDto
)

/** 用户信息 */
data class UserDto(
    val id: Int,
    val username: String,
    val role: String
)

/** 菜品 */
data class DishDto(
    @SerializedName("_id")
    val id: String,
    val name: String,
    val price: Double,
    val image: String,
    val description: String,
    val available: Boolean
)

/** 订单中的菜品项 */
data class OrderItemDto(
    val dishId: String,
    val name: String,
    val price: Double,
    val quantity: Int
)

/** 下单请求 */
data class CreateOrderRequest(
    val items: List<OrderItemRequest>,
    val note: String = ""
)

data class OrderItemRequest(
    val dishId: String,
    val quantity: Int
)

/** 订单 */
data class OrderDto(
    val id: Int,
    val userId: Int,
    val items: List<OrderItemDto>,
    val totalPrice: Double,
    val status: String,
    val note: String = "",
    val createdAt: String,
    val updatedAt: String?
)

/** 新增/编辑菜品请求 */
data class CreateDishRequest(
    val name: String,
    val price: Double,
    val image: String = "",
    val description: String = ""
)

data class UpdateDishRequest(
    val name: String,
    val price: Double,
    val image: String = "",
    val description: String = "",
    val available: Boolean = true
)

/** 图片上传请求 */
data class ImageUploadRequest(
    val image: String  // base64
)

/** 图片上传返回 */
data class ImageUploadResponse(
    val url: String
)

/** 更新订单状态 */
data class UpdateStatusRequest(
    val status: String
)
