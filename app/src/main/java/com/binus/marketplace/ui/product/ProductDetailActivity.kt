package com.binus.marketplace.ui.product

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.binus.marketplace.BmartApp
import com.binus.marketplace.R
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.data.ProductDetail
import com.binus.marketplace.databinding.ActivityProductDetailBinding
import com.binus.marketplace.databinding.DialogContactSellerBinding
import com.binus.marketplace.ui.adapters.CommentAdapter
import com.binus.marketplace.ui.adapters.ImageSliderAdapter
import com.binus.marketplace.ui.util.AppleMotion
import com.binus.marketplace.ui.util.FormatUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch

class ProductDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProductDetailBinding
    private val app by lazy { application as BmartApp }

    private val sliderAdapter = ImageSliderAdapter()
    private val commentAdapter = CommentAdapter()
    private var productId: Int = -1
    private var currentDetail: ProductDetail? = null
    private val thumbCards = mutableListOf<MaterialCardView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppleMotion.registerIosPushTransitions(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        productId = intent.getIntExtra(EXTRA_PRODUCT_ID, -1)
        if (productId <= 0) {
            finish()
            return
        }

        applyInsets()
        setupGlassControls()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnShare.setOnClickListener { shareListing() }
        binding.btnQuickContact.setOnClickListener { openContactSheet() }
        binding.vpImages.adapter = sliderAdapter
        binding.vpImages.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val total = sliderAdapter.itemCount.coerceAtLeast(1)
                binding.tvImageCounter.text = "${position + 1} / $total"
                highlightThumb(position)
            }
        })

        binding.rvComments.layoutManager = LinearLayoutManager(this)
        binding.rvComments.adapter = commentAdapter

        binding.btnEdit.setOnClickListener { openEdit() }
        binding.btnMarkSold.setOnClickListener { confirmMarkSold() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
        binding.btnSendComment.setOnClickListener { postComment() }
        binding.etComment.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val len = s?.length ?: 0
                binding.tvCharCounter.text = "$len / 500"
                val color = if (len >= 480) R.color.danger else R.color.text_muted
                binding.tvCharCounter.setTextColor(ContextCompat.getColor(this@ProductDetailActivity, color))
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        binding.btnCallSeller.setOnClickListener { openContactSheet() }
        binding.floatingContactPill.setOnClickListener {
            val detail = currentDetail ?: return@setOnClickListener
            if (detail.seller.userId == app.session.userId) {
                openEdit()
            } else {
                openContactSheet()
            }
        }

        AppleMotion.applyPressSpring(binding.glassBackBlur, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.glassShareBlur, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.glassQuickContactBlur, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.btnCallSeller, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.btnSendComment, pressedScale = 0.90f)
        AppleMotion.applyPressSpring(binding.floatingContactPill, pressedScale = 0.94f)
    }

    private fun applyInsets() {
        val baseTop = binding.detailTopBar.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.detailTopBar) { v, insets ->
            val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, baseTop + statusTop, v.paddingRight, v.paddingBottom)
            insets
        }
        val baseBottom = binding.floatingCtaWrapper.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.floatingCtaWrapper) { v, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, baseBottom + navBottom)
            insets
        }
    }

    private fun openEdit() {
        startActivity(Intent(this, CreateEditProductActivity::class.java).apply {
            putExtra(CreateEditProductActivity.EXTRA_PRODUCT_ID, productId)
        })
        AppleMotion.applyIosModalEnter(this)
    }

    override fun finish() {
        super.finish()
        AppleMotion.applyIosPopExit(this)
    }

    private fun shareListing() {
        val detail = currentDetail ?: return
        val shareText = "${detail.itemName} — ${FormatUtils.formatRupiah(detail.price)} di BINUS Marketplace (@${detail.seller.username})"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share Listing"))
    }

    private fun setupGlassControls() {
        listOf(binding.glassBackBlur, binding.glassShareBlur, binding.glassQuickContactBlur, binding.glassCounterBlur).forEach { blur ->
            blur.outlineProvider = ViewOutlineProvider.BACKGROUND
            blur.clipToOutline = true
            blur.setupWith(binding.detailBlurTarget)
                .setBlurRadius(18f)
        }
    }

    override fun onResume() {
        super.onResume()
        loadDetail()
    }

    private fun loadDetail() {
        lifecycleScope.launch {
            when (val res = app.repository.getProductDetail(productId)) {
                is AppResult.Success -> bindDetail(res.data)
                is AppResult.Error -> {
                    Toast.makeText(this@ProductDetailActivity, res.message, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun bindDetail(detail: ProductDetail) {
        currentDetail = detail
        binding.tvEyebrowMeta.text = "BINUS Campus · Listed by @${detail.seller.username}"
        binding.tvTitle.text = detail.itemName
        binding.tvPrice.text = FormatUtils.formatRupiah(detail.price)
        binding.tvStatusPill.text = if (detail.isSold) "Sold" else "Available"
        binding.tvCreatedAt.text = FormatUtils.formatShortDate(detail.createdAt).substringBefore(" ")
        binding.tvSellerTag.text = "@${detail.seller.username}"
        binding.tvDescription.text = detail.description
        binding.tvSoldBadge.visibility = if (detail.isSold) View.VISIBLE else View.GONE

        val imageList = detail.images.map { it.imageData }
        sliderAdapter.submitList(imageList)
        binding.tvImageCounter.text = "1 / ${imageList.size.coerceAtLeast(1)}"
        binding.glassCounterBlur.visibility = if (imageList.size > 1) View.VISIBLE else View.GONE
        buildThumbStrip(imageList)

        val seller = detail.seller
        binding.tvSellerAvatar.text = seller.firstName.firstOrNull()?.uppercase() ?: "U"
        FormatUtils.loadAvatar(binding.ivSellerAvatar, seller.profileImage, binding.tvSellerAvatar)
        binding.tvSellerName.text = "${seller.firstName} ${seller.lastName}"
        binding.tvSellerLastActive.text = "Active ${FormatUtils.formatShortDate(seller.lastActive)}"
        binding.tvSellerPhone.text = seller.phoneNumber
        binding.tvSellerAddress.text = seller.address

        val isOwner = seller.userId == app.session.userId
        binding.ownerActionsRow.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.sellerSection.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.glassQuickContactBlur.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.btnMarkSold.isEnabled = !detail.isSold
        binding.btnMarkSold.text = if (detail.isSold) "Sold" else "Mark Sold"
        binding.tvFloatingCtaLabel.text = if (isOwner) "Edit Listing" else "Contact Seller"

        binding.tvCommentHeading.text = "Questions & Comments (${detail.comments.size})"
        commentAdapter.submitList(detail.comments)
        binding.tvNoComments.visibility = if (detail.comments.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun buildThumbStrip(images: List<String>) {
        binding.thumbStripContainer.removeAllViews()
        thumbCards.clear()
        if (images.isEmpty()) {
            binding.thumbStripContainer.visibility = View.GONE
            return
        }
        binding.thumbStripContainer.visibility = View.VISIBLE
        val dp = resources.displayMetrics.density
        val sizePx = (52 * dp).toInt()
        val gapPx = (5 * dp).toInt()
        val radiusPx = 14 * dp
        val strokePx = (2 * dp).toInt()
        images.take(4).forEachIndexed { index, source ->
            val card = MaterialCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    marginStart = gapPx
                    marginEnd = gapPx
                }
                radius = radiusPx
                cardElevation = 0f
                strokeWidth = if (index == 0) strokePx else 0
                strokeColor = ContextCompat.getColor(this@ProductDetailActivity, R.color.white)
                val iv = ImageView(this@ProductDetailActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                    )
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }
                FormatUtils.loadProductImage(iv, source)
                addView(iv)
                setOnClickListener {
                    binding.vpImages.setCurrentItem(index, true)
                }
            }
            thumbCards.add(card)
            binding.thumbStripContainer.addView(card)
        }
    }

    private fun highlightThumb(active: Int) {
        val strokePx = (2 * resources.displayMetrics.density).toInt()
        thumbCards.forEachIndexed { index, card ->
            card.strokeWidth = if (index == active) strokePx else 0
            card.alpha = if (index == active) 1f else 0.72f
        }
    }

    private fun confirmMarkSold() {
        AlertDialog.Builder(this)
            .setTitle("Mark as Sold")
            .setMessage("Tandai produk ini sebagai SOLD?")
            .setPositiveButton("Ya") { _, _ ->
                lifecycleScope.launch {
                    when (val res = app.repository.markAsSold(productId)) {
                        is AppResult.Success -> {
                            binding.btnMarkSold.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            Toast.makeText(this@ProductDetailActivity, res.message ?: "Produk SOLD.", Toast.LENGTH_SHORT).show()
                            loadDetail()
                        }
                        is AppResult.Error -> Toast.makeText(this@ProductDetailActivity, res.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete Product")
            .setMessage("Hapus produk ini secara permanen?")
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    when (val res = app.repository.deleteProduct(productId)) {
                        is AppResult.Success -> {
                            Toast.makeText(this@ProductDetailActivity, res.message ?: "Produk dihapus.", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        is AppResult.Error -> Toast.makeText(this@ProductDetailActivity, res.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun postComment() {
        val text = binding.etComment.text?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(this, "Komentar tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnSendComment.isEnabled = false
        lifecycleScope.launch {
            val res = app.repository.createComment(productId, text)
            binding.btnSendComment.isEnabled = true
            when (res) {
                is AppResult.Success -> {
                    binding.etComment.setText("")
                    binding.btnSendComment.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    Toast.makeText(this@ProductDetailActivity, res.message ?: "Komentar terkirim!", Toast.LENGTH_SHORT).show()
                    loadDetail()
                }
                is AppResult.Error -> Toast.makeText(this@ProductDetailActivity, res.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openContactSheet() {
        val detail = currentDetail ?: return
        val seller = detail.seller
        val dialog = BottomSheetDialog(this, R.style.GlassBottomSheetDialog)
        val sheetBinding = DialogContactSellerBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.tvSheetSellerName.text = "${seller.firstName} ${seller.lastName}"
        sheetBinding.tvSheetSellerMeta.text = "${seller.phoneNumber} · ${seller.address}"

        sheetBinding.btnSheetWhatsApp.setOnClickListener {
            dialog.dismiss()
            val normalized = seller.phoneNumber.trim().let {
                if (it.startsWith("0")) "62${it.substring(1)}" else it
            }
            val msg = Uri.encode("Halo ${seller.firstName}, apakah \"${detail.itemName}\" masih tersedia di BINUS Marketplace?")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized?text=$msg")))
        }

        sheetBinding.btnSheetCall.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${seller.phoneNumber}")))
        }

        sheetBinding.btnSheetCopy.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Seller Phone", seller.phoneNumber))
            sheetBinding.btnSheetCopy.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            Toast.makeText(this, "Nomor telepon disalin: ${seller.phoneNumber}", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
    }
}
