package com.example.ordersystem.ui.chef

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.ordersystem.data.remote.WebSocketClient
import com.example.ordersystem.data.remote.dto.OrderDto
import com.example.ordersystem.databinding.ActivityChefMainBinding
import com.example.ordersystem.ui.auth.LoginActivity
import com.example.ordersystem.viewmodel.AuthViewModel
import com.example.ordersystem.viewmodel.ChefDishViewModel
import com.example.ordersystem.viewmodel.ChefOrderViewModel
import com.google.gson.Gson
import com.google.gson.JsonObject

/**
 * 厨师主界面 — 底部导航：菜品管理 | 订单管理 | 实时通知
 */
class ChefMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChefMainBinding
    lateinit var dishViewModel: ChefDishViewModel
    lateinit var orderViewModel: ChefOrderViewModel
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChefMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dishViewModel = ViewModelProvider(this)[ChefDishViewModel::class.java]
        orderViewModel = ViewModelProvider(this)[ChefOrderViewModel::class.java]
        authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        // 默认显示订单管理（最重要）
        if (savedInstanceState == null) {
            loadFragment(OrderManageFragment())
        }

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                binding.bottomNav.menu.getItem(0).itemId -> loadFragment(DishManageFragment())
                binding.bottomNav.menu.getItem(1).itemId -> loadFragment(OrderManageFragment())
            }
            true
        }

        // 退出登录
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == com.example.ordersystem.R.id.action_logout) {
                WebSocketClient.getInstance().disconnect()
                com.example.ordersystem.service.WebSocketService.stop(this)
                authViewModel.logout()
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                true
            } else false
        }

        // ═══════════════ WebSocket 实时通知 ═══════════════
        setupWebSocket()
        try { com.example.ordersystem.service.WebSocketService.start(this) } catch (_: Exception) {}

        // 监听新订单弹窗
        orderViewModel.newOrder.observe(this) { order ->
            if (order != null) {
                showNewOrderDialog(order)
            }
        }
    }

    /**
     * 连接 WebSocket 接收实时订单
     */
    private fun setupWebSocket() {
        val token = authViewModel.getToken() ?: return
        val wsClient = WebSocketClient.getInstance()

        wsClient.onConnected = {
            runOnUiThread {
                orderViewModel.loadOrders()
                Toast.makeText(this, "实时通知已连接", Toast.LENGTH_SHORT).show()
            }
        }

        wsClient.onNewOrder = { orderJson ->
            runOnUiThread {
                try {
                    val json = Gson().fromJson(orderJson, JsonObject::class.java)
                    val orderObj = json.getAsJsonObject("order")
                    val order = Gson().fromJson(orderObj, OrderDto::class.java)
                    orderViewModel.onNewOrderReceived(order)
                    val items = order.items.joinToString("、") { "${it.name}×${it.quantity}" }
                    com.example.ordersystem.util.NotificationHelper.notifyNewOrder(
                        applicationContext, order.id, items, order.totalPrice, order.note
                    )
                } catch (e: Exception) {
                    // 解析失败时直接刷新列表
                    orderViewModel.loadOrders()
                }
            }
        }

        wsClient.onError = { msg ->
            runOnUiThread {
                Toast.makeText(this, "通知连接异常: $msg", Toast.LENGTH_SHORT).show()
            }
        }

        wsClient.connect(token)
    }

    /**
     * 新订单弹窗提示
     */
    private fun showNewOrderDialog(order: OrderDto) {
        val items = order.items.joinToString("\n") { "  ${it.name} ×${it.quantity} — ¥${it.price}" }
        AlertDialog.Builder(this)
            .setTitle("新订单 #${order.id}")
            .setMessage("菜品:\n$items\n\n合计: ¥${order.totalPrice}")
            .setPositiveButton("知道了") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }

    override fun onDestroy() {
        super.onDestroy()
        // 登出时已手动断开，这里不重复操作
    }
}
