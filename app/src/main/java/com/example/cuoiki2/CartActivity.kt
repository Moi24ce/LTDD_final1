package com.example.cuoiki2
import com.example.cuoiki2.model.*

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cuoiki2.databinding.ActivityCartBinding
import com.example.cuoiki2.databinding.ItemCartBinding
import com.example.cuoiki2.util.applySystemBarInsets
import com.example.cuoiki2.util.formatPrice
import com.example.cuoiki2.util.loadProductImage
import com.example.cuoiki2.util.parsePrice
import com.example.cuoiki2.util.setupEdgeToEdge

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var adapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge(lightStatusBar = true, lightNavigationBar = true)
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarInsets(applyLeft = true, applyTop = false, applyRight = true, applyBottom = false)
        binding.topBar.applySystemBarInsets(applyLeft = false, applyTop = true, applyRight = false, applyBottom = false)
        binding.bottomBar.applySystemBarInsets(applyLeft = false, applyTop = false, applyRight = false, applyBottom = true)

        val app = application as ShopApplication
        val appCartVm = app.cartViewModel

        binding.btnBack.setOnClickListener { finish() }

        adapter = CartAdapter(
            onIncrease  = { item ->
                if (!appCartVm.increaseQty(item)) {
                    Toast.makeText(
                        this,
                        "Đã đạt số lượng tồn kho tối đa (${item.product.stock})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDecrease  = { appCartVm.decreaseQty(it) },
            onSizeClick = { item ->
                val sizes = arrayOf("M", "L")
                AlertDialog.Builder(this)
                    .setTitle("Chọn size")
                    .setSingleChoiceItems(sizes, sizes.indexOf(item.size)) { dialog, which ->
                        appCartVm.changeSize(item, sizes[which])
                        dialog.dismiss()
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
        )
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = adapter

        appCartVm.cartItems.observe(this) { items ->
            adapter.submitList(items.toList())
            binding.layoutEmpty.visibility = if (items.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            binding.rvCart.visibility = if (items.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
            binding.tvTotal.text = formatPrice(items.sumOf { parsePrice(it.selectedPrice) * it.quantity })
        }

        // Nút "Mua hàng" → mở CheckoutActivity
        binding.btnOrder.setOnClickListener {
            val user = app.authViewModel.currentUser.value
            if (user == null) {
                AlertDialog.Builder(this)
                    .setTitle("Yêu cầu đăng nhập")
                    .setMessage("Bạn cần đăng nhập để mua hàng.")
                    .setPositiveButton("Đăng nhập") { _, _ ->
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    .setNegativeButton("Để sau", null).show()
                return@setOnClickListener
            }
            if (appCartVm.cartItems.value.isNullOrEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Giỏ hàng trống")
                    .setMessage("Vui lòng thêm sản phẩm vào giỏ hàng trước khi mua.")
                    .setPositiveButton("OK", null).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, CheckoutActivity::class.java))
        }
    }
}

class CartAdapter(
    private val onIncrease:  (CartItem) -> Unit,
    private val onDecrease:  (CartItem) -> Unit,
    private val onSizeClick: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.VH>() {

    private val items = mutableListOf<CartItem>()

    fun submitList(list: List<CartItem>) {
        items.clear(); items.addAll(list); notifyDataSetChanged()
    }

    class VH(val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvName.text  = item.product.name
            tvSize.text  = "Size: ${item.size} ▾"
            tvSize.isClickable = true
            tvSize.setOnClickListener { onSizeClick(item) }
            tvQty.text   = item.quantity.toString()
            tvPrice.text = formatPrice(parsePrice(item.selectedPrice) * item.quantity)
            ivProduct.loadProductImage(item.product.imageUrl, item.product.colorHex, cornerRadiusDp = 12f)
            btnIncrease.setOnClickListener { onIncrease(item) }
            btnDecrease.setOnClickListener { onDecrease(item) }
        }
    }
}
