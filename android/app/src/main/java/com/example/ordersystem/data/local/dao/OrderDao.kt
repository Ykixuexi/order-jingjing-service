package com.example.ordersystem.data.local.dao

import androidx.room.*
import com.example.ordersystem.data.local.entity.CachedOrder

/**
 * 订单本地缓存 DAO
 */
@Dao
interface OrderDao {

    /** 批量插入/更新订单 */
    @Upsert
    suspend fun upsertAll(orders: List<CachedOrder>)

    /** 插入单个订单 */
    @Upsert
    suspend fun upsert(order: CachedOrder)

    /** 按用户 ID 查询 */
    @Query("SELECT * FROM cached_orders WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getByUserId(userId: Int): List<CachedOrder>

    /** 查询全部订单（厨师视角） */
    @Query("SELECT * FROM cached_orders ORDER BY createdAt DESC")
    suspend fun getAll(): List<CachedOrder>

    /** 清空缓存 */
    @Query("DELETE FROM cached_orders")
    suspend fun clearAll()
}
