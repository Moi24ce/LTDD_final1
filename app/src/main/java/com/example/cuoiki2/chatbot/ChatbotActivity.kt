package com.example.cuoiki2.chatbot

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cuoiki2.R
import com.example.cuoiki2.ShopApplication
import com.example.cuoiki2.chatbot.adapter.ChatMessageAdapter
import com.example.cuoiki2.chatbot.config.GeminiConfig
import com.example.cuoiki2.chatbot.viewmodel.ChatbotViewModel
import com.example.cuoiki2.chatbot.viewmodel.ChatbotViewModelFactory
import com.example.cuoiki2.databinding.ActivityChatbotBinding
import com.example.cuoiki2.util.applySystemBarInsets
import com.example.cuoiki2.util.setupEdgeToEdge
import com.google.android.material.chip.Chip

class ChatbotActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatbotBinding
    private lateinit var viewModel: ChatbotViewModel
    private lateinit var adapter: ChatMessageAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge(lightStatusBar = false, lightNavigationBar = true)
        super.onCreate(savedInstanceState)
        binding = ActivityChatbotBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Xử lý vùng an toàn hệ thống (status bar, display cutout, navigation bar và bàn phím IME)
        binding.root.applySystemBarInsets(
            applyLeft = true,
            applyTop = false,
            applyRight = true,
            applyBottom = false
        )
        binding.topBar.applySystemBarInsets(
            applyLeft = false,
            applyTop = true,
            applyRight = false,
            applyBottom = false
        )
        binding.bottomBar.applySystemBarInsets(
            applyLeft = false,
            applyTop = false,
            applyRight = false,
            applyBottom = true,
            includeIme = true
        )

        val app = application as ShopApplication
        viewModel = ViewModelProvider(
            this,
            ChatbotViewModelFactory(app, app.productRepo)
        )[ChatbotViewModel::class.java]

        // Theo dõi tài khoản hiện tại: khi đăng xuất hoặc đổi tài khoản sẽ tự tạo phiên chat mới
        app.authViewModel.currentUser.observe(this) { user ->
            val accountKey = user?.firestoreId?.ifBlank { user.username } ?: "guest"
            viewModel.syncAccount(accountKey)
        }

        setupRecyclerView()
        setupQuickSuggestions()
        setupInputActions()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = ChatMessageAdapter()
        val layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = false
        }
        binding.rvMessages.layoutManager = layoutManager
        binding.rvMessages.adapter = adapter
        binding.rvMessages.itemAnimator = null

        // Khi bàn phím mở làm thu nhỏ chiều cao RecyclerView, tự cuộn xuống tin nhắn mới nhất
        binding.rvMessages.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom && adapter.itemCount > 0) {
                binding.rvMessages.post {
                    binding.rvMessages.scrollToPosition(adapter.itemCount - 1)
                }
            }
        }
    }

    private fun setupQuickSuggestions() {
        binding.chipGroupSuggestions.removeAllViews()
        val strokeColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.brand_logo_stroke))
        val bgColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bg_primary))
        val textColor = ContextCompat.getColor(this, R.color.colorPrimary)

        GeminiConfig.QUICK_SUGGESTIONS.forEach { prompt ->
            val chip = Chip(this).apply {
                text = prompt
                isClickable = true
                isCheckable = false
                chipBackgroundColor = bgColor
                chipStrokeColor = strokeColor
                chipStrokeWidth = resources.displayMetrics.density * 1f
                shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                    .setAllCornerSizes(resources.displayMetrics.density * 20f)
                    .build()
                setTextColor(textColor)
                textSize = 12.5f
                setOnClickListener {
                    viewModel.sendMessage(prompt)
                }
            }
            binding.chipGroupSuggestions.addView(chip)
        }
    }

    private fun setupInputActions() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnClearChat.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Cuộc trò chuyện mới")
                .setMessage("Bạn có muốn xóa lịch sử trò chuyện hiện tại và bắt đầu cuộc trò chuyện mới với COFFEE AI không?")
                .setPositiveButton("Tạo mới") { _, _ ->
                    viewModel.startNewConversation()
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        binding.btnSend.setOnClickListener {
            submitCurrentInput()
        }

        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitCurrentInput()
                true
            } else {
                false
            }
        }
    }

    private fun submitCurrentInput() {
        val text = binding.etMessage.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return
        if (text.length > GeminiConfig.MAX_USER_MESSAGE_LENGTH) {
            Toast.makeText(
                this,
                "Tin nhắn tối đa ${GeminiConfig.MAX_USER_MESSAGE_LENGTH} ký tự",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        binding.etMessage.setText("")
        viewModel.sendMessage(text)
    }

    private fun observeViewModel() {
        viewModel.messages.observe(this) { list ->
            adapter.submitList(list) {
                if (list.isNotEmpty()) {
                    binding.rvMessages.scrollToPosition(list.lastIndex)
                }
            }
        }

        viewModel.isGenerating.observe(this) { generating ->
            binding.btnSend.visibility = if (generating) View.INVISIBLE else View.VISIBLE
            binding.btnSend.isEnabled = !generating
            binding.progressSending.visibility = if (generating) View.VISIBLE else View.GONE
            binding.etMessage.isEnabled = !generating
        }

        viewModel.statusText.observe(this) { status ->
            binding.tvStatus.text = status
        }

        viewModel.showQuickSuggestions.observe(this) { show ->
            binding.layoutQuickSuggestions.visibility = if (show) View.VISIBLE else View.GONE
        }

        viewModel.noticeMessage.observe(this) { notice ->
            if (!notice.isNullOrBlank()) {
                Toast.makeText(this, notice, Toast.LENGTH_SHORT).show()
                viewModel.clearNotice()
            }
        }
    }
}
