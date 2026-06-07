package com.example.ordersystem.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.ordersystem.data.local.AppDatabase
import com.example.ordersystem.data.remote.dto.OrderDto
import com.example.ordersystem.data.repository.OrderRepository
import kotlinx.coroutines.launch

/**
 * 订单 ViewModel — 顾客下单 + 查看订单
 */
class OrderViewModel(application: Application) : AndroidViewModel(application) {

    private val orderDao = AppDatabase.getInstance(application).orderDao()
    private val repository = OrderRepository(orderDao)

    private val _orders = MutableLiveData<List<OrderDto>>()
    val orders: LiveData<List<OrderDto>> = _orders

    private val _createResult = MutableLiveData<Result<OrderDto>>()
    val createResult: LiveData<Result<OrderDto>> = _createResult

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    /**
     * 下单
     */
    fun createOrder(items: List<Pair<String, Int>>) {
        viewModelScope.launch {
            _loading.value = true
            _createResult.value = repository.createOrder(items)
            _loading.value = false
        }
    }

    /**
     * 加载订单列表
     */
    fun loadOrders() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            val result = repository.getOrders()
            result.fold(
                onSuccess = { _orders.value = it },
                onFailure = { _error.value = it.message }
            )
            _loading.value = false
        }
    }
}
