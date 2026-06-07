package com.example.ordersystem.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room 实体 — 本地缓存的菜品
 * SQLite 仅用于 Android 端离线缓存，提升浏览速度，不作为服务端数据库
 */
@Entity(tableName = "cached_dishes")
data class CachedDish(
    @PrimaryKey
    val id: String,            // MongoDB _id
    val name: String,
    val price: Double,
    val image: String,
    val description: String,
    val available: Boolean,
    val cachedAt: Long = System.currentTimeMillis()  // 缓存时间戳
)
