package com.example.ordersystem.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.ordersystem.data.remote.dto.AuthData
import com.example.ordersystem.data.repository.AuthRepository
import kotlinx.coroutines.launch

/**
 * 认证 ViewModel — 登录 / 注册
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)

    // ── 登录状态 ──
    private val _loginResult = MutableLiveData<Result<AuthData>>()
    val loginResult: LiveData<Result<AuthData>> = _loginResult

    // ── 注册状态 ──
    private val _registerResult = MutableLiveData<Result<AuthData>>()
    val registerResult: LiveData<Result<AuthData>> = _registerResult

    // ── 加载状态 ──
    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    /**
     * 登录
     */
    fun login(username: String, password: String) {
        viewModelScope.launch {
            _loading.value = true
            _loginResult.value = repository.login(username, password)
            _loading.value = false
        }
    }

    /**
     * 注册
     */
    fun register(username: String, password: String, role: String) {
        viewModelScope.launch {
            _loading.value = true
            _registerResult.value = repository.register(username, password, role)
            _loading.value = false
        }
    }

    /** 检查是否已登录 */
    fun isLoggedIn(): Boolean = repository.isLoggedIn()

    /** 获取已保存角色 */
    fun getSavedRole(): String? = repository.getRole()

    /** 获取 token */
    fun getToken(): String? = repository.getToken()

    /** 恢复 token 到 Retrofit */
    fun restoreToken() = repository.restoreToken()

    /** 退出 */
    fun logout() = repository.logout()
}
