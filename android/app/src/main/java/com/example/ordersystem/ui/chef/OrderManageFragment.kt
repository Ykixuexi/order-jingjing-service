package com.example.ordersystem.ui.chef

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.data.remote.dto.OrderDto
import com.example.ordersystem.databinding.FragmentOrderManageBinding
import com.example.ordersystem.viewmodel.ChefOrderViewModel

/**
 * 订单管理 Fragment — 厨师查看全部订单 + 修改状态
 */
class OrderManageFragment : Fragment() {

    private var _binding: FragmentOrderManageBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ChefOrderViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderManageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = (requireActivity() as ChefMainActivity).orderViewModel

        val adapter = ChefOrderAdapter(
            onComplete = { order -> viewModel.updateStatus(order.id, "completed") },
            onReset = { order -> viewModel.updateStatus(order.id, "pending") }
        )
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadOrders()
        }

        viewModel.orders.observe(viewLifecycleOwner) { orders ->
            adapter.submitList(orders)
            binding.swipeRefresh.isRefreshing = false
            binding.tvNoOrders.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE

            // 统计待处理数量
            val pendingCount = orders.count { it.status == "pending" }
            binding.tvPendingCount.text = "待处理: $pendingCount 单"
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            error?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        }

        viewModel.loadOrders()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── 厨师订单 Adapter ──
class ChefOrderAdapter(
    private val onComplete: (OrderDto) -> Unit,
    private val onReset: (OrderDto) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<ChefOrderAdapter.VH>() {

    private var items = listOf<OrderDto>()

    fun submitList(list: List<OrderDto>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val tvOrderId: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefOrderId)
        val tvStatus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefOrderStatus)
        val tvItems: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefOrderItems)
        val tvNote: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefOrderNote)
        val tvTotal: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefOrderTotal)
        val btnComplete: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnCompleteOrder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.ordersystem.R.layout.item_chef_order, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val order = items[position]
        holder.tvOrderId.text = "订单 #${order.id}"
        holder.tvStatus.text = if (order.status == "pending") "待处理" else "已完成"
        holder.tvStatus.setTextColor(
            if (order.status == "pending") Color.parseColor("#FF6B35") else Color.parseColor("#4CAF50")
        )
        holder.tvItems.text = order.items.joinToString("\n") { "  ${it.name} ×${it.quantity}" }
        holder.tvTotal.text = "¥${order.totalPrice}"
        if (order.note.isNotEmpty()) {
            holder.tvNote.text = "备注: ${order.note}"
            holder.tvNote.visibility = View.VISIBLE
        } else {
            holder.tvNote.visibility = View.GONE
        }

        holder.btnComplete.visibility = if (order.status == "pending") View.VISIBLE else View.GONE
        holder.btnComplete.setOnClickListener { onComplete(order) }
    }

    override fun getItemCount() = items.size
}
