package com.example.ordersystem

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.ordersystem.data.remote.ServerConfig
import com.example.ordersystem.ui.auth.LoginActivity
import com.example.ordersystem.ui.auth.ServerConfigActivity
import com.example.ordersystem.ui.chef.ChefMainActivity
import com.example.ordersystem.ui.customer.CustomerMainActivity

/**
 * 启动路由 Activity
 *
 * 流程：
 *   未配置服务器 → ServerConfigActivity（首次启动）
 *   未登录 → LoginActivity
 *   已登录 + role=customer → CustomerMainActivity
 *   已登录 + role=chef → ChefMainActivity
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ═══ 第一关：服务器地址是否已配置 ═══
        if (!ServerConfig.isConfigured()) {
            startActivity(Intent(this, ServerConfigActivity::class.java))
            finish()
            return
        }

        val app = application as OrderApp
        val authRepo = app.authRepository

        if (authRepo.isLoggedIn()) {
            // 已登录 → 按角色跳转
            val role = authRepo.getRole()
            val intent = if (role == "chef") {
                Intent(this, ChefMainActivity::class.java)
            } else {
                Intent(this, CustomerMainActivity::class.java)
            }
            startActivity(intent)
        } else {
            // 未登录 → 登录页
            startActivity(Intent(this, LoginActivity::class.java))
        }

        finish()
    }
}
