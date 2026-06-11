package com.example.ordersystem.data.repository

import com.example.ordersystem.data.local.dao.DishDao
import com.example.ordersystem.data.local.entity.CachedDish
import com.example.ordersystem.data.remote.RetrofitClient
import com.example.ordersystem.data.remote.dto.CreateDishRequest
import com.example.ordersystem.data.remote.dto.DishDto
import com.example.ordersystem.data.remote.dto.ImageUploadRequest
import com.example.ordersystem.data.remote.dto.UpdateDishRequest

/**
 * 菜品仓库 — 网络优先 + Room 本地缓存
 */
class DishRepository(private val dishDao: DishDao) {

    private val api = RetrofitClient.apiService

    /**
     * 获取菜品列表（先返回缓存，再网络刷新）
     * @param all 是否包含已下架菜品（厨师用）
     */
    suspend fun getDishes(all: Boolean = false): Result<List<DishDto>> {
        return try {
            val response = api.getDishes(all)
            if (response.isSuccessful && response.body()?.code == 0) {
                val dishes = response.body()!!.data!!

                // 同步到 Room 缓存
                val cached = dishes.map { it.toCachedEntity() }
                dishDao.upsertAll(cached)

                Result.success(dishes)
            } else {
                Result.failure(Exception(response.body()?.message ?: "获取菜品失败"))
            }
        } catch (e: Exception) {
            // 网络失败 → 返回缓存数据（仅上架的）
            val cached = if (all) dishDao.getAll() else dishDao.getAvailable()
            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDto() })
            } else {
                Result.failure(Exception("网络错误: ${e.message}"))
            }
        }
    }

    /**
     * 新增菜品（厨师）
     */
    suspend fun uploadImage(base64: String): Result<String> {
        return try {
            val response = api.uploadImage(ImageUploadRequest(base64))
            if (response.isSuccessful && response.body()?.code == 0) {
                Result.success(response.body()!!.data!!.url)
            } else {
                Result.failure(Exception(response.body()?.message ?: "上传失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    suspend fun createDish(
        name: String,
        price: Double,
        image: String,
        description: String
    ): Result<DishDto> {
        return try {
            val response = api.createDish(CreateDishRequest(name, price, image, description))
            if (response.isSuccessful && response.body()?.code == 0) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.body()?.message ?: "新增失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /**
     * 编辑菜品（厨师）
     */
    suspend fun updateDish(
        id: String,
        name: String,
        price: Double,
        image: String,
        description: String,
        available: Boolean
    ): Result<DishDto> {
        return try {
            val response = api.updateDish(id, UpdateDishRequest(name, price, image, description, available))
            if (response.isSuccessful && response.body()?.code == 0) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.body()?.message ?: "更新失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /**
     * 上架/下架切换
     */
    suspend fun toggleDish(id: String): Result<DishDto> {
        return try {
            val response = api.toggleDish(id)
            if (response.isSuccessful && response.body()?.code == 0) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.body()?.message ?: "操作失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }
}

// ── 扩展函数：DTO ↔ Entity ──

private fun DishDto.toCachedEntity() = CachedDish(
    id = id,
    name = name,
    price = price,
    image = image,
    description = description,
    available = available
)

private fun CachedDish.toDto() = DishDto(
    id = id,
    name = name,
    price = price,
    image = image,
    description = description,
    available = available
)
