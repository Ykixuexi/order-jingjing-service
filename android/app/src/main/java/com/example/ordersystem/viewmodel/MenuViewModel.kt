package com.example.ordersystem.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.ordersystem.data.local.AppDatabase
import com.example.ordersystem.data.remote.dto.DishDto
import com.example.ordersystem.data.repository.DishRepository
import kotlinx.coroutines.launch

/**
 * 菜单 ViewModel — 顾客浏览菜品
 */
class MenuViewModel(application: Application) : AndroidViewModel(application) {

    private val dishDao = AppDatabase.getInstance(application).dishDao()
    private val repository = DishRepository(dishDao)

    private val _dishes = MutableLiveData<List<DishDto>>()
    val dishes: LiveData<List<DishDto>> = _dishes

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    /**
     * 加载菜品列表
     */
    fun loadDishes(all: Boolean = false) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            val result = repository.getDishes(all)
            result.fold(
                onSuccess = { _dishes.value = it },
                onFailure = { _error.value = it.message }
            )
            _loading.value = false
        }
    }
}
