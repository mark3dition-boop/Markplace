package com.binus.marketplace.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.binus.marketplace.BmartApp
import com.binus.marketplace.R
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.data.ProductSummary
import com.binus.marketplace.databinding.FragmentMarketplaceBinding
import com.binus.marketplace.ui.adapters.FeaturedCardAdapter
import com.binus.marketplace.ui.adapters.ProductGridAdapter
import com.binus.marketplace.ui.product.ProductDetailActivity
import com.binus.marketplace.ui.util.AppleMotion
import com.binus.marketplace.ui.util.FormatUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MarketplaceFragment : Fragment() {
    private var _binding: FragmentMarketplaceBinding? = null
    private val binding get() = _binding!!
    private val app by lazy { requireActivity().application as BmartApp }

    private lateinit var featuredAdapter: FeaturedCardAdapter
    private lateinit var listAdapter: ProductGridAdapter
    private var searchJob: Job? = null
    private var rawItems: List<ProductSummary> = emptyList()
    private var heroProductId: Int = -1
    private var activeFilter: FilterMode = FilterMode.ALL

    private enum class FilterMode { ALL, UNDER_200, LOWEST, HIGHEST }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMarketplaceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val baseTop = binding.heroTopBar.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.heroTopBar) { v, insets ->
            val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, baseTop + statusTop, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.heroTopBar)

        featuredAdapter = FeaturedCardAdapter { item -> openProduct(item.productId) }
        binding.rvFeaturedRow.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvFeaturedRow.adapter = featuredAdapter

        listAdapter = ProductGridAdapter { item -> openProduct(item.productId) }
        binding.rvMarketplace.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMarketplace.adapter = listAdapter

        binding.heroCard.outlineProvider = ViewOutlineProvider.BACKGROUND
        binding.heroCard.clipToOutline = true

        AppleMotion.applyPressSpring(binding.heroCard, pressedScale = 0.988f)
        AppleMotion.applyPressSpring(binding.btnToggleSearch, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.btnTopProfile, pressedScale = 0.90f)

        binding.tvAccountAvatar.text = app.session.firstName.firstOrNull()?.uppercase()
            ?: app.session.username.firstOrNull()?.uppercase()
            ?: "U"

        binding.btnTopProfile.setOnClickListener {
            (activity as? MainActivity)?.openProfileTab()
        }

        binding.btnToggleSearch.setOnClickListener { toggleSearchBar() }
        binding.btnCloseSearch.setOnClickListener { closeSearchBar() }
        binding.tvClearFilterLink.setOnClickListener { closeSearchBar() }

        binding.heroCard.setOnClickListener {
            if (heroProductId > 0) openProduct(heroProductId)
        }

        binding.tvShowAllFeatured.setOnClickListener {
            setFilter(FilterMode.ALL)
            binding.scrollMarket.smoothScrollTo(0, binding.listingsHeader.top)
        }

        binding.pillAll.setOnClickListener { setFilter(FilterMode.ALL) }
        binding.pillUnder200.setOnClickListener { setFilter(FilterMode.UNDER_200) }
        binding.pillPriceLow.setOnClickListener { setFilter(FilterMode.LOWEST) }
        binding.pillPriceHigh.setOnClickListener { setFilter(FilterMode.HIGHEST) }

        binding.swipeRefresh.setOnRefreshListener { loadProducts(binding.etSearch.text?.toString(), showSpinner = true) }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                searchJob?.cancel()
                searchJob = viewLifecycleOwner.lifecycleScope.launch {
                    delay(180)
                    loadProducts(s?.toString())
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        loadProducts(binding.etSearch.text?.toString(), showSpinner = false)
        refreshUnreadDot()
        refreshAccountAvatar()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadProducts(binding.etSearch.text?.toString(), showSpinner = false)
            refreshUnreadDot()
            refreshAccountAvatar()
        }
    }

    private fun toggleSearchBar() {
        if (binding.searchContainer.visibility == View.VISIBLE) {
            closeSearchBar()
            return
        }
        binding.searchContainer.visibility = View.VISIBLE
        binding.etSearch.requestFocus()
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearchBar() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
        binding.etSearch.setText("")
        binding.searchContainer.visibility = View.GONE
        binding.activeSearchBanner.visibility = View.GONE
    }

    private fun setFilter(mode: FilterMode) {
        activeFilter = mode
        updateFilterPills()
        applyFilter()
    }

    private fun updateFilterPills() {
        val pills: List<Pair<TextView, FilterMode>> = listOf(
            binding.pillAll to FilterMode.ALL,
            binding.pillUnder200 to FilterMode.UNDER_200,
            binding.pillPriceLow to FilterMode.LOWEST,
            binding.pillPriceHigh to FilterMode.HIGHEST,
        )
        val white = ContextCompat.getColor(requireContext(), R.color.white)
        val secondary = ContextCompat.getColor(requireContext(), R.color.text_secondary)
        val semiBold = ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_semibold)
        val medium = ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_medium)
        pills.forEach { (pill, mode) ->
            val selected = mode == activeFilter
            pill.setBackgroundResource(if (selected) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected)
            pill.setTextColor(if (selected) white else secondary)
            pill.typeface = if (selected) semiBold else medium
        }
    }

    private fun openProduct(productId: Int) {
        startActivity(Intent(requireContext(), ProductDetailActivity::class.java).apply {
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, productId)
        })
        AppleMotion.applyIosPushEnter(requireActivity())
    }

    private fun refreshAccountAvatar() {
        FormatUtils.loadAvatar(binding.ivAccountAvatar, app.session.profileImage, binding.tvAccountAvatar)
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.getMyProfile()
            if (_binding == null) return@launch
            if (res is AppResult.Success) {
                app.session.profileImage = res.data.profileImage
                FormatUtils.loadAvatar(binding.ivAccountAvatar, res.data.profileImage, binding.tvAccountAvatar)
            }
        }
    }

    private fun refreshUnreadDot() {
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.getNotifications()
            if (_binding == null) return@launch
            if (res is AppResult.Success) {
                binding.topUnreadDot.visibility = if (res.data.unreadCount > 0) View.VISIBLE else View.GONE
            }
        }
    }

    private fun loadProducts(search: String?, showSpinner: Boolean = false) {
        if (showSpinner) binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            val res = app.repository.getMarketplaceProducts(search)
            if (_binding == null) return@launch
            binding.swipeRefresh.isRefreshing = false
            when (res) {
                is AppResult.Success -> {
                    rawItems = res.data
                    val isSearching = !search.isNullOrBlank()
                    bindHeroAndFeatured(!isSearching)
                    binding.activeSearchBanner.visibility = if (isSearching) View.VISIBLE else View.GONE
                    binding.tvSearchQueryLabel.text = "Results for \"${search?.trim()}\""
                    applyFilter()
                }
                is AppResult.Error -> {
                    Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun bindHeroAndFeatured(showShowcase: Boolean) {
        if (!showShowcase || rawItems.isEmpty()) {
            heroProductId = -1
            binding.featuredSection.visibility = View.GONE
            return
        }
        val featured = rawItems.firstOrNull { it.itemName.contains("Tas Ransel", ignoreCase = true) }
            ?: rawItems.first()
        heroProductId = featured.productId
        binding.tvHeroPrice.text = FormatUtils.formatRupiah(featured.price)
        binding.tvHeroTitle.text = "${featured.itemName} · @${featured.sellerUsername}"
        FormatUtils.loadProductImage(binding.ivHeroPhoto, featured.thumbnail)

        val secondaryItems = rawItems.filter { it.productId != heroProductId }
        if (secondaryItems.isNotEmpty()) {
            binding.featuredSection.visibility = View.VISIBLE
            featuredAdapter.submitList(secondaryItems)
        } else {
            binding.featuredSection.visibility = View.GONE
        }
    }

    private fun applyFilter() {
        if (_binding == null) return
        val filtered = when (activeFilter) {
            FilterMode.UNDER_200 -> rawItems.filter { it.price <= 200_000L }
            FilterMode.LOWEST -> rawItems.sortedBy { it.price }
            FilterMode.HIGHEST -> rawItems.sortedByDescending { it.price }
            FilterMode.ALL -> {
                val nonHero = rawItems.filter { it.productId != heroProductId }
                val rotated = if (nonHero.size > 2) nonHero.drop(2) + nonHero.take(2) else nonHero
                val hero = rawItems.filter { it.productId == heroProductId }
                rotated + hero
            }
        }
        listAdapter.submitList(filtered)
        binding.tvItemCount.text = "${filtered.size} items"
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        searchJob?.cancel()
        _binding = null
    }
}
