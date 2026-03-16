package com.cckit.jacobchan.fastfileexplorer;

import android.graphics.Bitmap;
import android.media.ThumbnailUtils;
import android.os.AsyncTask;
import android.provider.MediaStore;
import android.util.Pair;

import java.io.File;
import java.util.HashSet;

public class LoadVideoThumbnailTask extends AsyncTask<File, Pair<File, Bitmap>, Void> {
    public interface OnProgressUpdateListener {
        void run(Pair<File, Bitmap> progress);
    }
    public interface OnCancelledListener {
        void run();
    }

    private HashSet<OnProgressUpdateListener> mOnProgressUpdateListeners;
    private HashSet<OnCancelledListener> mOnCancelledListeners;


    public LoadVideoThumbnailTask() {
        mOnProgressUpdateListeners = new HashSet<>();
        mOnCancelledListeners = new HashSet<>();
    }

    public LoadVideoThumbnailTask(OnProgressUpdateListener listener) {
        this();
        setOnProgressUpdateListener(listener);
    }

    protected Void doInBackground(File... files) {
        for (int i = 0, count = files.length; i < count; ++i) {
            File file = files[i];
            Bitmap bitmap = ThumbnailUtils.createVideoThumbnail(file.getAbsolutePath(), MediaStore.Images.Thumbnails.MINI_KIND);
            if (isCancelled()) break;
            publishProgress(new Pair<>(file, bitmap));
        }
        return null;
    }

    protected void onProgressUpdate(Pair<File, Bitmap>... progress) {
        for (OnProgressUpdateListener listener : mOnProgressUpdateListeners)
            listener.run(progress[0]);
    }

    protected void onPostExecute(Void result) {

    }

    protected void onCancelled(Void result) {
        for (OnCancelledListener listener : mOnCancelledListeners)
            listener.run();
    }

    public void setOnProgressUpdateListener(OnProgressUpdateListener listener) {
        mOnProgressUpdateListeners.add(listener);
    }

    public void setOnCancelledListener(OnCancelledListener listener) {
        mOnCancelledListeners.add(listener);
    }
}
