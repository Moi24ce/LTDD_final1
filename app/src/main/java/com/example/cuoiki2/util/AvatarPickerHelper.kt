package com.example.cuoiki2.util

import android.content.Intent
import android.net.Uri
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.cuoiki2.LoginActivity
import com.example.cuoiki2.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Helper dùng chung cho các Fragment có hiển thị avatar người dùng
 * (AccountFragment, HomeFragment) để nhấn vào avatar là đổi được ảnh đại diện.
 */
class AvatarPickerHelper(
    private val fragment: Fragment,
    private val authViewModelProvider: () -> AuthViewModel,
    private val onLoadingChanged: (Boolean) -> Unit = {}
) {
    private val pickAvatarLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            handlePickedAvatar(uri)
        }
    }

    fun onAvatarClicked() {
        val ctx = fragment.context ?: return
        val user = authViewModelProvider().currentUser.value
        if (user == null) {
            Toast.makeText(ctx, "Vui lòng đăng nhập để đổi ảnh đại diện", Toast.LENGTH_SHORT).show()
            fragment.startActivity(Intent(ctx, LoginActivity::class.java))
            return
        }

        val options = mutableListOf("Chọn ảnh từ thư viện", "Nhập link ảnh (URL)")
        if (user.avatarUrl.isNotBlank()) {
            options.add("Xóa ảnh đại diện")
        }

        AlertDialog.Builder(ctx)
            .setTitle("Đổi ảnh đại diện")
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    "Chọn ảnh từ thư viện" -> {
                        pickAvatarLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    "Nhập link ảnh (URL)" -> showAvatarUrlDialog()
                    "Xóa ảnh đại diện" -> saveAvatarUrl("")
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showAvatarUrlDialog() {
        val ctx = fragment.context ?: return
        val currentUrl = authViewModelProvider().currentUser.value?.avatarUrl.orEmpty()
        val etUrl = EditText(ctx).apply {
            hint = "https://example.com/avatar.jpg"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            if (currentUrl.startsWith("http", ignoreCase = true)) {
                setText(currentUrl)
                setSelection(text.length)
            }
        }
        val container = FrameLayout(ctx).apply {
            val padH = ctx.dpToPx(20)
            val padV = ctx.dpToPx(8)
            setPadding(padH, padV, padH, 0)
            addView(etUrl)
        }

        AlertDialog.Builder(ctx)
            .setTitle("Nhập link ảnh đại diện")
            .setView(container)
            .setPositiveButton("Lưu") { _, _ ->
                val url = etUrl.text.toString().trim()
                if (!url.startsWith("http://", ignoreCase = true) &&
                    !url.startsWith("https://", ignoreCase = true)
                ) {
                    Toast.makeText(ctx, "Link ảnh phải bắt đầu bằng http:// hoặc https://", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                saveAvatarUrl(url)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun handlePickedAvatar(uri: Uri) {
        val ctx = fragment.context ?: return
        val appContext = ctx.applicationContext
        onLoadingChanged(true)
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val dataUri = withContext(Dispatchers.IO) {
                appContext.encodeAvatarToDataUri(uri)
            }
            if (!fragment.isAdded) return@launch
            if (dataUri == null) {
                onLoadingChanged(false)
                Toast.makeText(fragment.requireContext(), "Không thể đọc ảnh đã chọn", Toast.LENGTH_SHORT).show()
                return@launch
            }
            saveAvatarUrl(dataUri)
        }
    }

    private fun saveAvatarUrl(avatarUrl: String) {
        onLoadingChanged(true)
        authViewModelProvider().updateAvatar(
            avatarUrl = avatarUrl,
            onSuccess = {
                if (!fragment.isAdded) return@updateAvatar
                onLoadingChanged(false)
                val msg = if (avatarUrl.isBlank()) "Đã xóa ảnh đại diện" else "Đã cập nhật ảnh đại diện"
                Toast.makeText(fragment.requireContext(), msg, Toast.LENGTH_SHORT).show()
            },
            onError = { errorMsg ->
                if (!fragment.isAdded) return@updateAvatar
                onLoadingChanged(false)
                Toast.makeText(fragment.requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
