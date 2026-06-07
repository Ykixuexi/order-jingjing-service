package com.example.ordersystem.ui.chef

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.data.remote.dto.DishDto
import com.example.ordersystem.databinding.FragmentDishManageBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.widget.EditText
import android.widget.LinearLayout

/**
 * 菜品管理 Fragment — 厨师新增/编辑/上下架菜品
 */
class DishManageFragment : Fragment() {

    private var _binding: FragmentDishManageBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ChefDishViewModel
    private lateinit var adapter: ChefDishAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDishManageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = (requireActivity() as ChefMainActivity).dishViewModel

        adapter = ChefDishAdapter(
            onToggle = { dish -> viewModel.toggleDish(dish.id) },
            onEdit = { dish -> showEditDialog(dish) }
        )
        binding.rvDishes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDishes.adapter = adapter

        // 新增按钮
        binding.fabAddDish.setOnClickListener {
            showAddDialog()
        }

        // 下拉刷新
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadAllDishes()
        }

        // 观察数据
        viewModel.dishes.observe(viewLifecycleOwner) { dishes ->
            adapter.submitList(dishes)
            binding.swipeRefresh.isRefreshing = false
        }

        viewModel.operationResult.observe(viewLifecycleOwner) { result ->
            result.onSuccess { msg ->
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            }.onFailure { e ->
                Toast.makeText(requireContext(), e.message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.loadAllDishes()
    }

    /** 新增菜品对话框 */
    private fun showAddDialog() {
        showDishFormDialog(null)
    }

    /** 编辑菜品对话框 */
    private fun showEditDialog(dish: DishDto) {
        showDishFormDialog(dish)
    }

    private fun showDishFormDialog(dish: DishDto?) {
        val isEdit = dish != null

        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val etName = EditText(requireContext()).apply {
            hint = "菜品名"
            setText(dish?.name ?: "")
        }
        val etPrice = EditText(requireContext()).apply {
            hint = "价格"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(dish?.price?.toString() ?: "")
        }
        val etImage = EditText(requireContext()).apply {
            hint = "图片 URL（可选）"
            setText(dish?.image ?: "")
        }
        val etDesc = EditText(requireContext()).apply {
            hint = "简介（可选）"
            setText(dish?.description ?: "")
        }

        layout.addView(etName)
        layout.addView(etPrice)
        layout.addView(etImage)
        layout.addView(etDesc)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (isEdit) "编辑菜品" else "新增菜品")
            .setView(layout)
            .setPositiveButton("保存") { _, _ ->
                val name = etName.text.toString().trim()
                val priceStr = etPrice.text.toString().trim()
                val image = etImage.text.toString().trim()
                val desc = etDesc.text.toString().trim()

                if (name.isEmpty() || priceStr.isEmpty()) {
                    Toast.makeText(requireContext(), "菜品名和价格不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val price = priceStr.toDoubleOrNull() ?: return@setPositiveButton

                if (isEdit) {
                    viewModel.updateDish(dish!!.id, name, price, image, desc, dish.available)
                } else {
                    viewModel.createDish(name, price, image, desc)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── 厨师菜品 Adapter ──
class ChefDishAdapter(
    private val onToggle: (DishDto) -> Unit,
    private val onEdit: (DishDto) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<ChefDishAdapter.VH>() {

    private var items = listOf<DishDto>()

    fun submitList(list: List<DishDto>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val tvName: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishName)
        val tvPrice: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishPrice)
        val tvStatus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishStatus)
        val btnToggle: android.widget.Button = view.findViewById(com.example.ordersystem.R.id.btnToggleDish)
        val btnEdit: android.widget.Button = view.findViewById(com.example.ordersystem.R.id.btnEditDish)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.ordersystem.R.layout.item_chef_dish, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val dish = items[position]
        holder.tvName.text = dish.name
        holder.tvPrice.text = "¥${dish.price}"
        holder.tvStatus.text = if (dish.available) "✅ 上架中" else "❌ 已下架"
        holder.btnToggle.text = if (dish.available) "下架" else "上架"
        holder.btnToggle.setOnClickListener { onToggle(dish) }
        holder.btnEdit.setOnClickListener { onEdit(dish) }
    }

    override fun getItemCount() = items.size
}
