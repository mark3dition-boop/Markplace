package com.binus.marketplace.ui.main

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.binus.marketplace.BmartApp
import com.binus.marketplace.R
import com.binus.marketplace.data.AppResult
import com.binus.marketplace.databinding.ActivityMainBinding
import com.binus.marketplace.ui.auth.LoginActivity
import com.binus.marketplace.ui.product.CreateEditProductActivity
import com.binus.marketplace.ui.util.AppleMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val app by lazy { application as BmartApp }

    private var selectedIndex: Int = 0
    private var highlightedIndex: Int = 0
    private var pillTranslationSpring: SpringAnimation? = null
    private var pillScaleXSpring: SpringAnimation? = null
    private var pillScaleYSpring: SpringAnimation? = null
    private var dockScaleXSpring: SpringAnimation? = null
    private var dockScaleYSpring: SpringAnimation? = null
    private var colorAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!app.session.isLoggedIn()) {
            redirectToLogin()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyDockInsets()
        setupGlassDock()
        setupLiquidGlassTabGestures()

        binding.glassAddOrb.setOnClickListener {
            startActivity(Intent(this, CreateEditProductActivity::class.java))
            AppleMotion.applyIosModalEnter(this)
        }
        AppleMotion.applyPressSpring(binding.glassAddOrb, pressedScale = 0.88f)

        selectedIndex = savedInstanceState?.getInt(KEY_TAB, 0) ?: 0
        highlightedIndex = selectedIndex
        selectTab(selectedIndex, animate = false, forceReplace = savedInstanceState == null)

        binding.tabRow.post { updateActivePill(selectedIndex, animate = false, tabDelta = 0) }
    }

    private fun applyDockInsets() {
        val baseBottom = binding.dockContainer.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.dockContainer) { v, insets ->
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, baseBottom + navBar)
            insets
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, selectedIndex)
    }

    override fun onResume() {
        super.onResume()
        if (!app.session.isLoggedIn()) {
            redirectToLogin()
            return
        }
        refreshUnreadBadge()
    }

    private fun setupGlassDock() {
        binding.glassTabBar.outlineProvider = ViewOutlineProvider.BACKGROUND
        binding.glassTabBar.clipToOutline = true
        binding.glassTabBar.setupWith(binding.blurTarget)
            .setBlurRadius(20f)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupLiquidGlassTabGestures() {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var lastX = 0f
        var lastEventTime = 0L
        var isDragging = false

        binding.tabRow.setOnTouchListener { v, event ->
            val rowWidth = v.width.toFloat()
            if (rowWidth <= 0f) return@setOnTouchListener false
            val tabWidth = rowWidth / TAB_COUNT
            val maxTx = tabWidth * (TAB_COUNT - 1)

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    lastX = event.x
                    lastEventTime = event.eventTime
                    isDragging = false

                    val touchedIdx = (event.x / tabWidth).toInt().coerceIn(0, TAB_COUNT - 1)
                    animateDockScale(1.016f)
                    animatePillScale(1.07f, 1.04f)
                    if (touchedIdx != highlightedIndex) {
                        highlightedIndex = touchedIdx
                        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        animateTabVisuals(touchedIdx, animate = true)
                        springPillTo(touchedIdx * tabWidth, stiffness = 460f, damping = 0.78f)
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!isDragging && abs(event.x - downX) > touchSlop * 0.45f) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val dt = (event.eventTime - lastEventTime).coerceAtLeast(1L)
                        val velocityPxPerMs = (event.x - lastX) / dt
                        val rawTx = event.x - (tabWidth / 2f)
                        val clampedTx = when {
                            rawTx < 0f -> rawTx * 0.22f
                            rawTx > maxTx -> maxTx + (rawTx - maxTx) * 0.22f
                            else -> rawTx
                        }

                        pillTranslationSpring?.cancel()
                        binding.glassActivePill.translationX = clampedTx

                        val speedStretch = min(abs(velocityPxPerMs) * 0.08f, 0.14f)
                        animatePillScale(1.08f + speedStretch, 1.04f - (speedStretch * 0.35f))

                        val hoveredIdx = (event.x / tabWidth).toInt().coerceIn(0, TAB_COUNT - 1)
                        if (hoveredIdx != highlightedIndex) {
                            highlightedIndex = hoveredIdx
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            animateTabVisuals(hoveredIdx, animate = true)
                            popTabIcon(hoveredIdx)
                        }
                    }
                    lastX = event.x
                    lastEventTime = event.eventTime
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val targetIdx = (event.x / tabWidth).toInt().coerceIn(0, TAB_COUNT - 1)
                    animateDockScale(1f)
                    animatePillScale(1f, 1f)
                    selectTab(targetIdx, animate = true)
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    animateDockScale(1f)
                    animatePillScale(1f, 1f)
                    highlightedIndex = selectedIndex
                    animateTabVisuals(selectedIndex, animate = true)
                    springPillTo(selectedIndex * tabWidth, stiffness = 420f, damping = 0.75f)
                    true
                }

                else -> false
            }
        }
    }

    private fun selectTab(index: Int, animate: Boolean, forceReplace: Boolean = true) {
        val previous = selectedIndex
        val changed = index != selectedIndex || forceReplace
        val tabDelta = abs(index - previous)
        selectedIndex = index
        highlightedIndex = index

        if (changed) {
            val tag = "tab_$index"
            val fm = supportFragmentManager
            val tx = fm.beginTransaction()
            for (i in 0 until TAB_COUNT) {
                if (i == index) continue
                fm.findFragmentByTag("tab_$i")?.let { if (!it.isHidden) tx.hide(it) }
            }
            val existing = fm.findFragmentByTag(tag)
            if (existing != null) {
                tx.show(existing)
            } else {
                val fragment: Fragment = when (index) {
                    0 -> MarketplaceFragment()
                    1 -> MyListingsFragment()
                    2 -> NotificationsFragment()
                    else -> ProfileFragment()
                }
                tx.add(R.id.fragmentContainer, fragment, tag)
            }
            tx.commit()
            if (animate) {
                binding.glassTabBar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                popTabIcon(index)
            }
        }

        animateTabVisuals(index, animate)
        updateActivePill(index, animate, tabDelta)
    }

    private fun tabViews(): List<Pair<ImageView, TextView>> = listOf(
        binding.icTabMarketplace to binding.tvTabMarketplace,
        binding.icTabListings to binding.tvTabListings,
        binding.icTabInbox to binding.tvTabInbox,
        binding.icTabProfile to binding.tvTabProfile,
    )

    private fun animateTabVisuals(active: Int, animate: Boolean) {
        val activeIconColor = ContextCompat.getColor(this, R.color.brand_primary)
        val activeLabelColor = ContextCompat.getColor(this, R.color.text_primary)
        val mutedColor = ContextCompat.getColor(this, R.color.text_muted)
        val semiBold = ResourcesCompat.getFont(this, R.font.plus_jakarta_semibold)
        val medium = ResourcesCompat.getFont(this, R.font.plus_jakarta_medium)
        val tabs = tabViews()

        colorAnimator?.cancel()
        if (!animate) {
            tabs.forEachIndexed { idx, (icon, label) ->
                val isSelected = idx == active
                icon.imageTintList = ColorStateList.valueOf(if (isSelected) activeIconColor else mutedColor)
                label.setTextColor(if (isSelected) activeLabelColor else mutedColor)
                label.typeface = if (isSelected) semiBold else medium
            }
            return
        }

        val startIconColors = tabs.map { (icon, _) -> icon.imageTintList?.defaultColor ?: mutedColor }
        val startLabelColors = tabs.map { (_, label) -> label.currentTextColor }
        val evaluator = ArgbEvaluator()

        tabs.forEachIndexed { idx, (_, label) ->
            label.typeface = if (idx == active) semiBold else medium
        }

        colorAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 210L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedValue as Float
                tabs.forEachIndexed { idx, (icon, label) ->
                    val targetIcon = if (idx == active) activeIconColor else mutedColor
                    val targetLabel = if (idx == active) activeLabelColor else mutedColor
                    val cIcon = evaluator.evaluate(fraction, startIconColors[idx], targetIcon) as Int
                    val cLabel = evaluator.evaluate(fraction, startLabelColors[idx], targetLabel) as Int
                    icon.imageTintList = ColorStateList.valueOf(cIcon)
                    label.setTextColor(cLabel)
                }
            }
            start()
        }
    }

    private fun popTabIcon(index: Int) {
        val icon = tabViews().getOrNull(index)?.first ?: return
        icon.scaleX = 0.84f
        icon.scaleY = 0.84f
        SpringAnimation(icon, DynamicAnimation.SCALE_X, 1f).apply {
            spring = SpringForce(1f).setDampingRatio(0.56f).setStiffness(480f)
            start()
        }
        SpringAnimation(icon, DynamicAnimation.SCALE_Y, 1f).apply {
            spring = SpringForce(1f).setDampingRatio(0.56f).setStiffness(480f)
            start()
        }
    }

    private fun updateActivePill(index: Int, animate: Boolean, tabDelta: Int) {
        val rowWidth = binding.tabRow.width
        if (rowWidth <= 0) return
        val tabWidth = rowWidth / TAB_COUNT.toFloat()
        val params = binding.glassActivePill.layoutParams
        if (params.width != tabWidth.toInt()) {
            params.width = tabWidth.toInt()
            binding.glassActivePill.layoutParams = params
        }
        val targetX = index * tabWidth
        if (!animate) {
            pillTranslationSpring?.cancel()
            binding.glassActivePill.translationX = targetX
            binding.glassActivePill.scaleX = 1f
            binding.glassActivePill.scaleY = 1f
            return
        }

        springPillTo(targetX, stiffness = 360f, damping = 0.74f)
        if (tabDelta > 0) {
            val stretchX = 1.09f + (tabDelta * 0.035f)
            binding.glassActivePill.scaleX = stretchX
            binding.glassActivePill.scaleY = 0.94f
            animatePillScale(1f, 1f, stiffness = 380f, damping = 0.68f)
        }
    }

    private fun springPillTo(targetX: Float, stiffness: Float, damping: Float) {
        val spring = pillTranslationSpring ?: SpringAnimation(
            binding.glassActivePill,
            DynamicAnimation.TRANSLATION_X,
            targetX,
        ).also { pillTranslationSpring = it }
        spring.spring = SpringForce(targetX)
            .setDampingRatio(damping)
            .setStiffness(stiffness)
        spring.animateToFinalPosition(targetX)
    }

    private fun animatePillScale(targetX: Float, targetY: Float, stiffness: Float = 480f, damping: Float = 0.72f) {
        val sx = pillScaleXSpring ?: SpringAnimation(binding.glassActivePill, DynamicAnimation.SCALE_X, targetX)
            .also { pillScaleXSpring = it }
        sx.spring = SpringForce(targetX).setDampingRatio(damping).setStiffness(stiffness)
        sx.animateToFinalPosition(targetX)

        val sy = pillScaleYSpring ?: SpringAnimation(binding.glassActivePill, DynamicAnimation.SCALE_Y, targetY)
            .also { pillScaleYSpring = it }
        sy.spring = SpringForce(targetY).setDampingRatio(damping).setStiffness(stiffness)
        sy.animateToFinalPosition(targetY)
    }

    private fun animateDockScale(target: Float) {
        val sx = dockScaleXSpring ?: SpringAnimation(binding.glassTabBar, DynamicAnimation.SCALE_X, target)
            .also { dockScaleXSpring = it }
        sx.spring = SpringForce(target).setDampingRatio(0.78f).setStiffness(520f)
        sx.animateToFinalPosition(target)

        val sy = dockScaleYSpring ?: SpringAnimation(binding.glassTabBar, DynamicAnimation.SCALE_Y, target)
            .also { dockScaleYSpring = it }
        sy.spring = SpringForce(target).setDampingRatio(0.78f).setStiffness(520f)
        sy.animateToFinalPosition(target)
    }

    fun openProfileTab() {
        if (::binding.isInitialized) {
            selectTab(3, animate = true)
        }
    }

    fun openInboxTab() {
        if (::binding.isInitialized) {
            selectTab(2, animate = true)
        }
    }

    fun refreshModeBadge() {
        // Data source mode is shown in Account settings.
    }

    fun refreshUnreadBadge() {
        if (!::binding.isInitialized) return
        lifecycleScope.launch {
            val res = app.repository.getNotifications()
            if (res is AppResult.Success) {
                val count = res.data.unreadCount
                if (count > 0) {
                    binding.tvInboxBadge.visibility = View.VISIBLE
                    binding.tvInboxBadge.text = if (count > 9) "9+" else count.toString()
                } else {
                    binding.tvInboxBadge.visibility = View.GONE
                }
            }
        }
    }

    fun redirectToLogin() {
        app.session.clearAuth()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private companion object {
        const val KEY_TAB = "selected_tab"
        const val TAB_COUNT = 4
    }
}
