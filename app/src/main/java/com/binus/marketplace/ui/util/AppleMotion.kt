package com.binus.marketplace.ui.util

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.binus.marketplace.R

object AppleMotion {
    private const val PRESSED_SCALE = 0.965f
    private const val STIFFNESS = 600f

    @SuppressLint("ClickableViewAccessibility")
    fun applyPressSpring(view: View, pressedScale: Float = PRESSED_SCALE) {
        val springX = SpringAnimation(view, DynamicAnimation.SCALE_X, 1f).apply {
            spring = SpringForce(1f).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY).setStiffness(STIFFNESS)
        }
        val springY = SpringAnimation(view, DynamicAnimation.SCALE_Y, 1f).apply {
            spring = SpringForce(1f).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY).setStiffness(STIFFNESS)
        }

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    springX.animateToFinalPosition(pressedScale)
                    springY.animateToFinalPosition(pressedScale)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    springX.animateToFinalPosition(1f)
                    springY.animateToFinalPosition(1f)
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                }
            }
            false
        }
    }

    fun registerIosPushTransitions(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_OPEN,
                R.anim.ios_push_enter,
                R.anim.ios_push_exit,
            )
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                R.anim.ios_pop_enter,
                R.anim.ios_pop_exit,
            )
        }
    }

    fun applyIosPushEnter(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_push_enter, R.anim.ios_push_exit)
        }
    }

    fun applyIosPopExit(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_pop_enter, R.anim.ios_pop_exit)
        }
    }

    fun registerIosModalTransitions(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_OPEN,
                R.anim.ios_modal_enter,
                R.anim.ios_modal_stay,
            )
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                R.anim.ios_modal_return,
                R.anim.ios_modal_exit,
            )
        }
    }

    fun applyIosModalEnter(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_modal_enter, R.anim.ios_modal_stay)
        }
    }

    fun applyIosModalExit(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(R.anim.ios_modal_return, R.anim.ios_modal_exit)
        }
    }
}
