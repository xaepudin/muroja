package com.quran.labs.androidquran.ui.preference

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.TwoStatePreference
import androidx.recyclerview.widget.RecyclerView
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.data.ListRowDensity
import com.quran.labs.androidquran.util.QuranSettings

/**
 * Applies Muroja's main-page card aesthetic (grouped 16dp rounded surface cards, subtle hairline
 * borders & inset dividers, trailing chevrons on navigation items, and ListRowDensity spacing)
 * to any PreferenceFragmentCompat.
 *
 * Card surfaces and borders are drawn in [GroupedCardDecoration.onDraw] so dynamic preference
 * rebinds (such as async storage calculation) never lose their card background.
 */
object MurojaPreferenceStyler {

  private const val CHEVRON_TAG = "muroja_pref_chevron"

  fun apply(fragment: PreferenceFragmentCompat, recyclerView: RecyclerView) {
    val context = recyclerView.context
    fragment.setDivider(null)
    fragment.setDividerHeight(0)

    recyclerView.setBackgroundColor(ContextCompat.getColor(context, R.color.surface))
    recyclerView.clipToPadding = false
    recyclerView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
    recyclerView.itemAnimator = null

    val visiblePrefs: () -> List<Preference> = {
      val root = fragment.preferenceScreen
      if (root != null) flattenVisiblePreferences(root) else emptyList()
    }

    val restyleVisible: () -> Unit = {
      val prefs = visiblePrefs()
      for (i in 0 until recyclerView.childCount) {
        styleChild(context, recyclerView, recyclerView.getChildAt(i), prefs)
      }
      recyclerView.invalidateItemDecorations()
    }

    val decoration = GroupedCardDecoration(context, visiblePrefs)
    recyclerView.addItemDecoration(decoration)
    recyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
      override fun onChildViewAttachedToWindow(view: View) {
        styleChild(context, recyclerView, view, visiblePrefs())
      }

      override fun onChildViewDetachedFromWindow(view: View) = Unit
    })

    recyclerView.post {
      restyleVisible()
      recyclerView.adapter?.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() {
          recyclerView.post(restyleVisible)
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
          recyclerView.post(restyleVisible)
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
          recyclerView.post(restyleVisible)
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
          recyclerView.post(restyleVisible)
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
          recyclerView.post(restyleVisible)
        }
      })
    }
  }

  private fun flattenVisiblePreferences(group: PreferenceGroup): List<Preference> {
    val out = ArrayList<Preference>()
    fun walk(parent: PreferenceGroup) {
      for (i in 0 until parent.preferenceCount) {
        val pref = parent.getPreference(i)
        if (!pref.isVisible) continue
        out.add(pref)
        if (pref is PreferenceGroup) {
          walk(pref)
        }
      }
    }
    walk(group)
    return out
  }

  private fun styleChild(
    context: Context,
    recyclerView: RecyclerView,
    view: View,
    prefs: List<Preference>
  ) {
    val pos = recyclerView.getChildAdapterPosition(view)
    if (pos == RecyclerView.NO_POSITION || pos >= prefs.size) return

    val pref = prefs[pos]
    val lp = view.layoutParams as? ViewGroup.MarginLayoutParams
    val sideMarginPx = dp(context, 16)

    if (pref is PreferenceCategory) {
      view.background = null
      if (lp != null && (lp.marginStart != 0 || lp.marginEnd != 0)) {
        lp.marginStart = 0
        lp.marginEnd = 0
        view.layoutParams = lp
      }
      return
    }

    if (lp != null && (lp.marginStart != sideMarginPx || lp.marginEnd != sideMarginPx)) {
      lp.marginStart = sideMarginPx
      lp.marginEnd = sideMarginPx
      view.layoutParams = lp
    }

    // Apply ListRowDensity spacing and typography consistently with Settings hub
    val density = ListRowDensity.fromKey(QuranSettings.getInstance(context).listRowDensity)
    val minHeightDp = when (density) {
      ListRowDensity.COMPACT -> 46
      ListRowDensity.STANDARD -> 56
      ListRowDensity.COMFORTABLE -> 66
    }
    val vPadDp = when (density) {
      ListRowDensity.COMPACT -> 8
      ListRowDensity.STANDARD -> 12
      ListRowDensity.COMFORTABLE -> 16
    }
    val titleSp = when (density) {
      ListRowDensity.COMPACT -> 14f
      ListRowDensity.STANDARD -> 15f
      ListRowDensity.COMFORTABLE -> 16f
    }
    view.minimumHeight = dp(context, minHeightDp)
    val vPadPx = dp(context, vPadDp)
    view.setPaddingRelative(dp(context, 16), vPadPx, dp(context, 14), vPadPx)
    view.findViewById<TextView>(android.R.id.title)
      ?.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleSp)

    val prevIsItem = pos > 0 && prefs[pos - 1] !is PreferenceCategory
    val nextIsItem = pos + 1 < prefs.size && prefs[pos + 1] !is PreferenceCategory

    val r = dpF(context, 16)
    val topR = if (prevIsItem) 0f else r
    val bottomR = if (nextIsItem) 0f else r

    // Transparent ripple mask only; card fill & stroke are drawn cleanly by GroupedCardDecoration.
    view.background = buildRippleOnlyDrawable(context, topR, bottomR)

    val widgetFrame = view.findViewById<ViewGroup>(android.R.id.widget_frame)
    if (widgetFrame != null && pref !is TwoStatePreference && pref !is SeekBarPreference) {
      val existing = widgetFrame.findViewWithTag<ImageView>(CHEVRON_TAG)
      if (widgetFrame.childCount == 0) {
        val chevron = ImageView(context).apply {
          tag = CHEVRON_TAG
          setImageResource(R.drawable.ic_chevron_right_24)
          imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.sura_details_color))
          val size = dp(context, 20)
          layoutParams = ViewGroup.LayoutParams(size, size)
        }
        widgetFrame.addView(chevron)
        widgetFrame.visibility = View.VISIBLE
      } else if (existing != null) {
        existing.visibility = View.VISIBLE
        widgetFrame.visibility = View.VISIBLE
      }
    } else if (widgetFrame != null) {
      val existing = widgetFrame.findViewWithTag<View>(CHEVRON_TAG)
      if (existing != null) {
        widgetFrame.removeView(existing)
      }
    }
  }

  private fun buildRippleOnlyDrawable(
    context: Context,
    topRadius: Float,
    bottomRadius: Float
  ): RippleDrawable {
    val radii = floatArrayOf(
      topRadius, topRadius,
      topRadius, topRadius,
      bottomRadius, bottomRadius,
      bottomRadius, bottomRadius
    )
    val rippleColor = ContextCompat.getColor(context, R.color.ripple_dark)
    val mask = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadii = radii
      setColor(0xFFFFFFFF.toInt())
    }
    return RippleDrawable(ColorStateList.valueOf(rippleColor), null, mask)
  }

  private class GroupedCardDecoration(
    private val context: Context,
    private val visiblePrefs: () -> List<Preference>
  ) : RecyclerView.ItemDecoration() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ContextCompat.getColor(context, R.color.secondary_dark_background)
      style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ContextCompat.getColor(context, R.color.card_stroke_color)
      style = Paint.Style.STROKE
      strokeWidth = dpF(context, 1).coerceAtLeast(1f)
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ContextCompat.getColor(context, R.color.card_stroke_color)
      strokeWidth = dpF(context, 1).coerceAtLeast(1f)
    }
    private val cardRect = RectF()
    private val cornerRadius = dpF(context, 16)

    override fun getItemOffsets(
      outRect: Rect,
      view: View,
      parent: RecyclerView,
      state: RecyclerView.State
    ) {
      val prefs = visiblePrefs()
      val pos = parent.getChildAdapterPosition(view)
      if (pos == RecyclerView.NO_POSITION || pos >= prefs.size) return
      val pref = prefs[pos]
      if (pref !is PreferenceCategory) {
        val prevIsCategoryOrStart = pos == 0 || prefs[pos - 1] is PreferenceCategory
        val nextIsCategoryOrEnd = pos + 1 >= prefs.size || prefs[pos + 1] is PreferenceCategory
        if (pos == 0 && prevIsCategoryOrStart) {
          outRect.top = dp(context, 12)
        }
        if (nextIsCategoryOrEnd) {
          outRect.bottom = dp(context, 6)
        }
      }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
      val prefs = visiblePrefs()
      val count = parent.childCount
      var i = 0
      while (i < count) {
        val child = parent.getChildAt(i)
        val pos = parent.getChildAdapterPosition(child)
        if (pos == RecyclerView.NO_POSITION || pos >= prefs.size || prefs[pos] is PreferenceCategory) {
          i++
          continue
        }
        // Find contiguous run of non-category children belonging to one section card
        var groupEnd = i
        var prevPos = pos
        while (groupEnd + 1 < count) {
          val nextChild = parent.getChildAt(groupEnd + 1)
          val nextPos = parent.getChildAdapterPosition(nextChild)
          if (
            nextPos == prevPos + 1 &&
            nextPos < prefs.size &&
            prefs[nextPos] !is PreferenceCategory
          ) {
            groupEnd++
            prevPos = nextPos
          } else {
            break
          }
        }
        val firstChild = parent.getChildAt(i)
        val lastChild = parent.getChildAt(groupEnd)
        val halfStroke = strokePaint.strokeWidth / 2f
        cardRect.set(
          firstChild.left.toFloat() + halfStroke,
          firstChild.top.toFloat() + halfStroke,
          firstChild.right.toFloat() - halfStroke,
          lastChild.bottom.toFloat() - halfStroke
        )
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, fillPaint)
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, strokePaint)
        i = groupEnd + 1
      }
    }

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
      val prefs = visiblePrefs()
      val inset = dpF(context, 16)
      for (i in 0 until parent.childCount) {
        val child = parent.getChildAt(i)
        val pos = parent.getChildAdapterPosition(child)
        if (pos == RecyclerView.NO_POSITION || pos + 1 >= prefs.size) continue
        val curr = prefs[pos]
        val next = prefs[pos + 1]
        if (curr !is PreferenceCategory && next !is PreferenceCategory) {
          val y = child.bottom.toFloat()
          canvas.drawLine(
            child.left + inset,
            y,
            child.right - inset,
            y,
            dividerPaint
          )
        }
      }
    }
  }

  private fun dp(context: Context, value: Int): Int =
    (value * context.resources.displayMetrics.density).toInt()

  private fun dpF(context: Context, value: Int): Float =
    value * context.resources.displayMetrics.density
}
