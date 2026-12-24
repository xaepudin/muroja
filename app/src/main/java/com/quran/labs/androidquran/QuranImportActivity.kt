package com.quran.labs.androidquran

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.quran.data.model.bookmark.BookmarkData
import com.quran.labs.androidquran.presenter.QuranImportPresenter
import com.quran.labs.androidquran.ui.util.ToastCompat
import dev.zacsweers.metro.Inject

class QuranImportActivity : AppCompatActivity(), ActivityCompat.OnRequestPermissionsResultCallback {

  private var alertDialog: AlertDialog? = null

  @Inject
  lateinit var presenter: QuranImportPresenter

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val quranApp = application as QuranApplication
    quranApp.applicationComponent.inject(this)
    setTitle(R.string.prefs_import_title)
    val root = FrameLayout(this).apply {
      setBackgroundColor(ContextCompat.getColor(this@QuranImportActivity, R.color.surface))
      addView(
        ProgressBar(this@QuranImportActivity).apply {
          indeterminateTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this@QuranImportActivity, R.color.accent_navy_gold)
          )
        },
        FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.WRAP_CONTENT,
          ViewGroup.LayoutParams.WRAP_CONTENT,
          Gravity.CENTER
        )
      )
    }
    setContentView(root)
  }

  override fun onResume() {
    super.onResume()
    presenter.bind(this)
  }

  override fun onPause() {
    presenter.unbind(this)
    super.onPause()
  }

  override fun onDestroy() {
    presenter.unbind(this)
    if (isFinishing) {
      presenter.onActivityFinished()
    }
    alertDialog?.dismiss()
    alertDialog = null
    super.onDestroy()
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray
  ) {
    presenter.onPermissionsResult(requestCode, grantResults)
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
  }

  fun isShowingDialog(): Boolean = alertDialog?.isShowing == true

  fun showImportConfirmationDialog(bookmarkData: BookmarkData) {
    val collectionCount = if (bookmarkData.collections.isNotEmpty()) {
      bookmarkData.collections.size
    } else {
      bookmarkData.tags.size
    }
    val baseMessage = if (bookmarkData.hifzEntries.isNotEmpty()) {
      getString(
        R.string.import_data_and_merge_with_hifz,
        bookmarkData.bookmarks.size,
        collectionCount,
        bookmarkData.hifzEntries.size
      )
    } else if (bookmarkData.readingBookmarks.isNotEmpty()) {
      getString(
        R.string.import_data_with_reading_bookmarks,
        bookmarkData.bookmarks.size,
        collectionCount
      )
    } else {
      getString(
        R.string.import_data_and_merge,
        bookmarkData.bookmarks.size,
        collectionCount
      )
    }
    val extraLines = buildList {
      if (bookmarkData.ayahNotes.isNotEmpty()) {
        add(
          resources.getQuantityString(
            R.plurals.notes_import_summary,
            bookmarkData.ayahNotes.size,
            bookmarkData.ayahNotes.size
          )
        )
      }
      val khatam = bookmarkData.khatamPlan
      if (khatam != null && khatam.isActive) {
        add(getString(R.string.import_khatam_summary, khatam.currentPage))
      }
    }
    val dialogMessage = if (extraLines.isNotEmpty()) {
      "$baseMessage\n${extraLines.joinToString("\n")}"
    } else {
      baseMessage
    }
    val builder = AlertDialog.Builder(this).apply {
      setTitle(R.string.prefs_import_title)
      setMessage(dialogMessage)
      setPositiveButton(R.string.import_data) { _, _ ->
        presenter.importData(bookmarkData)
      }
      setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
      setOnCancelListener { finish() }
    }
    alertDialog = builder.show()
  }

  fun showImportComplete() {
    ToastCompat.makeText(this, R.string.import_successful, Toast.LENGTH_LONG).show()
    finish()
  }

  fun showError() {
    showErrorInternal(R.string.import_data_error)
  }

  fun showPermissionsError() {
    showErrorInternal(R.string.import_data_permissions_error)
  }

  private fun showErrorInternal(@StringRes messageId: Int) {
    val builder = AlertDialog.Builder(this).apply {
      setTitle(R.string.prefs_import_title)
      setMessage(messageId)
      setPositiveButton(android.R.string.ok) { _, _ -> finish() }
      setOnCancelListener { finish() }
    }
    alertDialog = builder.show()
  }
}
