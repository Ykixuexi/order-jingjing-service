package com.example.ordersystem.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room 实体 — 本地缓存的订单
 * 让顾客离线也能看到自己的历史订单
 */
@Entity(tableName = "cached_orders")
data class CachedOrder(
    @PrimaryKey
    val id: Int,
    val userId: Int,
    val itemsJson: String,     // JSON 序列化的订单菜品列表
    val totalPrice: Double,
    val status: String,
    val createdAt: String,
    val updatedAt: String?,
    val cachedAt: Long = System.currentTimeMillis()
)
