package com.example.ordersystem.ui.auth

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.ordersystem.data.remote.RetrofitClient
import com.example.ordersystem.data.remote.ServerConfig
import com.example.ordersystem.databinding.ActivityServerConfigBinding
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL

/**
 * 服务器配置页 — 首次启动 或 登录页「服务器设置」入口
 */
class ServerConfigActivity : AppCompatActivity() {

    private lateinit var binding: ActivityServerConfigBinding
    private var testJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityServerConfigBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 如果之前配置过，预填当前地址
        if (ServerConfig.isConfigured()) {
            binding.etServerUrl.setText(ServerConfig.getBaseUrl().trimEnd('/'))
        }

        // 测试连接
        binding.btnTestConnection.setOnClickListener {
            val url = binding.etServerUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "请输入服务器地址", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            testConnection(url)
        }

        // 保存并使用
        binding.btnSave.setOnClickListener {
            val url = binding.etServerUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "请输入服务器地址", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            ServerConfig.save(this, url)
            RetrofitClient.rebuild()

            Toast.makeText(this, "✅ 服务器地址已保存", Toast.LENGTH_SHORT).show()

            // 返回来源页
            val fromSettings = intent.getBooleanExtra("from_settings", false)
            if (fromSettings) {
                finish()  // 返回登录页
            } else {
                // 首次配置 → 跳转登录页
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
    }

    /**
     * 测试服务器连接 — 请求 /api/health
     */
    private fun testConnection(inputUrl: String) {
        testJob?.cancel()
        binding.tvStatus.text = "⏳ 正在测试连接..."
        binding.tvStatus.setTextColor(Color.GRAY)
        binding.btnTestConnection.isEnabled = false

        testJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                var url = inputUrl.trim()
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "http://$url"
                }
                url = url.trimEnd('/') + "/api/health"

                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.requestMethod = "GET"

                val code = connection.responseCode
                val body = connection.inputStream.bufferedReader().readText()

                withContext(Dispatchers.Main) {
                    if (code == 200 && body.contains("\"code\":0")) {
                        binding.tvStatus.text = "✅ 连接成功！服务器运行正常"
                        binding.tvStatus.setTextColor(Color.parseColor("#4CAF50"))
                    } else {
                        binding.tvStatus.text = "⚠️ 服务器返回异常 (HTTP $code)"
                        binding.tvStatus.setTextColor(Color.parseColor("#FF9800"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "❌ 连接失败: ${e.message}"
                    binding.tvStatus.setTextColor(Color.RED)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    binding.btnTestConnection.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        testJob?.cancel()
    }
}
