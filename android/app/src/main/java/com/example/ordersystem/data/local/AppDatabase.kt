package com.example.ordersystem.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ordersystem.data.local.dao.DishDao
import com.example.ordersystem.data.local.dao.OrderDao
import com.example.ordersystem.data.local.entity.CachedDish
import com.example.ordersystem.data.local.entity.CachedOrder

/**
 * Room 数据库 — SQLite 本地缓存
 *
 * 使用场景：
 *  - 顾客浏览菜品 → 先展示缓存，再从网络刷新
 *  - 顾客查看历史订单 → 离线可看
 *  - 减少网络请求，提升 UI 响应速度
 */
@Database(
    entities = [CachedDish::class, CachedOrder::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dishDao(): DishDao
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "order_system_cache.db"      // SQLite 文件名
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
