package com.example.ordersystem.ui.customer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.data.remote.dto.DishDto
import com.example.ordersystem.databinding.FragmentMenuBinding
import com.example.ordersystem.viewmodel.MenuViewModel
import com.example.ordersystem.viewmodel.CartViewModel

/**
 * 菜单 Fragment — 顾客浏览菜品、添加到购物车
 */
class MenuFragment : Fragment() {

    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!

    private lateinit var menuViewModel: MenuViewModel
    private lateinit var cartViewModel: CartViewModel
    private lateinit var adapter: DishAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val activity = requireActivity() as CustomerMainActivity
        menuViewModel = activity.menuViewModel
        cartViewModel = activity.cartViewModel

        // RecyclerView
        adapter = DishAdapter(
            onAddClick = { dish ->
                cartViewModel.addToCart(dish)
                Toast.makeText(requireContext(), "已加入购物车", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvDishes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDishes.adapter = adapter

        // 下拉刷新
        binding.swipeRefresh.setOnRefreshListener {
            menuViewModel.loadDishes()
        }

        // 观察数据
        menuViewModel.dishes.observe(viewLifecycleOwner) { dishes ->
            adapter.submitList(dishes)
            binding.swipeRefresh.isRefreshing = false
        }

        menuViewModel.loading.observe(viewLifecycleOwner) { loading ->
            if (!loading) binding.swipeRefresh.isRefreshing = false
        }

        menuViewModel.error.observe(viewLifecycleOwner) { error ->
            error?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        }

        // 初始加载
        menuViewModel.loadDishes()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── 简单的 Adapter ──
class DishAdapter(
    private val onAddClick: (DishDto) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<DishAdapter.VH>() {

    private var items = listOf<DishDto>()

    fun submitList(list: List<DishDto>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val ivImage: android.widget.ImageView = view.findViewById(com.example.ordersystem.R.id.ivDishImage)
        val tvName: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvDishName)
        val tvPrice: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvDishPrice)
        val tvDesc: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvDishDesc)
        val btnAdd: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnAddToCart)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.ordersystem.R.layout.item_dish, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val dish = items[position]
        holder.tvName.text = dish.name
        holder.tvPrice.text = "¥${dish.price}"
        holder.tvDesc.text = dish.description
        holder.btnAdd.setOnClickListener { onAddClick(dish) }
        if (dish.image.isNotEmpty()) {
            com.bumptech.glide.Glide.with(holder.ivImage.context)
                .load(com.example.ordersystem.data.remote.ServerConfig.getBaseUrl().trimEnd('/') + dish.image)
                .placeholder(com.example.ordersystem.R.drawable.dish_placeholder)
                .into(holder.ivImage)
        }
    }

    override fun getItemCount() = items.size
}
