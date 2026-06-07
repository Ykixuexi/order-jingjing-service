package com.example.ordersystem.data.local.dao

import androidx.room.*
import com.example.ordersystem.data.local.entity.CachedDish

/**
 * 菜品本地缓存 DAO
 */
@Dao
interface DishDao {

    /** 批量插入/更新菜品（冲突时替换，保持缓存最新） */
    @Upsert
    suspend fun upsertAll(dishes: List<CachedDish>)

    /** 获取所有缓存菜品（只取上架的） */
    @Query("SELECT * FROM cached_dishes WHERE available = 1 ORDER BY cachedAt DESC")
    suspend fun getAvailable(): List<CachedDish>

    /** 获取全部缓存菜品（含下架） */
    @Query("SELECT * FROM cached_dishes ORDER BY cachedAt DESC")
    suspend fun getAll(): List<CachedDish>

    /** 清空缓存 */
    @Query("DELETE FROM cached_dishes")
    suspend fun clearAll()
}
