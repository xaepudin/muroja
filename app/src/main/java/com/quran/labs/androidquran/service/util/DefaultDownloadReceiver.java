package com.quran.labs.androidquran.service.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.quran.labs.androidquran.R;
import com.quran.labs.androidquran.service.QuranDownloadService;
import com.quran.labs.androidquran.util.QuranUtils;

import java.lang.ref.WeakReference;
import java.text.DecimalFormat;

public class DefaultDownloadReceiver extends BroadcastReceiver {

  private final int mDownloadType;
  private SimpleDownloadListener mListener;
  private AlertDialog mProgressDialog;
  private TextView mProgressTitleView;
  private TextView mProgressMessageView;
  private TextView mProgressPercentView;
  private ProgressBar mProgressBar;
  private final Context mContext;
  private boolean mDidReceiveBroadcast;
  private boolean mCanCancelDownload;

  private static class DownloadReceiverHandler extends Handler {
    private final WeakReference<DefaultDownloadReceiver> mReceiverRef;

    public DownloadReceiverHandler(DefaultDownloadReceiver receiver) {
      mReceiverRef = new WeakReference<>(receiver);
    }

    @Override
    public void handleMessage(Message msg) {
      final DefaultDownloadReceiver receiver = mReceiverRef.get();
      if (receiver == null || receiver.mListener == null) {
        return;
      }

      Intent intent = (Intent) msg.obj;
      String state = intent.getStringExtra(
          QuranDownloadNotifier.ProgressIntent.STATE);
      switch (state) {
        case QuranDownloadNotifier.ProgressIntent.STATE_SUCCESS:
          receiver.dismissDialog();
          receiver.mListener.handleDownloadSuccess();
          break;
        case QuranDownloadNotifier.ProgressIntent.STATE_ERROR: {
          int msgId = ServiceIntentHelper.
              getErrorResourceFromDownloadIntent(intent, true);
          receiver.dismissDialog();
          receiver.mListener.handleDownloadFailure(msgId);
          break;
        }
        case QuranDownloadNotifier.ProgressIntent.STATE_DOWNLOADING: {
          int progress = intent.getIntExtra(
              QuranDownloadNotifier.ProgressIntent.PROGRESS, -1);
          long downloadedSize = intent.getLongExtra(
              QuranDownloadNotifier.ProgressIntent.DOWNLOADED_SIZE, -1);
          long totalSize = intent.getLongExtra(
              QuranDownloadNotifier.ProgressIntent.TOTAL_SIZE, -1);
          int sura = intent.getIntExtra(QuranDownloadNotifier.ProgressIntent.SURA, -1);
          int ayah = intent.getIntExtra(QuranDownloadNotifier.ProgressIntent.AYAH, -1);
          if (receiver.mListener instanceof DownloadListener) {
            ((DownloadListener) receiver.mListener).updateDownloadProgress(progress,
                downloadedSize, totalSize);
          } else {
            receiver.updateDownloadProgress(progress, downloadedSize, totalSize, sura, ayah);
          }
          break;
        }
        case QuranDownloadNotifier.ProgressIntent.STATE_PROCESSING: {
          int progress = intent.getIntExtra(
              QuranDownloadNotifier.ProgressIntent.PROGRESS, -1);
          int processedFiles = intent.getIntExtra(
              QuranDownloadNotifier.ProgressIntent.PROCESSED_FILES, 0);
          int totalFiles = intent.getIntExtra(
              QuranDownloadNotifier.ProgressIntent.TOTAL_FILES, 0);
          if (receiver.mListener instanceof DownloadListener) {
            ((DownloadListener) receiver.mListener).updateProcessingProgress(progress,
                processedFiles, totalFiles);
          } else {
            receiver.updateProcessingProgress(progress, processedFiles, totalFiles);
          }
          break;
        }
        case QuranDownloadNotifier.ProgressIntent
            .STATE_ERROR_WILL_RETRY: {
          int msgId = ServiceIntentHelper.
              getErrorResourceFromDownloadIntent(intent, true);
          if (receiver.mListener instanceof DownloadListener) {
            ((DownloadListener) receiver.mListener)
                .handleDownloadTemporaryError(msgId);
          } else {
            receiver.handleNonFatalError(msgId);
          }
          break;
        }
      }
    }
  }

  private final Handler mHandler;

  public DefaultDownloadReceiver(Context context, int downloadType) {
    mContext = context;
    mDownloadType = downloadType;
    mHandler = new DownloadReceiverHandler(this);
  }

  public void setCanCancelDownload(boolean canCancel) {
    mCanCancelDownload = canCancel;
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    if (intent == null) {
      return;
    }
    int type = intent.getIntExtra(
        QuranDownloadNotifier.ProgressIntent.DOWNLOAD_TYPE,
        QuranDownloadService.DOWNLOAD_TYPE_UNDEF);
    String state = intent.getStringExtra(
        QuranDownloadNotifier.ProgressIntent.STATE);

    if (mDownloadType != type || state == null) {
      return;
    }

    mDidReceiveBroadcast = true;
    Message msg = mHandler.obtainMessage();
    msg.obj = intent;

    // only care about the latest download progress
    mHandler.removeCallbacksAndMessages(null);

    // send the message at the front of the queue
    mHandler.sendMessageAtFrontOfQueue(msg);
  }

  private void dismissDialog() {
    if (mProgressDialog != null) {
      try {
        mProgressDialog.dismiss();
      } catch (Exception e) {
        // no op
      }
      mProgressDialog = null;
      mProgressTitleView = null;
      mProgressMessageView = null;
      mProgressPercentView = null;
      mProgressBar = null;
    }
  }

