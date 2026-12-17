package com.example.cuoiki2
import com.example.cuoiki2.model.*

import android.graphics.Color
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.cuoiki2.databinding.ActivityAdminBinding
import com.example.cuoiki2.util.applyBottomSystemBarMargin
import com.example.cuoiki2.util.applySystemBarInsets
import com.example.cuoiki2.util.loadProductImage
import com.example.cuoiki2.util.orderStatusColors
import com.example.cuoiki2.util.setupEdgeToEdge
import com.example.cuoiki2.viewmodel.AdminViewModel
import com.example.cuoiki2.viewmodel.AdminViewModelFactory
import com.example.cuoiki2.viewmodel.SeedProductsState
import com.google.android.material.button.MaterialButton

// ── Main Activity ─────────────────────────────────────────────────────────────
class AdminActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminBinding
    val sharedVm get() = (application as ShopApplication).authViewModel
    lateinit var adminVm: AdminViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge(lightStatusBar = false, lightNavigationBar = true)
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val app = application as ShopApplication
        adminVm = androidx.lifecycle.ViewModelProvider(this,
            AdminViewModelFactory(app.productRepo, app.orderRepo, app.userRepo)
        )[AdminViewModel::class.java]
        if (savedInstanceState == null) showHome()
    }

    fun showHome() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.admin_fragment_container, AdminHomeFragment())
            .commit()
    }

    fun showFragment(f: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.admin_fragment_container, f)
            .addToBackStack(null)
            .commit()
    }

    fun logout() { sharedVm.logout(); finish() }
}

private fun applyAdminListInsets(view: View) {
    view.applySystemBarInsets(applyLeft = true, applyTop = false, applyRight = true, applyBottom = false)
    view.findViewById<View>(R.id.admin_top_bar).applySystemBarInsets(
        applyLeft = false,
        applyTop = true,
        applyRight = false,
        applyBottom = false
    )
    view.findViewById<View>(R.id.rv_admin).applySystemBarInsets(
        applyLeft = false,
        applyTop = false,
        applyRight = false,
        applyBottom = true
    )
    view.findViewById<View>(R.id.fab_add).applyBottomSystemBarMargin()
}

// ── Home ──────────────────────────────────────────────────────────────────────
class AdminHomeFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_admin_home, container, false)!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.applySystemBarInsets(applyLeft = true, applyTop = false, applyRight = true, applyBottom = false)
        view.findViewById<View>(R.id.admin_header).applySystemBarInsets(applyLeft = false, applyTop = true, applyRight = false, applyBottom = false)
        view.findViewById<View>(R.id.btn_logout).applySystemBarInsets(applyLeft = false, applyTop = false, applyRight = false, applyBottom = true)

        val act = activity as? AdminActivity ?: return

        view.findViewById<View>(R.id.card_products).setOnClickListener {
            act.showFragment(AdminProductsFragment())
        }
        view.findViewById<View>(R.id.card_orders).setOnClickListener {
            act.showFragment(AdminOrdersFragment())
        }
        view.findViewById<View>(R.id.card_inventory).setOnClickListener {
            act.showFragment(AdminInventoryFragment())
        }
        view.findViewById<View>(R.id.card_users).setOnClickListener {
            act.showFragment(AdminUsersFragment())
        }
        view.findViewById<View>(R.id.btn_logout).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất?")
                .setPositiveButton("Đăng xuất") { _, _ -> act.logout() }
                .setNegativeButton("Hủy", null).show()
        }

        // Update stats
        act.adminVm.products.observe(viewLifecycleOwner) {
            view.findViewById<TextView>(R.id.tv_stat_products)?.text = it.size.toString()
        }
        act.adminVm.orders.observe(viewLifecycleOwner) { orders ->
            view.findViewById<TextView>(R.id.tv_stat_orders)?.text = orders.size.toString()
            val delivered = orders.filter { it.status == "Đã giao" }
            val revenue = delivered.sumOf { it.total }
            view.findViewById<TextView>(R.id.tv_stat_revenue)?.text = formatPrice(revenue)
            view.findViewById<TextView>(R.id.tv_stat_delivered_count)?.text =
                "Từ ${delivered.size} đơn đã giao"
        }
        act.adminVm.users.observe(viewLifecycleOwner) {
            view.findViewById<TextView>(R.id.tv_stat_users)?.text = it.size.toString()
        }
    }
}

