package com.example.ordersystem.ui.customer

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.databinding.FragmentOrderStatusBinding

/**
 * 订单状态 Fragment — 顾客查看自己的历史订单
 */
class OrderStatusFragment : Fragment() {

    private var _binding: FragmentOrderStatusBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val orderVM = (requireActivity() as CustomerMainActivity).orderViewModel

        val adapter = OrderAdapter()
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener { orderVM.loadOrders() }

        orderVM.orders.observe(viewLifecycleOwner) { orders ->
            adapter.submitList(orders)
            binding.swipeRefresh.isRefreshing = false
            binding.tvNoOrders.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        }

        orderVM.error.observe(viewLifecycleOwner) { error ->
            error?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        }

        orderVM.loadOrders()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── 订单 Adapter ──
class OrderAdapter : androidx.recyclerview.widget.RecyclerView.Adapter<OrderAdapter.VH>() {

    private var items = listOf<com.example.ordersystem.data.remote.dto.OrderDto>()

    fun submitList(list: List<com.example.ordersystem.data.remote.dto.OrderDto>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val tvOrderId: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvOrderId)
        val tvStatus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvOrderStatus)
        val tvItems: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvOrderItems)
        val tvTotal: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvOrderTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.ordersystem.R.layout.item_order, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val order = items[position]
        holder.tvOrderId.text = "订单 #${order.id}"
        holder.tvStatus.text = if (order.status == "pending") "待处理" else "已完成"
        holder.tvStatus.setTextColor(
            if (order.status == "pending") Color.parseColor("#FF6B35") else Color.parseColor("#2E7D32")
        )
        holder.tvItems.text = order.items.joinToString(", ") { "${it.name}×${it.quantity}" }
        holder.tvTotal.text = "¥${order.totalPrice}"
    }

    override fun getItemCount() = items.size
}