  public boolean didReceiveBroadcast() {
    return mDidReceiveBroadcast;
  }

  private void makeAndShowProgressDialog() {
    makeProgressDialog();
    if (mProgressDialog != null) {
      mProgressDialog.show();
    }
  }

  private void makeProgressDialog() {
    if (mProgressDialog == null) {
      View contentView = LayoutInflater.from(mContext)
          .inflate(R.layout.dialog_download_progress, null);
      mProgressTitleView = contentView.findViewById(R.id.download_dialog_title);
      mProgressMessageView = contentView.findViewById(R.id.download_dialog_message);
      mProgressPercentView = contentView.findViewById(R.id.download_dialog_percent);
      mProgressBar = contentView.findViewById(R.id.download_dialog_progress);

      AlertDialog.Builder builder = new AlertDialog.Builder(mContext, R.style.QuranDialogTheme)
          .setView(contentView)
          .setCancelable(mCanCancelDownload);
      if (mCanCancelDownload) {
        builder.setOnCancelListener(dialog -> cancelDownload());
        builder.setNegativeButton(
            com.quran.mobile.common.ui.core.R.string.cancel,
            (dialog, which) -> cancelDownload());
      }
      mProgressDialog = builder.create();
      mProgressDialog.setCanceledOnTouchOutside(false);
    }
  }

  private void setProgressState(boolean indeterminate, int progress) {
    if (mProgressBar != null) {
      mProgressBar.setIndeterminate(indeterminate);
      if (!indeterminate) {
        mProgressBar.setMax(100);
        mProgressBar.setProgress(Math.max(0, Math.min(100, progress)));
      }
    }
    if (mProgressPercentView != null) {
      if (indeterminate) {
        mProgressPercentView.setVisibility(View.GONE);
      } else {
        int clamped = Math.max(0, Math.min(100, progress));
        mProgressPercentView.setText(QuranUtils.getLocalizedNumber(clamped) + "%");
        mProgressPercentView.setVisibility(View.VISIBLE);
      }
    }
  }

  private void setProgressMessage(String message) {
    if (mProgressMessageView != null) {
      mProgressMessageView.setText(message);
    }
  }

  private void cancelDownload() {
    Intent i = new Intent(mContext, QuranDownloadService.class);
    i.setAction(QuranDownloadService.ACTION_CANCEL_DOWNLOADS);
    mContext.startService(i);
  }

  private void updateDownloadProgress(int progress,
      long downloadedSize, long totalSize, int currentSura, int currentAyah) {
    if (mProgressDialog == null) {
      makeAndShowProgressDialog();
    }
    if (mProgressDialog != null) {
      if (!mProgressDialog.isShowing()) {
        mProgressDialog.show();
      }
      if (mProgressTitleView != null) {
        mProgressTitleView.setText(com.quran.mobile.common.download.R.string.downloading);
      }
      if (progress == -1) {
        int titleId = com.quran.mobile.common.download.R.string.downloading;
        setProgressState(true, 0);
        setProgressMessage(mContext.getString(titleId));
        return;
      }

      setProgressState(false, progress);

      DecimalFormat df = new DecimalFormat("###.00");
      int mb = 1024 * 1024;
      String downloaded = mContext.getString(R.string.prefs_megabytes_str,
          df.format((1.0 * downloadedSize / mb)));
      String total = mContext.getString(R.string.prefs_megabytes_str,
          df.format((1.0 * totalSize / mb)));

      String message;
      if (currentSura < 1) {
        message = String.format(
            mContext.getString(com.quran.mobile.feature.downloadmanager.R.string.download_progress),
            downloaded, total);
      } else if (currentAyah <= 0) {
        message = String.format(
            mContext.getString(com.quran.mobile.feature.downloadmanager.R.string.download_sura_progress),
            downloaded, total, currentSura);
      } else {
        message = String.format(mContext.getString(com.quran.mobile.feature.downloadmanager.R.string.download_sura_ayah_progress),
            currentSura, currentAyah);
      }
      setProgressMessage(message);
    }
  }

  private void updateProcessingProgress(int progress,
      int processedFiles, int totalFiles) {
    if (mProgressDialog == null) {
      makeAndShowProgressDialog();
    }
    if (mProgressDialog != null) {
      if (!mProgressDialog.isShowing()) {
        mProgressDialog.show();
      }
      if (mProgressTitleView != null) {
        mProgressTitleView.setText(R.string.extracting_title);
      }
      if (progress == -1) {
        setProgressState(true, 0);
        setProgressMessage(mContext.getString(R.string.extracting_title));
        return;
      }

      setProgressState(false, progress);

      String message = String.format(
          mContext.getString(R.string.process_progress),
          processedFiles, totalFiles);
      setProgressMessage(message);
    }
  }

  private void handleNonFatalError(int msgId) {
    if (mProgressDialog == null) {
      makeAndShowProgressDialog();
    }
    if (mProgressDialog != null) {
      if (!mProgressDialog.isShowing()) {
        mProgressDialog.show();
      }
      setProgressMessage(mContext.getString(msgId));
    }
  }

  public void setListener(SimpleDownloadListener listener) {
    mListener = listener;
    if (mListener == null && mProgressDialog != null) {
      dismissDialog();
    } else if (mListener != null) {
      makeProgressDialog();
    }
  }

  public interface SimpleDownloadListener {

    void handleDownloadSuccess();

    void handleDownloadFailure(int errId);
  }

  public interface DownloadListener extends SimpleDownloadListener {

    void updateDownloadProgress(int progress,
        long downloadedSize, long totalSize);

    void updateProcessingProgress(int progress,
        int processFiles, int totalFiles);

    void handleDownloadTemporaryError(int errorId);
  }
}
