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
 * 厨师订单管理 ViewModel — 查看所有订单 + 修改状态
 */
class ChefOrderViewModel(application: Application) : AndroidViewModel(application) {

    private val orderDao = AppDatabase.getInstance(application).orderDao()
    private val repository = OrderRepository(orderDao)

    private val _orders = MutableLiveData<List<OrderDto>>()
    val orders: LiveData<List<OrderDto>> = _orders

    private val _newOrder = MutableLiveData<OrderDto>()      // WebSocket 推送的新订单
    val newOrder: LiveData<OrderDto> = _newOrder

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    /** 加载全部订单 */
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

    /** 更新订单状态 */
    fun updateStatus(orderId: Int, status: String) {
        viewModelScope.launch {
            val result = repository.updateStatus(orderId, status)
            result.fold(
                onSuccess = {
                    _orders.value = _orders.value?.map {
                        if (it.id == orderId) it.copy(status = status) else it
                    }
                },
                onFailure = { _error.value = it.message }
            )
        }
    }

    /** WebSocket 收到新订单时调用（通知 UI 弹窗/刷新） */
    fun onNewOrderReceived(order: OrderDto) {
        _newOrder.value = order
        // 同时刷新列表
        loadOrders()
    }
}
