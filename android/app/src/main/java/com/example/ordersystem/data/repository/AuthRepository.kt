package com.example.ordersystem.data.repository

import android.content.Context
import com.example.ordersystem.data.remote.RetrofitClient
import com.example.ordersystem.data.remote.dto.AuthData
import com.example.ordersystem.data.remote.dto.LoginRequest
import com.example.ordersystem.data.remote.dto.RegisterRequest

/**
 * 认证仓库 — 处理登录/注册 + Token 管理
 */
class AuthRepository(private val context: Context) {

    private val api = RetrofitClient.apiService
    private val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    /**
     * 登录
     */
    suspend fun login(username: String, password: String): Result<AuthData> {
        return try {
            val response = api.login(LoginRequest(username, password))
            if (response.isSuccessful && response.body()?.code == 0) {
                val data = response.body()!!.data!!
                saveAuth(data)
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "登录失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /**
     * 注册
     */
    suspend fun register(username: String, password: String, role: String): Result<AuthData> {
        return try {
            val response = api.register(RegisterRequest(username, password, role))
            if (response.isSuccessful && response.body()?.code == 0) {
                val data = response.body()!!.data!!
                saveAuth(data)
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "注册失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /**
     * 保存登录状态到 SharedPreferences
     */
    private fun saveAuth(data: AuthData) {
        prefs.edit().apply {
            putString("token", data.token)
            putInt("user_id", data.user.id)
            putString("username", data.user.username)
            putString("role", data.user.role)
            apply()
        }
        // 同步更新 Retrofit 的全局 token
        RetrofitClient.authToken = data.token
    }

    /**
     * 检查是否已登录
     */
    fun isLoggedIn(): Boolean {
        return prefs.getString("token", null) != null
    }

    /**
     * 获取已保存的 token
     */
    fun getToken(): String? {
        return prefs.getString("token", null)
    }

    /**
     * 获取已保存的角色
     */
    fun getRole(): String? {
        return prefs.getString("role", null)
    }

    /**
     * 获取已保存的用户 ID
     */
    fun getUserId(): Int {
        return prefs.getInt("user_id", -1)
    }

    /**
     * 获取已保存的用户名
     */
    fun getUsername(): String? {
        return prefs.getString("username", null)
    }

    /**
     * 退出登录
     */
    fun logout() {
        prefs.edit().clear().apply()
        RetrofitClient.authToken = null
    }

    /**
     * 恢复 token（App 启动时调用）
     */
    fun restoreToken() {
        RetrofitClient.authToken = getToken()
    }
}
