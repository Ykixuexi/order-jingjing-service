package com.example.ordersystem.ui.chef

import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ordersystem.data.local.AppDatabase
import com.example.ordersystem.data.remote.dto.DishDto
import com.example.ordersystem.data.repository.DishRepository
import com.example.ordersystem.databinding.FragmentDishManageBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.ordersystem.viewmodel.ChefDishViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * 菜品管理 Fragment — 厨师新增/编辑/上下架菜品
 */
class DishManageFragment : Fragment() {

    private var _binding: FragmentDishManageBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ChefDishViewModel
    private lateinit var adapter: ChefDishAdapter

    // 图片选择器
    private var pendingImageBase64: String? = null
    private var pendingImageTv: TextView? = null

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { loadImageAsBase64(it) }
    }

    private fun loadImageAsBase64(uri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                val baos = ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos)
                val bytes = baos.toByteArray()
                val base64 = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                withContext(Dispatchers.Main) {
                    pendingImageBase64 = base64
                    pendingImageTv?.text = "✅ 已选择图片"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "图片加载失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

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
        pendingImageBase64 = dish?.image?.takeIf { it.isNotEmpty() }?.let { "data:image/jpeg;base64,$it" }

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
        val etDesc = EditText(requireContext()).apply {
            hint = "简介（可选）"
            setText(dish?.description ?: "")
        }

        // 图片选择按钮
        val btnPickImage = Button(requireContext()).apply {
            text = "📷 选择图片（可选）"
        }
        val tvImageStatus = TextView(requireContext()).apply {
            text = if (dish?.image?.isNotEmpty() == true) "✅ 已有图片" else ""
            textSize = 12f
            setTextColor(Color.GRAY)
        }
        pendingImageTv = tvImageStatus

        btnPickImage.setOnClickListener { imagePicker.launch("image/*") }

        layout.addView(etName)
        layout.addView(etPrice)
        layout.addView(etDesc)
        layout.addView(btnPickImage)
        layout.addView(tvImageStatus)

        val repo = DishRepository(AppDatabase.getInstance(requireContext()).dishDao())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (isEdit) "编辑菜品" else "新增菜品")
            .setView(layout)
            .setPositiveButton("保存") { _, _ ->
                val name = etName.text.toString().trim()
                val priceStr = etPrice.text.toString().trim()
                val desc = etDesc.text.toString().trim()

                if (name.isEmpty() || priceStr.isEmpty()) {
                    Toast.makeText(requireContext(), "菜品名和价格不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val price = priceStr.toDoubleOrNull() ?: return@setPositiveButton

                CoroutineScope(Dispatchers.Main).launch {
                    // 有本地图片先上传
                    var imageUrl = dish?.image ?: ""
                    if (pendingImageBase64 != null && pendingImageBase64!!.startsWith("data:image")) {
                        val result = withContext(Dispatchers.IO) { repo.uploadImage(pendingImageBase64!!) }
                        result.onSuccess { imageUrl = it }
                            .onFailure { Toast.makeText(requireContext(), "图片上传失败: ${it.message}", Toast.LENGTH_SHORT).show() }
                    }

                    if (isEdit) {
                        viewModel.updateDish(dish!!.id, name, price, imageUrl, desc, dish.available)
                    } else {
                        viewModel.createDish(name, price, imageUrl, desc)
                    }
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
        val ivImage: android.widget.ImageView = view.findViewById(com.example.ordersystem.R.id.ivChefDishImage)
        val tvName: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishName)
        val tvPrice: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishPrice)
        val tvStatus: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.tvChefDishStatus)
        val btnToggle: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnToggleDish)
        val btnEdit: android.widget.TextView = view.findViewById(com.example.ordersystem.R.id.btnEditDish)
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
        holder.tvStatus.text = if (dish.available) "上架中" else "已下架"
        holder.tvStatus.setTextColor(
            if (dish.available) Color.parseColor("#2E7D32") else Color.parseColor("#999999")
        )
        holder.btnToggle.text = if (dish.available) "下架" else "上架"
        holder.btnToggle.setOnClickListener { onToggle(dish) }
        holder.btnEdit.setOnClickListener { onEdit(dish) }
        if (dish.image.isNotEmpty()) {
            com.bumptech.glide.Glide.with(holder.ivImage.context)
                .load(com.example.ordersystem.data.remote.ServerConfig.getBaseUrl().trimEnd('/') + dish.image)
                .placeholder(com.example.ordersystem.R.drawable.dish_placeholder)
                .into(holder.ivImage)
        }
    }

    override fun getItemCount() = items.size
}
