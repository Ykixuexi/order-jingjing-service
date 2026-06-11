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

class OrderViewModel(application: Application) : AndroidViewModel(application) {

    private val orderDao = AppDatabase.getInstance(application).orderDao()
    private val repository = OrderRepository(orderDao)

    private val _orders = MutableLiveData<List<OrderDto>>()
    val orders: LiveData<List<OrderDto>> = _orders

    private val _createResult = MutableLiveData<OneTimeEvent<OrderDto?>>()
    val createResult: LiveData<OneTimeEvent<OrderDto?>> = _createResult

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun createOrder(items: List<Pair<String, Int>>, note: String = "") {
        viewModelScope.launch {
            _loading.value = true
            val result = repository.createOrder(items, note)
            result.fold(
                onSuccess = { _createResult.value = OneTimeEvent(it) },
                onFailure = { _error.value = it.message; _createResult.value = OneTimeEvent(null) }
            )
            _loading.value = false
        }
    }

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

class OneTimeEvent<T>(private val value: T) {
    private var consumed = false
    fun consume(): T? {
        if (consumed) return null
        consumed = true
        return value
    }
}
