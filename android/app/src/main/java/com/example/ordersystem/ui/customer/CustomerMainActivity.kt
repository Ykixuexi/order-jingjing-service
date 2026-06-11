package com.example.ordersystem.ui.customer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.ordersystem.data.remote.ServerConfig
import com.example.ordersystem.data.remote.WebSocketClient
import com.example.ordersystem.data.remote.dto.OrderDto
import com.example.ordersystem.databinding.ActivityCustomerMainBinding
import com.example.ordersystem.ui.auth.LoginActivity
import com.example.ordersystem.viewmodel.AuthViewModel
import com.example.ordersystem.viewmodel.CartViewModel
import com.example.ordersystem.viewmodel.MenuViewModel
import com.example.ordersystem.viewmodel.OrderViewModel
import com.google.gson.Gson
import com.google.gson.JsonObject

class CustomerMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerMainBinding
    lateinit var menuViewModel: MenuViewModel
    lateinit var cartViewModel: CartViewModel
    lateinit var orderViewModel: OrderViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        menuViewModel = ViewModelProvider(this)[MenuViewModel::class.java]
        cartViewModel = ViewModelProvider(this)[CartViewModel::class.java]
        orderViewModel = ViewModelProvider(this)[OrderViewModel::class.java]

        if (savedInstanceState == null) loadFragment(MenuFragment())

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                binding.bottomNav.menu.getItem(0).itemId -> loadFragment(MenuFragment())
                binding.bottomNav.menu.getItem(1).itemId -> loadFragment(CartFragment())
                binding.bottomNav.menu.getItem(2).itemId -> loadFragment(OrderStatusFragment())
            }
            true
        }

        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == com.example.ordersystem.R.id.action_logout) {
                WebSocketClient.getInstance().disconnect()
                com.example.ordersystem.service.WebSocketService.stop(this)
                ViewModelProvider(this)[AuthViewModel::class.java].logout()
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish(); true
            } else false
        }

        setupCustomerWebSocket()
        try { com.example.ordersystem.service.WebSocketService.start(this) } catch (_: Exception) {}
    }

    private fun setupCustomerWebSocket() {
        val authVM = ViewModelProvider(this)[AuthViewModel::class.java]
        val token = authVM.getToken() ?: return
        val ws = WebSocketClient.getInstance()

        ws.onNewOrder = { json ->
            runOnUiThread {
                try {
                    val obj = Gson().fromJson(json, JsonObject::class.java)
                    val type = obj.get("type")?.asString
                    if (type == "order_updated") {
                        val order = Gson().fromJson(obj.getAsJsonObject("order"), OrderDto::class.java)
                        if (order.status == "completed") {
                            com.example.ordersystem.util.NotificationHelper.notifyOrderCompleted(this, order.id)
                            AlertDialog.Builder(this)
                                .setTitle("订单已完成")
                                .setMessage("订单 #${order.id} 已制作完成，请取餐")
                                .setPositiveButton("好的") { d, _ -> d.dismiss() }
                                .show()
                        }
                        orderViewModel.loadOrders()
                    }
                } catch (_: Exception) {}
            }
        }

        ws.connect(token)
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }

    override fun onDestroy() {
        super.onDestroy()
        // 只有真正退出时才断开（按返回键退出），切后台不断
    }
}
