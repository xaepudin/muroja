package com.quran.labs.androidquran.presenter

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.annotation.VisibleForTesting
import androidx.core.app.ActivityCompat
import com.quran.data.di.AppScope
import com.quran.data.model.bookmark.BookmarkData
import com.quran.labs.androidquran.QuranImportActivity
import com.quran.labs.androidquran.model.bookmark.BookmarkImportExportModel
import com.quran.labs.androidquran.service.util.PermissionUtil.canRequestWriteExternalStoragePermission
import com.quran.labs.androidquran.service.util.PermissionUtil.haveWriteExternalStoragePermission
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.mobile.di.qualifier.ApplicationContext
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.observers.DisposableMaybeObserver
import io.reactivex.rxjava3.schedulers.Schedulers
import okio.BufferedSource
import okio.buffer
import okio.source
import timber.log.Timber
import java.io.FileInputStream

@SingleIn(AppScope::class)
class QuranImportPresenter @Inject internal constructor(
  @param:ApplicationContext private val appContext: Context,
  private val bookmarkImportExportModel: BookmarkImportExportModel,
  private val contentResolverOps: ContentResolverOps
) : Presenter<QuranImportActivity> {
  private val compositeDisposable = CompositeDisposable()

  private var requestingPermissions = false
  private var pendingPermissionsError = false
  private var importObservable: Observable<Boolean>? = null
  private var currentActivity: QuranImportActivity? = null

  private fun handleIntent(intent: Intent) {
    requestingPermissions = false
    if (importObservable == null) {
      @Suppress("DEPRECATION")
      val uri = intent.data ?: intent.extras?.getParcelable(Intent.EXTRA_STREAM) as? Uri
      if (uri != null) {
        parseIntentUri(uri)
      } else {
        currentActivity?.showError()
      }
    } else {
      subscribeToImportData()
    }
  }

  fun importData(data: BookmarkData) {
    importObservable = bookmarkImportExportModel.importBookmarksObservable(data)
    subscribeToImportData()
  }

  fun onPermissionsResult(requestCode: Int, grantResults: IntArray) {
    if (requestCode == REQUEST_WRITE_TO_SDCARD_PERMISSIONS) {
      requestingPermissions = false
      val granted = grantResults.size == 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED
      val activity = currentActivity
      if (activity != null) {
        if (granted) {
          handleIntent(activity.intent)
        } else {
          activity.showPermissionsError()
        }
      } else if (!granted) {
        pendingPermissionsError = true
      }
    }
  }

  fun onActivityFinished() {
    requestingPermissions = false
    pendingPermissionsError = false
    importObservable = null
    compositeDisposable.clear()
  }

  private fun subscribeToImportData() {
    val observable = importObservable
    if (observable != null) {
      compositeDisposable.add(
        observable
          .observeOn(AndroidSchedulers.mainThread())
          .subscribe(
            {
              importObservable = null
              currentActivity?.showImportComplete()
            },
            { error ->
              Timber.e(error, "Failed to import backup data")
              importObservable = null
              currentActivity?.showError()
            }
          )
      )
    }
  }

  private fun parseIntentUri(uri: Uri) {
    val sourceMaybe = parseExternalFile(uri)
      .onErrorResumeNext { parseUri(uri) }
      .switchIfEmpty(parseUri(uri))
    compositeDisposable.add(
      getBookmarkDataObservable(sourceMaybe)
        .observeOn(AndroidSchedulers.mainThread())
        .subscribeWith(object : DisposableMaybeObserver<BookmarkData>() {
          override fun onSuccess(bookmarkData: BookmarkData) {
            currentActivity?.showImportConfirmationDialog(bookmarkData)
          }

          override fun onError(e: Throwable) {
            Timber.e(e, "Failed to parse backup URI: %s", uri)
            if (currentActivity != null) {
              if (shouldFallbackToExternalStoragePermission(uri)) {
                handleExternalStorageFile(uri)
              } else {
                currentActivity?.showError()
              }
            }
          }

          override fun onComplete() {
            if (currentActivity != null) {
              if (shouldFallbackToExternalStoragePermission(uri)) {
                handleExternalStorageFile(uri)
              } else {
                currentActivity?.showError()
              }
            }
          }
        })
    )
  }

  private fun shouldFallbackToExternalStoragePermission(uri: Uri): Boolean {
    return uri.scheme.equals("file", ignoreCase = true) &&
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
  }

  private fun handleExternalStorageFile(uri: Uri) {
    val activity = currentActivity
    if (haveWriteExternalStoragePermission(appContext)) {
      handleExternalStorageFileInternal(uri)
    } else if (activity != null) {
      requestingPermissions = true
      if (canRequestWriteExternalStoragePermission(activity)) {
        QuranSettings.getInstance(appContext).setSdcardPermissionsDialogPresented()
        ActivityCompat.requestPermissions(
          activity,
          arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
          REQUEST_WRITE_TO_SDCARD_PERMISSIONS
        )
      } else {
        requestingPermissions = false
        activity.showPermissionsError()
      }
    }
  }

  private fun handleExternalStorageFileInternal(uri: Uri) {
    compositeDisposable.add(
      getBookmarkDataObservable(parseExternalFile(uri))
        .observeOn(AndroidSchedulers.mainThread())
        .subscribeWith(object : DisposableMaybeObserver<BookmarkData>() {
          override fun onSuccess(bookmarkData: BookmarkData) {
            currentActivity?.showImportConfirmationDialog(bookmarkData)
          }

          override fun onError(e: Throwable) {
            Timber.e(e, "Failed to parse external storage backup URI: %s", uri)
            currentActivity?.showError()
          }

          override fun onComplete() {
            currentActivity?.showError()
          }
        })
    )
  }

  private fun getBookmarkDataObservable(source: Maybe<BufferedSource>): Maybe<BookmarkData> {
    return source
      .flatMap { bufferedSource: BufferedSource ->
        bookmarkImportExportModel.readBookmarks(bufferedSource).toMaybe()
      }
      .subscribeOn(Schedulers.io())
  }

  @VisibleForTesting
  fun parseUri(uri: Uri): Maybe<BufferedSource> {
    return Maybe.defer {
      val pfd = contentResolverOps.openFileDescriptor(uri, "r")
      if (pfd != null) {
        val fd = pfd.fileDescriptor
        return@defer Maybe.just(
          FileInputStream(
            fd
          ).source().buffer()
        )
      }
      Maybe.empty()
    }
  }

  @VisibleForTesting
  fun parseExternalFile(uri: Uri): Maybe<BufferedSource> {
    return Maybe.defer {
      val stream = contentResolverOps.openInputStream(uri)
      if (stream != null) {
        return@defer Maybe.just(
          stream.source().buffer()
        )
      }
      Maybe.empty()
    }
  }

  override fun bind(what: QuranImportActivity) {
    currentActivity = what
    if (pendingPermissionsError) {
      pendingPermissionsError = false
      what.showPermissionsError()
      return
    }
    if (!what.isShowingDialog() && !requestingPermissions) {
      handleIntent(what.intent)
    }
  }

  override fun unbind(what: QuranImportActivity) {
    if (what == currentActivity) {
      currentActivity = null
      compositeDisposable.clear()
    }
  }

  companion object {
    private const val REQUEST_WRITE_TO_SDCARD_PERMISSIONS = 1
  }
}
