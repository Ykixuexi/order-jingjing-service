package com.example.ordersystem.ui.customer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.ordersystem.databinding.ActivityCustomerMainBinding
import com.example.ordersystem.ui.auth.LoginActivity
import com.example.ordersystem.viewmodel.AuthViewModel
import com.example.ordersystem.viewmodel.CartViewModel
import com.example.ordersystem.viewmodel.MenuViewModel
import com.example.ordersystem.viewmodel.OrderViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * 顾客主界面 — 底部导航：菜单 | 购物车 | 我的订单
 */
class CustomerMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerMainBinding
    lateinit var menuViewModel: MenuViewModel
    lateinit var cartViewModel: CartViewModel
    lateinit var orderViewModel: OrderViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 共享 ViewModel
        menuViewModel = ViewModelProvider(this)[MenuViewModel::class.java]
        cartViewModel = ViewModelProvider(this)[CartViewModel::class.java]
        orderViewModel = ViewModelProvider(this)[OrderViewModel::class.java]

        // 默认显示菜单页
        if (savedInstanceState == null) {
            loadFragment(MenuFragment())
        }

        // 底部导航
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                binding.bottomNav.menu.getItem(0).itemId -> loadFragment(MenuFragment())
                binding.bottomNav.menu.getItem(1).itemId -> loadFragment(CartFragment())
                binding.bottomNav.menu.getItem(2).itemId -> loadFragment(OrderStatusFragment())
            }
            true
        }

        // 退出登录
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == com.example.ordersystem.R.id.action_logout) {
                val authVM = ViewModelProvider(this)[AuthViewModel::class.java]
                authVM.logout()
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                true
            } else false
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }
}
