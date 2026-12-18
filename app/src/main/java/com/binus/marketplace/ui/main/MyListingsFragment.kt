package com.binus.marketplace.ui.main

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.binus.marketplace.BmartApp
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.data.ProductSummary
import com.binus.marketplace.databinding.FragmentMyListingsBinding
import com.binus.marketplace.ui.adapters.ProductGridAdapter
import com.binus.marketplace.ui.product.ProductDetailActivity
import com.binus.marketplace.ui.util.AppleMotion
import kotlinx.coroutines.launch

class MyListingsFragment : Fragment() {
    private var _binding: FragmentMyListingsBinding? = null
    private val binding get() = _binding!!
    private val app by lazy { requireActivity().application as BmartApp }

    private lateinit var adapter: ProductGridAdapter
    private var allItems: List<ProductSummary> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMyListingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val baseTop = view.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, baseTop + statusTop, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)

        adapter = ProductGridAdapter { item ->
            startActivity(Intent(requireContext(), ProductDetailActivity::class.java).apply {
                putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, item.productId)
            })
            AppleMotion.applyIosPushEnter(requireActivity())
        }
        binding.rvMyListings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMyListings.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener { loadListings(showSpinner = true) }
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString().orEmpty())
            }
        })
    }

    override fun onResume() {
        super.onResume()
        loadListings(showSpinner = false)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadListings(showSpinner = false)
        }
    }

    private fun loadListings(showSpinner: Boolean = false) {
        if (showSpinner) binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.getMyListings()
            if (_binding == null) return@launch
            binding.swipeRefresh.isRefreshing = false
            when (res) {
                is AppResult.Success -> {
                    allItems = res.data
                    binding.tvActiveCount.text = allItems.count { !it.isSold }.toString()
                    binding.tvSoldCount.text = allItems.count { it.isSold }.toString()
                    applyFilter(binding.etSearch.text?.toString().orEmpty())
                }
                is AppResult.Error -> Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyFilter(query: String) {
        val clean = query.trim().lowercase()
        val filtered = if (clean.isEmpty()) allItems else allItems.filter { it.itemName.lowercase().contains(clean) }
        adapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
