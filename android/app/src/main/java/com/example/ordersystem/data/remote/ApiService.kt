package com.example.ordersystem.data.remote

import com.example.ordersystem.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit API 接口定义 — 对应后端所有 REST 端点
 */
interface ApiService {

    // ═══════════════ Auth ═══════════════

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<AuthData>>

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<AuthData>>

    // ═══════════════ Dishes ═══════════════

    /** 浏览菜品（?all=true 可查看已下架的） */
    @GET("api/dishes")
    suspend fun getDishes(@Query("all") all: Boolean = false): Response<ApiResponse<List<DishDto>>>

    /** 查看单个菜品 */
    @GET("api/dishes/{id}")
    suspend fun getDish(@Path("id") id: String): Response<ApiResponse<DishDto>>

    /** 新增菜品（厨师） */
    @POST("api/dishes")
    suspend fun createDish(@Body body: CreateDishRequest): Response<ApiResponse<DishDto>>

    /** 编辑菜品（厨师） */
    @PUT("api/dishes/{id}")
    suspend fun updateDish(
        @Path("id") id: String,
        @Body body: UpdateDishRequest
    ): Response<ApiResponse<DishDto>>

    /** 上传图片 */
    @POST("api/upload")
    suspend fun uploadImage(@Body body: ImageUploadRequest): Response<ApiResponse<ImageUploadResponse>>

    /** 上架/下架切换（厨师） */
    @PATCH("api/dishes/{id}/toggle")
    suspend fun toggleDish(@Path("id") id: String): Response<ApiResponse<DishDto>>

    // ═══════════════ Orders ═══════════════

    /** 下单 */
    @POST("api/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): Response<ApiResponse<OrderDto>>

    /** 查询订单（顾客看自己的，厨师看全部） */
    @GET("api/orders")
    suspend fun getOrders(): Response<ApiResponse<List<OrderDto>>>

    /** 查看单个订单 */
    @GET("api/orders/{id}")
    suspend fun getOrder(@Path("id") id: Int): Response<ApiResponse<OrderDto>>

    /** 更新订单状态（厨师） */
    @PATCH("api/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: Int,
        @Body body: UpdateStatusRequest
    ): Response<ApiResponse<OrderDto>>
}
