package com.binus.marketplace.ui.main

import android.content.Intent
import android.os.Bundle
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
import com.binus.marketplace.databinding.FragmentNotificationsBinding
import com.binus.marketplace.ui.adapters.NotificationAdapter
import com.binus.marketplace.ui.product.ProductDetailActivity
import com.binus.marketplace.ui.util.AppleMotion
import kotlinx.coroutines.launch

class NotificationsFragment : Fragment() {
    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private val app by lazy { requireActivity().application as BmartApp }

    private lateinit var adapter: NotificationAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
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

        adapter = NotificationAdapter { item ->
            viewLifecycleOwner.lifecycleScope.launch {
                if (!item.isRead) {
                    app.repository.markNotificationRead(item.notificationId)
                    (activity as? MainActivity)?.refreshUnreadBadge()
                }
                startActivity(Intent(requireContext(), ProductDetailActivity::class.java).apply {
                    putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, item.productId)
                })
                AppleMotion.applyIosPushEnter(requireActivity())
            }
        }
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener { loadNotifications(showSpinner = true) }
        binding.btnMarkAllRead.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                when (val res = app.repository.markAllNotificationsRead()) {
                    is AppResult.Success -> {
                        Toast.makeText(requireContext(), res.message ?: "Semua sudah dibaca.", Toast.LENGTH_SHORT).show()
                        loadNotifications()
                        (activity as? MainActivity)?.refreshUnreadBadge()
                    }
                    is AppResult.Error -> Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadNotifications(showSpinner = false)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadNotifications(showSpinner = false)
        }
    }

    private fun loadNotifications(showSpinner: Boolean = false) {
        if (showSpinner) binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.getNotifications()
            if (_binding == null) return@launch
            binding.swipeRefresh.isRefreshing = false
            when (res) {
                is AppResult.Success -> {
                    adapter.submitList(res.data.items)
                    binding.tvEmpty.visibility = if (res.data.items.isEmpty()) View.VISIBLE else View.GONE
                    (activity as? MainActivity)?.refreshUnreadBadge()
                }
                is AppResult.Error -> Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
