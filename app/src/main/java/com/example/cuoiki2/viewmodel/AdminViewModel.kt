package com.example.cuoiki2.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cuoiki2.model.Order
import com.example.cuoiki2.model.Product
import com.example.cuoiki2.model.UserAccount
import com.example.cuoiki2.repository.OrderRepository
import com.example.cuoiki2.repository.ProductRepository
import com.example.cuoiki2.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

sealed class SeedProductsState {
    object Idle : SeedProductsState()
    object Loading : SeedProductsState()
    data class Success(val addedCount: Int, val skippedCount: Int) : SeedProductsState()
    data class Error(val message: String) : SeedProductsState()
}

class AdminViewModel(
    private val productRepo: ProductRepository,
    private val orderRepo: OrderRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    val products = productRepo.products
    val orders   = orderRepo.orders
    val users    = userRepo.users

    private val _seedState = MutableLiveData<SeedProductsState>(SeedProductsState.Idle)
    val seedState: LiveData<SeedProductsState> = _seedState

    // Products
    fun addProduct(product: Product)    = viewModelScope.launch { productRepo.addProduct(product) }
    fun updateProduct(product: Product) = viewModelScope.launch { productRepo.updateProduct(product) }
    fun deleteProduct(product: Product) = viewModelScope.launch { productRepo.deleteProduct(product) }
    fun updateStock(id: String, qty: Int) = viewModelScope.launch { productRepo.updateStock(id, qty) }

    fun seedSampleProducts() {
        if (_seedState.value is SeedProductsState.Loading) return
        _seedState.value = SeedProductsState.Loading
        viewModelScope.launch {
            try {
                val result = productRepo.seedSampleProducts()
                _seedState.value = SeedProductsState.Success(
                    addedCount = result.addedCount,
                    skippedCount = result.skippedCount
                )
            } catch (e: FirebaseFirestoreException) {
                val message = when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Không đủ quyền ghi dữ liệu lên Firebase Firestore. Vui lòng kiểm tra tài khoản Admin hoặc quyền truy cập."
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                        "Không thể kết nối đến Firebase. Vui lòng kiểm tra kết nối mạng và thử lại."
                    else ->
                        "Lỗi Firebase khi thêm sản phẩm mẫu: ${e.localizedMessage ?: e.code.name}"
                }
                _seedState.value = SeedProductsState.Error(message)
            } catch (_: TimeoutCancellationException) {
                _seedState.value = SeedProductsState.Error(
                    "Kết nối tới Firebase quá thời gian chờ. Vui lòng kiểm tra mạng và thử lại."
                )
            } catch (e: Exception) {
                _seedState.value = SeedProductsState.Error(
                    "Không thể thêm sản phẩm mẫu: ${e.localizedMessage ?: "Lỗi không xác định"}"
                )
            }
        }
    }

    fun resetSeedState() {
        _seedState.value = SeedProductsState.Idle
    }

    // Orders
    fun updateOrderStatus(order: Order, status: String) =
        viewModelScope.launch { orderRepo.updateStatus(order, status) }

    // Users
    fun deleteUser(user: UserAccount) = viewModelScope.launch { userRepo.deleteUser(user) }
}
