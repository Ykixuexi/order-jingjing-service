package com.example.ordersystem

import android.app.Application
import com.example.ordersystem.data.remote.ServerConfig
import com.example.ordersystem.data.repository.AuthRepository
import com.example.ordersystem.util.NotificationHelper

/**
 * Application — App 启动时初始化
 */
class OrderApp : Application() {

    lateinit var authRepository: AuthRepository

    override fun onCreate() {
        super.onCreate()
        // 1. 加载已保存的服务器地址
        ServerConfig.init(this)
        // 2. 初始化认证仓库
        authRepository = AuthRepository(this)
        // 3. 恢复已保存的 token
        authRepository.restoreToken()
        NotificationHelper.init(this)
    }
}
