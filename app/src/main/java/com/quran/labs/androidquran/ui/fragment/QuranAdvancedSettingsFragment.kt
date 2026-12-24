package com.quran.labs.androidquran.ui.fragment

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.coroutineScope
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import com.quran.labs.androidquran.BuildConfig
import com.quran.labs.androidquran.QuranAdvancedPreferenceActivity
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranImportActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.data.Constants
import com.quran.labs.androidquran.model.bookmark.BookmarkImportExportModel
import com.quran.labs.androidquran.service.util.PermissionUtil.haveWriteExternalStoragePermission
import com.quran.labs.androidquran.ui.SyncDiagnosticsActivity
import com.quran.labs.androidquran.ui.common.MurojaOptionSheet
import com.quran.labs.androidquran.ui.common.MurojaSheetOption
import com.quran.labs.androidquran.ui.preference.DataListPreference
import com.quran.labs.androidquran.ui.preference.MurojaPreferenceStyler
import com.quran.labs.androidquran.ui.util.ToastCompat.makeText
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranScreenInfo
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.labs.androidquran.util.RecordingLogTree
import com.quran.labs.androidquran.util.StorageUtils
import com.quran.labs.androidquran.util.StorageUtils.getAllStorageLocations
import dev.zacsweers.metro.Inject
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.observers.DisposableMaybeObserver
import io.reactivex.rxjava3.observers.DisposableSingleObserver
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

class QuranAdvancedSettingsFragment : PreferenceFragmentCompat() {
  private lateinit var listStoragePref: DataListPreference
  private lateinit var storageList: List<StorageUtils.Storage>
  private lateinit var appContext: Context

  private var appSize = 0
  private var isPaused = false
  private var internalSdcardLocation: String? = null
  private var dialog: Dialog? = null
  private var dismissActiveSheet: (() -> Unit)? = null
  private var exportSubscription: Disposable? = null
  private var logsSubscription: Disposable? = null

  @Inject
  lateinit var bookmarkImportExportModel: BookmarkImportExportModel

  @Inject
  lateinit var quranFileUtils: QuranFileUtils

  @Inject
  lateinit var quranScreenInfo: QuranScreenInfo

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    addPreferencesFromResource(R.xml.quran_advanced_preferences)
    val context: Context = requireActivity()
    appContext = context.applicationContext

    // field injection
    (appContext as QuranApplication).applicationComponent.inject(this)

    findPreference<Preference>("syncDiagnostics")?.apply {
      isVisible = (appContext as QuranApplication).quranSyncManager.isConfigured
      setOnPreferenceClickListener {
        startActivity(Intent(context, SyncDiagnosticsActivity::class.java))
        true
      }
    }

