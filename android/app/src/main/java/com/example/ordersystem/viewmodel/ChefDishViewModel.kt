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
 * 厨师菜品管理 ViewModel
 */
class ChefDishViewModel(application: Application) : AndroidViewModel(application) {

    private val dishDao = AppDatabase.getInstance(application).dishDao()
    private val repository = DishRepository(dishDao)

    private val _dishes = MutableLiveData<List<DishDto>>()
    val dishes: LiveData<List<DishDto>> = _dishes

    private val _operationResult = MutableLiveData<Result<String>>()
    val operationResult: LiveData<Result<String>> = _operationResult

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    /** 加载所有菜品（含下架） */
    fun loadAllDishes() {
        viewModelScope.launch {
            _loading.value = true
            val result = repository.getDishes(all = true)
            result.fold(
                onSuccess = { _dishes.value = it },
                onFailure = { _operationResult.value = Result.failure(it) }
            )
            _loading.value = false
        }
    }

    /** 新增菜品 */
    fun createDish(name: String, price: Double, image: String, description: String) {
        viewModelScope.launch {
            _loading.value = true
            val result = repository.createDish(name, price, image, description)
            result.fold(
                onSuccess = {
                    _operationResult.value = Result.success("菜品「$name」上架成功")
                    loadAllDishes()   // 刷新列表
                },
                onFailure = { _operationResult.value = Result.failure(it) }
            )
            _loading.value = false
        }
    }

    /** 编辑菜品 */
    fun updateDish(id: String, name: String, price: Double, image: String, description: String, available: Boolean) {
        viewModelScope.launch {
            _loading.value = true
            val result = repository.updateDish(id, name, price, image, description, available)
            result.fold(
                onSuccess = {
                    _operationResult.value = Result.success("菜品更新成功")
                    loadAllDishes()
                },
                onFailure = { _operationResult.value = Result.failure(it) }
            )
            _loading.value = false
        }
    }

    /** 上架/下架切换 */
    fun toggleDish(id: String) {
        viewModelScope.launch {
            val result = repository.toggleDish(id)
            result.fold(
                onSuccess = {
                    _operationResult.value = Result.success(if (it.available) "已上架" else "已下架")
                    loadAllDishes()
                },
                onFailure = { _operationResult.value = Result.failure(it) }
            )
        }
    }
}
