package com.example.ordersystem.ui.auth

import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.ordersystem.databinding.ActivityRegisterBinding
import com.example.ordersystem.viewmodel.AuthViewModel

/**
 * 注册页面 — 顾客 / 厨师 二选一
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        binding.btnRegister.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPwd = binding.etConfirmPassword.text.toString().trim()

            // 验证
            if (username.length < 3) {
                Toast.makeText(this, "用户名至少 3 个字符", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "密码至少 6 位", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != confirmPwd) {
                Toast.makeText(this, "两次密码不一致", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 获取角色选择
            val selectedRoleId = binding.rgRole.checkedRadioButtonId
            val role = if (selectedRoleId == binding.rbChef.id) "chef" else "customer"

            viewModel.register(username, password, role)
        }

        // 观察注册结果
        viewModel.registerResult.observe(this) { result ->
            result.onSuccess {
                Toast.makeText(this, "注册成功！", Toast.LENGTH_SHORT).show()
                finish()  // 返回登录页
            }.onFailure { e ->
                Toast.makeText(this, e.message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.loading.observe(this) { loading ->
            binding.btnRegister.isEnabled = !loading
        }
    }
}
