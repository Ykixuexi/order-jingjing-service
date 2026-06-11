package com.example.ordersystem.ui.customer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.databinding.FragmentCartBinding

/**
 * 购物车 Fragment — 查看购物车、修改数量、提交订单
 */
class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val activity = requireActivity() as CustomerMainActivity
        val cartVM = activity.cartViewModel
        val orderVM = activity.orderViewModel

        val adapter = CartAdapter(
            onRemove = { dishId -> cartVM.removeFromCart(dishId) },
            onQtyChange = { dishId, qty -> cartVM.updateQuantity(dishId, qty) }
        )
        binding.rvCart.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCart.adapter = adapter

        // 观察购物车变化
        cartVM.cartItems.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items.values.toList())
            binding.tvTotalPrice.text = "合计: ¥${String.format("%.2f", cartVM.getTotalPrice())}"
            binding.btnSubmit.isEnabled = items.isNotEmpty()
            binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        // 提交订单
        binding.btnSubmit.setOnClickListener {
            if (cartVM.isEmpty()) {
                Toast.makeText(requireContext(), "购物车为空", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val items = cartVM.getOrderItems()
            val note = binding.etNote.text?.toString()?.trim() ?: ""
            orderVM.createOrder(items, note)
        }

        // 观察下单结果（一次性事件，不会重复触发）
        orderVM.createResult.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { orderOrNull ->
                orderOrNull?.let {
                    Toast.makeText(requireContext(), "下单成功", Toast.LENGTH_SHORT).show()
                    cartVM.clear()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── 购物车 Adapter ──
class CartAdapter(
    private val onRemove: (String) -> Unit,
    private val onQtyChange: (String, Int) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<CartAdapter.VH>() {

    private var items = listOf<Pair<com.example.ordersystem.data.remote.dto.DishDto, Int>>()

    fun submitList(list: List<Pair<com.example.ordersystem.data.remote.dto.DishDto, Int>>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val tvName: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvCartDishName)
        val tvPrice: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvCartDishPrice)
        val tvQty: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvCartQty)
        val btnMinus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnMinus)
        val btnPlus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnPlus)
        val btnRemove: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.ordersystem.R.layout.item_cart, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val (dish, qty) = items[position]
        holder.tvName.text = dish.name
        holder.tvPrice.text = "¥${dish.price}"
        holder.tvQty.text = qty.toString()
        holder.btnMinus.setOnClickListener { onQtyChange(dish.id, qty - 1) }
        holder.btnPlus.setOnClickListener { onQtyChange(dish.id, qty + 1) }
        holder.btnRemove.setOnClickListener { onRemove(dish.id) }
    }

    override fun getItemCount() = items.size
}