// ── Products ──────────────────────────────────────────────────────────────────
class AdminProductsFragment : Fragment() {

    private lateinit var rv: RecyclerView
    private lateinit var adapter: AdminProductAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_admin_list, container, false)!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyAdminListInsets(view)
        view.findViewById<TextView>(R.id.tv_admin_title).text = "Quản lý Đồ uống"
        view.findViewById<View>(R.id.btn_admin_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.fab_add).visibility = View.VISIBLE
        view.findViewById<View>(R.id.fab_add).setOnClickListener { showProductDialog(null) }

        val layoutActions = view.findViewById<View>(R.id.layout_admin_actions)
        val btnSeed = view.findViewById<MaterialButton>(R.id.btn_seed_products)
        layoutActions.visibility = View.VISIBLE
        btnSeed.setOnClickListener { confirmSeedSampleProducts() }

        adapter = AdminProductAdapter(
            onEdit = { showProductDialog(it) },
            onDelete = { confirmDelete(it) }
        )
        rv = view.findViewById(R.id.rv_admin)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        val adminVm = (activity as? AdminActivity)?.adminVm
        adminVm?.products?.observe(viewLifecycleOwner) { adapter.submitList(it) }
        adminVm?.seedState?.observe(viewLifecycleOwner) { state ->
            when (state) {
                is SeedProductsState.Idle -> {
                    btnSeed.isEnabled = true
                    btnSeed.text = "Thêm sản phẩm mẫu"
                }
                is SeedProductsState.Loading -> {
                    btnSeed.isEnabled = false
                    btnSeed.text = "Đang thêm sản phẩm mẫu..."
                }
                is SeedProductsState.Success -> {
                    btnSeed.isEnabled = true
                    btnSeed.text = "Thêm sản phẩm mẫu"
                    val msg = if (state.addedCount > 0) {
                        "Đã thêm thành công ${state.addedCount} sản phẩm mới.\nBỏ qua ${state.skippedCount} sản phẩm đã tồn tại."
                    } else {
                        "Không có sản phẩm mới nào cần thêm.\nĐã bỏ qua ${state.skippedCount} sản phẩm đã tồn tại trên Firebase."
                    }
                    AlertDialog.Builder(requireContext())
                        .setTitle("Kết quả nạp sản phẩm mẫu")
                        .setMessage(msg)
                        .setPositiveButton("Đóng", null)
                        .show()
                    adminVm.resetSeedState()
                }
                is SeedProductsState.Error -> {
                    btnSeed.isEnabled = true
                    btnSeed.text = "Thêm sản phẩm mẫu"
                    AlertDialog.Builder(requireContext())
                        .setTitle("Không thể thêm sản phẩm mẫu")
                        .setMessage(state.message)
                        .setPositiveButton("Đóng", null)
                        .show()
                    adminVm.resetSeedState()
                }
            }
        }
    }

    private fun confirmSeedSampleProducts() {
        AlertDialog.Builder(requireContext())
            .setTitle("Thêm sản phẩm mẫu")
            .setMessage("Hệ thống sẽ kiểm tra và bổ sung các sản phẩm đồ uống mẫu chưa có lên Firebase Firestore. Các sản phẩm đã tồn tại sẽ được giữ nguyên và không bị trùng lặp.")
            .setPositiveButton("Thêm ngay") { _, _ ->
                (activity as? AdminActivity)?.adminVm?.seedSampleProducts()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showProductDialog(existing: Product?) {
        val ctx = requireContext()
        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        fun field(hint: String, value: String = "", inputType: Int = android.text.InputType.TYPE_CLASS_TEXT): EditText {
            return EditText(ctx).apply {
                this.hint = hint; setText(value); this.inputType = inputType
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also { it.bottomMargin = 16 }
            }
        }
        val etName   = field("Tên món", existing?.name ?: "")
        val etPrice  = field("Giá size M (vd: 25.000đ)", existing?.price ?: "")
        val etPriceL = field("Giá size L (vd: 30.000đ)", existing?.priceL ?: "")
        val etImage  = field("Link ảnh (URL)", existing?.imageUrl ?: "")
        val etStock  = field("Tồn kho", existing?.stock?.toString() ?: "0", android.text.InputType.TYPE_CLASS_NUMBER)

        // Spinner đồng bộ từ danh sách danh mục chuẩn trong PriceUtils.kt
        val categoryList = productCategories
        val tvCategoryLabel = TextView(ctx).apply {
            text = "Danh mục:"
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also { it.bottomMargin = 4 }
        }
        val spinnerCategory = Spinner(ctx).apply {
            adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, categoryList)
            val idx = categoryList.indexOfFirst { it.equals(existing?.category?.trim(), ignoreCase = true) }
            setSelection(if (idx >= 0) idx else 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also { it.bottomMargin = 16 }
        }

        listOf(etName, etPrice, etPriceL, tvCategoryLabel, spinnerCategory, etImage, etStock).forEach { layout.addView(it) }
        val scrollView = ScrollView(ctx).apply { addView(layout) }

        AlertDialog.Builder(ctx)
            .setTitle(if (existing == null) "Thêm món mới" else "Sửa món")
            .setView(scrollView)
            .setPositiveButton("Lưu") { _, _ ->
                val p = Product(
                    id          = existing?.id ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    name        = etName.text.toString().trim(),
                    price       = etPrice.text.toString().trim(),
                    priceL      = etPriceL.text.toString().trim(),
                    category    = spinnerCategory.selectedItem.toString(),
                    colorHex    = existing?.colorHex?.ifBlank { "#A0522D" } ?: "#A0522D",
                    firestoreId = existing?.firestoreId ?: "",
                    imageUrl    = etImage.text.toString().trim(),
                    stock       = etStock.text.toString().toIntOrNull() ?: 0
                )
                if (existing != null) (activity as? AdminActivity)?.adminVm?.updateProduct(p)
                else (activity as? AdminActivity)?.adminVm?.addProduct(p)
            }
            .setNegativeButton("Hủy", null).show()
    }

    private fun confirmDelete(p: Product) {
        AlertDialog.Builder(requireContext())            .setTitle("Xóa món")
            .setMessage("Xóa \"${p.name}\"?")
            .setPositiveButton("Xóa") { _, _ -> (activity as? AdminActivity)?.adminVm?.deleteProduct(p) }
            .setNegativeButton("Hủy", null).show()
    }
}

class AdminProductAdapter(
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit
) : ListAdapter<Product, AdminProductAdapter.VH>(DIFF) {

    class VH(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_product, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = getItem(position)
        val v = holder.itemView
        v.findViewById<TextView>(R.id.tv_product_name).text = p.name
        v.findViewById<TextView>(R.id.tv_product_price).text = p.price
        v.findViewById<TextView>(R.id.tv_product_category).text = p.category
        v.findViewById<TextView>(R.id.tv_product_stock).text = "Kho: ${p.stock}"
        val iv = v.findViewById<ImageView>(R.id.iv_product_thumb)
        iv.loadProductImage(p.imageUrl, p.colorHex, cornerRadiusDp = 12f)
        v.findViewById<View>(R.id.btn_edit).setOnClickListener { onEdit(p) }
        v.findViewById<View>(R.id.btn_delete).setOnClickListener { onDelete(p) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Product>() {
            override fun areItemsTheSame(a: Product, b: Product) = a.id == b.id
            override fun areContentsTheSame(a: Product, b: Product) = a == b
        }
    }
}

// ── Orders ────────────────────────────────────────────────────────────────────
class AdminOrdersFragment : Fragment() {

    private lateinit var adapter: AdminOrderAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_admin_list, container, false)!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyAdminListInsets(view)
        view.findViewById<TextView>(R.id.tv_admin_title).text = "Quản lý Đơn hàng"
        view.findViewById<View>(R.id.btn_admin_back).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.fab_add).visibility = View.GONE

        adapter = AdminOrderAdapter { order -> showOrderDetail(order) }
        view.findViewById<RecyclerView>(R.id.rv_admin).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminOrdersFragment.adapter
        }
        (activity as? AdminActivity)?.adminVm?.orders?.observe(viewLifecycleOwner) { adapter.submitList(it) }
    }

    private fun showOrderDetail(order: Order) {
        val ctx = requireContext()
        val statuses = arrayOf("Chờ xác nhận", "Đã xác nhận", "Đang giao", "Đã giao", "Đã hủy")
        val items = order.items.joinToString("\n") {
            val unitPrice = parsePrice(it.selectedPrice.ifBlank { it.product.price })
            "• ${it.product.name} (${it.size.ifBlank { "M" }}) x${it.quantity} — ${formatPrice(unitPrice * it.quantity)}"
        }

        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 16, 48, 8)
        }
        layout.addView(TextView(ctx).apply {
            val info = buildString {
                append("Khách: ${order.username}\n")
                append("Người nhận: ${order.recipientName.ifBlank { "Chưa có" }}\n")
                append("SĐT: ${order.phone.ifBlank { "Chưa có" }}\n")
                append("Địa chỉ: ${order.address.ifBlank { "Chưa có" }}\n\n")
                append("$items\n\nTổng: ${formatPrice(order.total)}")
            }
            text = info
            textSize = 13f; setPadding(0, 0, 0, 16)
        })
        layout.addView(TextView(ctx).apply { text = "Cập nhật trạng thái:"; textSize = 13f; setTypeface(null, android.graphics.Typeface.BOLD) })
        val spinner = Spinner(ctx).apply {
            adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, statuses)
            setSelection(statuses.indexOf(order.status).coerceAtLeast(0))
        }
        layout.addView(spinner)

        AlertDialog.Builder(ctx)
            .setTitle("Đơn #${order.id}")
            .setView(layout)
            .setPositiveButton("Lưu") { _, _ ->
                val newStatus = spinner.selectedItem.toString()
                if (newStatus != order.status)
                    (activity as? AdminActivity)?.adminVm?.updateOrderStatus(order, newStatus)
            }
            .setNegativeButton("Đóng", null).show()
    }
}

