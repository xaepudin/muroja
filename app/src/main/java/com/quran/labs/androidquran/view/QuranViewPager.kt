package com.quran.labs.androidquran.view

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.viewpager.widget.ViewPager

class QuranViewPager : ViewPager {

  private var hardwareLayersActive = false

  constructor(context: Context) : super(context) {
    initSmoothPaging()
  }

  constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
    initSmoothPaging()
  }

  private fun initSmoothPaging() {
    addOnPageChangeListener(object : SimpleOnPageChangeListener() {
      override fun onPageScrollStateChanged(state: Int) {
        val scrolling = state != SCROLL_STATE_IDLE
        setChildrenHardwareLayers(scrolling)
        updateFrameRateCategory(scrolling)
      }
    })
  }

  private fun setChildrenHardwareLayers(enabled: Boolean) {
    if (hardwareLayersActive == enabled) return
    hardwareLayersActive = enabled
    val layerType = if (enabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE
    for (i in 0 until childCount) {
      val child = getChildAt(i)
      if (child.layerType != layerType) {
        child.setLayerType(layerType, null)
      }
    }
  }

  private fun updateFrameRateCategory(high: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      requestedFrameRate = if (high) {
        REQUESTED_FRAME_RATE_CATEGORY_HIGH
      } else {
        REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
      }
    }
  }

  override fun onDetachedFromWindow() {
    setChildrenHardwareLayers(false)
    updateFrameRateCategory(false)
    super.onDetachedFromWindow()
  }

  override fun onTouchEvent(ev: MotionEvent): Boolean {
    return try {
      super.onTouchEvent(ev)
    } catch (e: IllegalArgumentException) {
      false
    }
  }
}
