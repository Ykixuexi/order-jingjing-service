package com.example.ordersystem.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.ordersystem.databinding.ActivityLoginBinding
import com.example.ordersystem.ui.chef.ChefMainActivity
import com.example.ordersystem.ui.customer.CustomerMainActivity
import com.example.ordersystem.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

/**
 * 登录页面
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        // 登录按钮
        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "请填写用户名和密码", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.login(username, password)
        }

        // 跳转注册
        binding.tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // 服务器设置
        binding.tvServerSettings.setOnClickListener {
            startActivity(Intent(this, ServerConfigActivity::class.java).apply {
                putExtra("from_settings", true)
            })
        }

        // 观察登录结果
        viewModel.loginResult.observe(this) { result ->
            result.onSuccess { data ->
                Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show()
                navigateByRole(data.user.role)
            }.onFailure { e ->
                Toast.makeText(this, e.message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.loading.observe(this) { loading ->
            binding.btnLogin.isEnabled = !loading
        }

        // 如果已登录直接跳转
        lifecycleScope.launch {
            if (viewModel.isLoggedIn()) {
                viewModel.restoreToken()
                viewModel.getSavedRole()?.let { navigateByRole(it) }
            }
        }
    }

    /**
     * 根据角色跳转不同页面
     */
    private fun navigateByRole(role: String) {
        val intent = if (role == "chef") {
            Intent(this, ChefMainActivity::class.java)
        } else {
            Intent(this, CustomerMainActivity::class.java)
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