class AdminOrderAdapter(
    private val onClick: (Order) -> Unit
) : ListAdapter<Order, AdminOrderAdapter.VH>(DIFF) {

    class VH(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_order, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val o = getItem(position)
        val v = holder.itemView
        v.findViewById<TextView>(R.id.tv_order_id).text = "Đơn #${o.id} — ${o.username}"
        v.findViewById<TextView>(R.id.tv_order_info).text = "${o.items.size} món · ${formatPrice(o.total)}"
        val tvStatus = v.findViewById<TextView>(R.id.tv_order_status)
        tvStatus.text = o.status
        val (tc, bg) = orderStatusColors(o.status)
        tvStatus.setTextColor(Color.parseColor(tc))
        tvStatus.setBackgroundColor(Color.parseColor(bg))
        v.setOnClickListener { onClick(o) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Order>() {
            override fun areItemsTheSame(a: Order, b: Order) = a.id == b.id
            override fun areContentsTheSame(a: Order, b: Order) = a == b
        }
    }
}

// ── Inventory ─────────────────────────────────────────────────────────────────
class AdminInventoryFragment : Fragment() {

    private lateinit var adapter: AdminInventoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_admin_list, container, false)!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyAdminListInsets(view)
        view.findViewById<TextView>(R.id.tv_admin_title).text = "Quản lý Tồn kho"
        view.findViewById<View>(R.id.btn_admin_back).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.fab_add).visibility = View.GONE

        adapter = AdminInventoryAdapter { product -> showStockDialog(product) }
        view.findViewById<RecyclerView>(R.id.rv_admin).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminInventoryFragment.adapter
        }
        (activity as? AdminActivity)?.adminVm?.products?.observe(viewLifecycleOwner) { adapter.submitList(it) }
    }

    private fun showStockDialog(p: Product) {
        val et = EditText(requireContext()).apply {
            setText(p.stock.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(48, 24, 48, 8)
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Cập nhật tồn kho: ${p.name}")
            .setView(et)
            .setPositiveButton("Lưu") { _, _ ->
                val newStock = et.text.toString().toIntOrNull() ?: return@setPositiveButton
                (activity as? AdminActivity)?.adminVm?.updateStock(p.firestoreId, newStock)
            }
            .setNegativeButton("Hủy", null).show()
    }
}

class AdminInventoryAdapter(
    private val onEdit: (Product) -> Unit
) : ListAdapter<Product, AdminInventoryAdapter.VH>(DIFF) {

    class VH(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_inventory, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = getItem(position)
        val v = holder.itemView
        v.findViewById<TextView>(R.id.tv_inv_name).text = p.name
        v.findViewById<TextView>(R.id.tv_inv_category).text = p.category
        val tvStock = v.findViewById<TextView>(R.id.tv_inv_stock)
        tvStock.text = "Còn: ${p.stock}"
        tvStock.setTextColor(when {
            p.stock == 0  -> Color.parseColor("#E53935")
            p.stock <= 5  -> Color.parseColor("#E65100")
            else          -> Color.parseColor("#2E7D32")
        })
        v.findViewById<View>(R.id.btn_edit_stock).setOnClickListener { onEdit(p) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Product>() {
            override fun areItemsTheSame(a: Product, b: Product) = a.id == b.id
            override fun areContentsTheSame(a: Product, b: Product) = a == b
        }
    }
}

// ── Users ─────────────────────────────────────────────────────────────────────
class AdminUsersFragment : Fragment() {

    private lateinit var adapter: AdminUserAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_admin_list, container, false)!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyAdminListInsets(view)
        view.findViewById<TextView>(R.id.tv_admin_title).text = "Quản lý Người dùng"
        view.findViewById<View>(R.id.btn_admin_back).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.fab_add).visibility = View.GONE

        adapter = AdminUserAdapter { user -> showUserDetail(user) }
        view.findViewById<RecyclerView>(R.id.rv_admin).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminUsersFragment.adapter
        }
        (activity as? AdminActivity)?.adminVm?.users?.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list.filter { it.role != "admin" })
        }
    }

    private fun showUserDetail(user: UserAccount) {
        AlertDialog.Builder(requireContext())
            .setTitle(user.username)
            .setMessage("Email: ${user.email}\nVai trò: ${user.role}")
            .setPositiveButton("Đóng", null)
            .setNegativeButton("Xóa tài khoản") { _, _ ->
                AlertDialog.Builder(requireContext())
                    .setTitle("Xác nhận xóa")
                    .setMessage("Xóa tài khoản \"${user.username}\"?")
                    .setPositiveButton("Xóa") { _, _ ->
                        (activity as? AdminActivity)?.adminVm?.deleteUser(user)
                    }
                    .setNegativeButton("Hủy", null).show()
            }.show()
    }
}

class AdminUserAdapter(
    private val onClick: (UserAccount) -> Unit
) : ListAdapter<UserAccount, AdminUserAdapter.VH>(DIFF) {

    class VH(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_user, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val u = getItem(position)
        val v = holder.itemView
        v.findViewById<TextView>(R.id.tv_user_name).text = u.username
        v.findViewById<TextView>(R.id.tv_user_email).text = u.email
        v.setOnClickListener { onClick(u) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<UserAccount>() {
            override fun areItemsTheSame(a: UserAccount, b: UserAccount) = a.id == b.id
            override fun areContentsTheSame(a: UserAccount, b: UserAccount) = a == b
        }
    }
}