    val logsPref = findPreference<Preference>(Constants.PREF_LOGS)
    if (BuildConfig.DEBUG || "beta" == BuildConfig.BUILD_TYPE) {
      logsPref!!.onPreferenceClickListener =
        Preference.OnPreferenceClickListener {
          if (logsSubscription == null) {
            logsSubscription = Observable.fromIterable(Timber.forest())
              .filter { tree: Timber.Tree? -> tree is RecordingLogTree }
              .firstElement()
              .map { tree: Timber.Tree -> (tree as RecordingLogTree).getLogs() }
              .map { logs: String ->
                "${QuranUtils.getDebugInfo(appContext, quranScreenInfo)}\n\n$logs"
              }
              .subscribeOn(Schedulers.io())
              .observeOn(AndroidSchedulers.mainThread())
              .subscribeWith(object : DisposableMaybeObserver<String>() {
                override fun onSuccess(logs: String) {
                  val intent = Intent(Intent.ACTION_SEND)
                  intent.type = "message/rfc822"
                  intent.putExtra(
                    Intent.EXTRA_EMAIL,
                    arrayOf(appContext.getString(R.string.logs_email))
                  )
                  intent.putExtra(Intent.EXTRA_TEXT, logs)
                  intent.putExtra(Intent.EXTRA_SUBJECT, "Logs")
                  startActivity(
                    Intent.createChooser(
                      intent,
                      appContext.getString(R.string.prefs_send_logs_title)
                    )
                  )
                  logsSubscription = null
                }

                override fun onError(e: Throwable) {}
                override fun onComplete() {}
              })
          }
          true
        }
    } else {
      removeAdvancePreference(logsPref)
    }
    val importPref = findPreference<Preference>(Constants.PREF_IMPORT)
    importPref?.onPreferenceClickListener =
      Preference.OnPreferenceClickListener {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
          addCategory(Intent.CATEGORY_OPENABLE)
          type = "*/*"
          putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "application/*", "text/*"))
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
          startActivityForResult(intent, REQUEST_CODE_IMPORT)
        } catch (_: Exception) {
          val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "application/*", "text/*"))
          }
          startActivityForResult(fallback, REQUEST_CODE_IMPORT)
        }
        true
      }

    val exportPref = findPreference<Preference>(Constants.PREF_EXPORT)
    exportPref?.onPreferenceClickListener =
      Preference.OnPreferenceClickListener {
        showExportDestinationDialog(context, isCsv = false)
        true
      }

    val exportCSVPref = findPreference<Preference>(Constants.PREF_EXPORT_CSV)
    exportCSVPref?.onPreferenceClickListener =
      Preference.OnPreferenceClickListener {
        showExportDestinationDialog(context, isCsv = true)
        true
      }

    internalSdcardLocation = Environment.getExternalStorageDirectory().absolutePath
    listStoragePref = findPreference(getString(R.string.prefs_app_location))!!
    listStoragePref.isEnabled = false
    storageList = try {
      getAllStorageLocations(context.applicationContext)
    } catch (e: Exception) {
      Timber.d(e, "Exception while trying to get storage locations")
      emptyList()
    }

    // Hide app location pref if there is no storage option
    // except for the normal Environment.getExternalStorageDirectory
    if (storageList.size <= 1) {
      Timber.d("removing advanced settings from preferences")
      hideStorageListPref()
    } else {
      lifecycle.coroutineScope.launch {
        listStoragePref.setSummary(R.string.prefs_calculating_app_size)
        appSize = withContext(Dispatchers.IO) {
          quranFileUtils.getAppUsedSpace(appContext)
        }

        if (!isPaused) {
          loadStorageOptions(appContext)
          listStoragePref.summary =
            "${getString(R.string.prefs_app_size)} ${getString(R.string.prefs_megabytes_int, appSize)}"
        }
      }
    }
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    val view = super.onCreateView(inflater, container, savedInstanceState)
    val recyclerView = listView
    MurojaPreferenceStyler.apply(this, recyclerView)
    ViewCompat.setOnApplyWindowInsetsListener(recyclerView) { view, windowInsets ->
      val insets = windowInsets.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
      )
      val bottomPad = (20 * resources.displayMetrics.density).toInt()
      recyclerView.updateLayoutParams<ViewGroup.LayoutParams> {
        // top, left, right are handled by QuranAdvancedPreferenceActivity
        view.setPadding(0, 0, 0, insets.bottom + bottomPad)
      }

      windowInsets
    }
    return view
  }

  override fun onDisplayPreferenceDialog(preference: Preference) {
    if (preference is ListPreference) {
      val hostActivity = activity
      if (hostActivity != null) {
        dismissActiveSheet?.invoke()
        dismissActiveSheet = MurojaOptionSheet.showListPreference(hostActivity, preference)
        return
      }
    }
    super.onDisplayPreferenceDialog(preference)
  }

  private fun showExportDestinationDialog(context: Context, isCsv: Boolean) {
    val hostActivity = activity ?: return
    val options = listOf(
      MurojaSheetOption(
        title = context.getString(R.string.export_save_to_downloads),
        subtitle = context.getString(R.string.export_save_to_downloads_subtitle),
        icon = QuranIcons.ArrowCircleDown
      ),
      MurojaSheetOption(
        title = context.getString(R.string.export_choose_folder),
        subtitle = context.getString(R.string.export_choose_folder_subtitle),
        icon = QuranIcons.OpenInNew
      ),
      MurojaSheetOption(
        title = context.getString(R.string.export_share),
        subtitle = context.getString(R.string.export_share_subtitle),
        icon = QuranIcons.Share
      )
    )
    dismissActiveSheet?.invoke()
    dismissActiveSheet = MurojaOptionSheet.show(
      activity = hostActivity,
      title = context.getString(
        if (isCsv) R.string.prefs_export_csv_title else R.string.prefs_export_title
      ),
      subtitle = context.getString(
        if (isCsv) R.string.prefs_export_csv_summary else R.string.prefs_export_summary
      ),
      options = options
    ) { which ->
      dismissActiveSheet = null
      when (which) {
        0 -> exportToDownloads(context, isCsv)
        1 -> launchCreateDocumentPicker(isCsv)
        2 -> exportAndShare(context, isCsv)
      }
    }
  }

  private fun exportToDownloads(context: Context, isCsv: Boolean) {
    if (exportSubscription != null) return
    exportSubscription = bookmarkImportExportModel.exportBookmarksToDownloadsObservable(isCsv)
      .observeOn(AndroidSchedulers.mainThread())
      .subscribeWith(object : DisposableSingleObserver<String>() {
        override fun onSuccess(fileName: String) {
          exportSubscription = null
          makeText(
            appContext,
            appContext.getString(R.string.exported_to_downloads, fileName),
            Toast.LENGTH_LONG
          ).show()
        }

        override fun onError(e: Throwable) {
          Timber.e(e, "Failed to export backup to Downloads")
          exportSubscription = null
          onExportBookmarksError(context)
        }
      })
  }

  private fun launchCreateDocumentPicker(isCsv: Boolean) {
    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
      addCategory(Intent.CATEGORY_OPENABLE)
      type = if (isCsv) "text/csv" else "application/json"
      putExtra(Intent.EXTRA_TITLE, bookmarkImportExportModel.defaultExportFileName(isCsv))
    }
    startActivityForResult(
      intent,
      if (isCsv) REQUEST_CODE_EXPORT_CSV else REQUEST_CODE_EXPORT_JSON
    )
  }

  private fun exportAndShare(context: Context, isCsv: Boolean) {
    if (exportSubscription != null) return
    val observable = if (isCsv) {
      bookmarkImportExportModel.exportBookmarksCSVObservable()
    } else {
      bookmarkImportExportModel.exportBookmarksObservable()
    }
    exportSubscription = observable
      .observeOn(AndroidSchedulers.mainThread())
      .subscribeWith(object : DisposableSingleObserver<Uri>() {
        override fun onSuccess(uri: Uri) {
          onBookmarkExportSuccess(uri, context, isCsv)
          exportSubscription = null
        }

        override fun onError(e: Throwable) {
          Timber.e(e, "Failed to export backup for sharing")
          exportSubscription = null
          onExportBookmarksError(context)
        }
      })
  }

  private fun onBookmarkExportSuccess(uri: Uri, context: Context, isCsv: Boolean = false) {
    val shareIntent = createShareIntent(uri, isCsv)
    val intents = appContext.packageManager
      .queryIntentActivities(shareIntent, 0)
    if (intents.size > 1) {
      // if only one, then that is likely Quran for Android itself, so don't show
      // the chooser since it doesn't really make sense.
      context.startActivity(
        Intent.createChooser(
          shareIntent,
          context.getString(R.string.prefs_export_title)
        )
      )
    } else {
      val exportedPath = File(appContext.getExternalFilesDir(null), "backups")
      val exported = appContext.getString(
        R.string.exported_data, exportedPath.toString()
      )
      makeText(appContext, exported, Toast.LENGTH_LONG).show()
    }
  }

  private fun onExportBookmarksError(context: Context) {
    if (isAdded) {
      makeText(context, R.string.export_data_error, Toast.LENGTH_LONG).show()
    }
  }

  private fun createShareIntent(uri: Uri, isCsv: Boolean = false): Intent {
    val shareIntent = Intent(Intent.ACTION_SEND)
    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
    shareIntent.clipData = ClipData.newRawUri(null, uri)
    shareIntent.setDataAndType(uri, if (isCsv) "text/csv" else "application/json")
    return shareIntent
  }

  override fun onDestroy() {
    exportSubscription?.dispose()
    logsSubscription?.dispose()
    dialog?.dismiss()
    dismissActiveSheet?.invoke()
    dismissActiveSheet = null
    super.onDestroy()
  }

  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (resultCode != Activity.RESULT_OK) return
    val uri = data?.data ?: return
    when (requestCode) {
      REQUEST_CODE_IMPORT -> {
        val activity: Activity? = activity
        if (activity != null) {
          val intent = Intent(activity, QuranImportActivity::class.java).apply {
            setData(uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri(null, uri)
          }
          startActivity(intent)
        }
      }
      REQUEST_CODE_EXPORT_JSON, REQUEST_CODE_EXPORT_CSV -> {
        val isCsv = requestCode == REQUEST_CODE_EXPORT_CSV
        val currentContext = context ?: return
        exportSubscription?.dispose()
        exportSubscription = bookmarkImportExportModel.exportBookmarksToUriObservable(uri, isCsv)
          .observeOn(AndroidSchedulers.mainThread())
          .subscribeWith(object : DisposableSingleObserver<Uri>() {
            override fun onSuccess(savedUri: Uri) {
              exportSubscription = null
              makeText(
                appContext,
                R.string.exported_to_selected_location,
                Toast.LENGTH_LONG
              ).show()
            }

            override fun onError(e: Throwable) {
              Timber.e(e, "Failed to export backup to selected folder")
              exportSubscription = null
              onExportBookmarksError(currentContext)
            }
          })
      }
    }
  }

  private fun removeAdvancePreference(preference: Preference?) {
    if (preference != null) {
      val parent = preference.parent
        ?: findPreference<PreferenceGroup>(Constants.PREF_ADVANCED_QURAN_SETTINGS)
      parent?.removePreference(preference)
      if (parent != null && parent.key == "murojaStorageCategory") {
        val hasVisibleChild = (0 until parent.preferenceCount).any {
          parent.getPreference(it).isVisible
        }
        parent.isVisible = hasVisibleChild
      }
    }
  }

  private fun hideStorageListPref() {
    removeAdvancePreference(listStoragePref)
  }

  private fun loadStorageOptions(context: Context) {
    try {
      if (appSize == -1) {
        // sdcard is not mounted...
        hideStorageListPref()
        return
      }
      listStoragePref.setLabelsAndSummaries(context, appSize, storageList)
      val storageMap = HashMap<String, StorageUtils.Storage>(
        storageList.size
      )
      for (storage in storageList) {
        storageMap[storage.mountPoint] = storage
      }
      listStoragePref
        .setOnPreferenceChangeListener { _: Preference?, newValue: Any ->
          val context1: Context = requireActivity()
          val settings = QuranSettings.getInstance(context1)
          if (TextUtils.isEmpty(settings.appCustomLocation) && Environment.getExternalStorageDirectory() == newValue) {
            // do nothing since we're moving from empty settings to
            // the default sdcard setting, which are the same, but write it.
            return@setOnPreferenceChangeListener false
          }

          // this is called right before the preference is saved
          val newLocation = newValue as String
          val destStorage = storageMap[newLocation]
          val current = settings.appCustomLocation
          if (appSize < destStorage!!.getFreeSpace()) {
            if (current == null || current != newLocation) {
              handleMove(newLocation, destStorage)
            }
          } else {
            makeText(
              context1,
              getString(
                R.string.prefs_no_enough_space_to_move_files
              ),
              Toast.LENGTH_LONG
            ).show()
          }
          false
        }
      listStoragePref.isEnabled = true
    } catch (e: Exception) {
      Timber.e(e, "error loading storage options")
      hideStorageListPref()
    }
  }

  private fun requestExternalStoragePermission(newLocation: String) {
    val activity: Activity? = activity
    if (activity is QuranAdvancedPreferenceActivity) {
      activity
        .requestWriteExternalSdcardPermission(newLocation)
    }
  }

  private fun handleMove(newLocation: String, storageLocation: StorageUtils.Storage?) {
    if (newLocation == internalSdcardLocation) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        // on Android Q (not really "above" since we don't show the option above),
        // warn if the person tries to use the /sdcard path.
        showScopedStorageConfirmation(newLocation, storageLocation)
      } else {
        // otherwise just copy
        moveFiles(newLocation, storageLocation)
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      // don't warn for using Android app directories on Q and above
      moveFiles(newLocation, storageLocation)
    } else {
      // but on older versions, warn
      showKitKatConfirmation(newLocation, storageLocation)
    }
  }

  private fun showScopedStorageConfirmation(
    newLocation: String,
    storageLocation: StorageUtils.Storage?
  ) {
    showConfirmation(newLocation, storageLocation, R.string.scoped_storage_message)
  }

  private fun showKitKatConfirmation(
    newLocation: String,
    storageLocation: StorageUtils.Storage?
  ) {
    showConfirmation(newLocation, storageLocation, R.string.kitkat_external_message)
  }

  private fun showConfirmation(
    newLocation: String,
    storageLocation: StorageUtils.Storage?,
    @StringRes message: Int
  ) {
    val context: Context? = activity
    if (context != null) {
      val b = AlertDialog.Builder(context)
        .setTitle(R.string.warning)
        .setMessage(message)
        .setPositiveButton(R.string.dialog_ok) { currentDialog: DialogInterface, _: Int ->
          moveFiles(newLocation, storageLocation)
          currentDialog.dismiss()
          dialog = null
        }
        .setNegativeButton(com.quran.mobile.common.ui.core.R.string.cancel) { currentDialog: DialogInterface, _: Int ->
          currentDialog.dismiss()
          dialog = null
        }
      val dialog = b.create()
      dialog.show()
      this.dialog = dialog
    }
  }

  private fun moveFiles(newLocation: String, storageLocation: StorageUtils.Storage?) {
    val context = context
    if (context != null) {
      if (storageLocation!!.doesRequirePermission() &&
        !haveWriteExternalStoragePermission(context)
      ) {
        requestExternalStoragePermission(newLocation)
      } else {
        moveFiles(newLocation)
      }
    }
  }

  fun moveFiles(newLocation: String) {
    val context = context
    if (context != null) {
      lifecycle.coroutineScope.launch {
        val progressView = LayoutInflater.from(context).inflate(R.layout.migration_upgrade, null)
        progressView.findViewById<TextView>(R.id.progress_message)?.setText(
          R.string.prefs_copying_app_files
        )
        val progressDialog = AlertDialog.Builder(context)
          .setView(progressView)
          .setCancelable(false)
          .create()
        progressDialog.show()
        dialog = progressDialog

        val result = withContext(Dispatchers.IO) {
          quranFileUtils.moveAppFiles(appContext, newLocation)
        }

        if (!isPaused) {
          dialog?.dismiss()
          if (result) {
            val quranSettings = QuranSettings.getInstance(appContext)
            quranSettings.appCustomLocation = newLocation
            listStoragePref.value = newLocation
          } else {
            makeText(
              appContext,
              getString(R.string.prefs_err_moving_app_files),
              Toast.LENGTH_LONG
            ).show()
          }
          dialog = null
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    isPaused = false
  }

  override fun onPause() {
    isPaused = true
    super.onPause()
  }

  companion object {
    private const val REQUEST_CODE_IMPORT = 1
    private const val REQUEST_CODE_EXPORT_JSON = 2
    private const val REQUEST_CODE_EXPORT_CSV = 3
  }
}
