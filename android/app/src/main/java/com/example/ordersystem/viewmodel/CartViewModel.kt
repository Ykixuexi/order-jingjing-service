package com.example.ordersystem.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.ordersystem.data.remote.dto.DishDto

/**
 * 购物车 ViewModel — 纯本地状态管理（不涉及网络）
 */
class CartViewModel : ViewModel() {

    // key=dishId, value=quantity
    private val _cartItems = MutableLiveData<Map<String, Pair<DishDto, Int>>>()
    val cartItems: LiveData<Map<String, Pair<DishDto, Int>>> = _cartItems

    private val cartMap = mutableMapOf<String, Pair<DishDto, Int>>()

    /**
     * 添加菜品到购物车
     */
    fun addToCart(dish: DishDto, quantity: Int = 1) {
        val existing = cartMap[dish.id]
        if (existing != null) {
            cartMap[dish.id] = dish to (existing.second + quantity)
        } else {
            cartMap[dish.id] = dish to quantity
        }
        _cartItems.value = cartMap.toMap()
    }

    /**
     * 从购物车移除
     */
    fun removeFromCart(dishId: String) {
        cartMap.remove(dishId)
        _cartItems.value = cartMap.toMap()
    }

    /**
     * 更新数量
     */
    fun updateQuantity(dishId: String, quantity: Int) {
        val item = cartMap[dishId] ?: return
        if (quantity <= 0) {
            removeFromCart(dishId)
        } else {
            cartMap[dishId] = item.first to quantity
            _cartItems.value = cartMap.toMap()
        }
    }

    /**
     * 计算总价
     */
    fun getTotalPrice(): Double {
        return cartMap.values.sumOf { (dish, qty) -> dish.price * qty }
    }

    /**
     * 购物车商品数量
     */
    fun getItemCount(): Int {
        return cartMap.values.sumOf { it.second }
    }

    /**
     * 清空购物车
     */
    fun clear() {
        cartMap.clear()
        _cartItems.value = emptyMap()
    }

    /**
     * 获取用于下单的数据
     */
    fun getOrderItems(): List<Pair<String, Int>> {
        return cartMap.map { (id, pair) -> id to pair.second }
    }

    /**
     * 购物车是否为空
     */
    fun isEmpty(): Boolean = cartMap.isEmpty()
}
