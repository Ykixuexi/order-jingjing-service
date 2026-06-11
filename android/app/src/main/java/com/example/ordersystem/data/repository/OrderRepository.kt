package com.example.ordersystem.data.repository

import com.example.ordersystem.data.local.dao.OrderDao
import com.example.ordersystem.data.local.entity.CachedOrder
import com.example.ordersystem.data.remote.RetrofitClient
import com.example.ordersystem.data.remote.dto.CreateOrderRequest
import com.example.ordersystem.data.remote.dto.OrderDto
import com.example.ordersystem.data.remote.dto.OrderItemRequest
import com.example.ordersystem.data.remote.dto.UpdateStatusRequest
import com.google.gson.Gson

/**
 * 订单仓库 — 网络 + 本地缓存
 */
class OrderRepository(private val orderDao: OrderDao) {

    private val api = RetrofitClient.apiService
    private val gson = Gson()

    /**
     * 顾客下单
     */
    suspend fun createOrder(items: List<Pair<String, Int>>, note: String = ""): Result<OrderDto> {
        return try {
            val orderItems = items.map { (dishId, qty) ->
                OrderItemRequest(dishId, qty)
            }
            val response = api.createOrder(CreateOrderRequest(orderItems, note))
            if (response.isSuccessful && response.body()?.code == 0) {
                val order = response.body()!!.data!!
                // 缓存到本地
                orderDao.upsert(order.toCachedEntity())
                Result.success(order)
            } else {
                Result.failure(Exception(response.body()?.message ?: "下单失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /**
     * 查询订单（顾客看自己的，厨师看全部）
     */
    suspend fun getOrders(): Result<List<OrderDto>> {
        return try {
            val response = api.getOrders()
            if (response.isSuccessful && response.body()?.code == 0) {
                val orders = response.body()!!.data!!
                // 缓存到本地
                val cached = orders.map { it.toCachedEntity() }
                orderDao.upsertAll(cached)
                Result.success(orders)
            } else {
                Result.failure(Exception(response.body()?.message ?: "获取订单失败"))
            }
        } catch (e: Exception) {
            // 网络失败 → 返回缓存
            val cached = orderDao.getAll()
            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDto() })
            } else {
                Result.failure(Exception("网络错误: ${e.message}"))
            }
        }
    }

    /**
     * 按用户 ID 查询缓存订单
     */
    suspend fun getCachedOrdersByUser(userId: Int): List<OrderDto> {
        return orderDao.getByUserId(userId).map { it.toDto() }
    }

    /**
     * 更新订单状态（厨师）
     */
    suspend fun updateStatus(orderId: Int, status: String): Result<OrderDto> {
        return try {
            val response = api.updateOrderStatus(orderId, UpdateStatusRequest(status))
            if (response.isSuccessful && response.body()?.code == 0) {
                val order = response.body()!!.data!!
                orderDao.upsert(order.toCachedEntity())
                Result.success(order)
            } else {
                Result.failure(Exception(response.body()?.message ?: "更新失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }
}

// ── 扩展函数：DTO ↔ Entity ──

private fun OrderDto.toCachedEntity() = CachedOrder(
    id = id,
    userId = userId,
    itemsJson = Gson().toJson(items),
    totalPrice = totalPrice,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun CachedOrder.toDto(): OrderDto {
    val items = try {
        val arr = Gson().fromJson(itemsJson, Array<com.example.ordersystem.data.remote.dto.OrderItemDto>::class.java)
        arr.toList()
    } catch (_: Exception) {
        emptyList()
    }
    return OrderDto(
        id = id,
        userId = userId,
        items = items,
        totalPrice = totalPrice,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
