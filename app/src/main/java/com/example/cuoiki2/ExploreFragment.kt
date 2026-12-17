package com.example.cuoiki2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.cuoiki2.databinding.FragmentExploreBinding
import com.example.cuoiki2.repository.AppRepository

class ExploreFragment : Fragment() {
    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnExploreMenu.setOnClickListener {
            (activity as? MainActivity)?.navigateToHome()
        }

        binding.cardHighlightCoffee.setOnClickListener {
            openProductByKeyword("cà phê sữa đá", "cà phê")
        }

        binding.cardHighlightMatcha.setOnClickListener {
            openProductByKeyword("matcha", "trà sữa")
        }

        AppRepository.products.observe(viewLifecycleOwner) { products ->
            if (products.isNotEmpty()) {
                binding.tvExploreProductCount.text = "${products.size}+"
            }
        }
    }

    private fun openProductByKeyword(primary: String, fallback: String) {
        val main = activity as? MainActivity ?: return
        val products = AppRepository.getProducts()
        val target = products.firstOrNull { it.name.contains(primary, ignoreCase = true) }
            ?: products.firstOrNull { it.name.contains(fallback, ignoreCase = true) }
        if (target != null) {
            main.openProductDetail(target)
        } else {
            main.navigateToHome()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
