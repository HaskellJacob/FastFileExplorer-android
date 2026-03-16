package com.cckit.jacobchan.fastfileexplorer;

import android.os.AsyncTask;

import java.io.File;
import java.util.HashSet;
import java.util.Stack;

public class CalcFileSizeTask extends AsyncTask<File, Long, Void> {
    public interface OnProgressUpdateListener {
        void run(Long progress);
    }

    private HashSet<OnProgressUpdateListener> listeners;

    public CalcFileSizeTask() {
        listeners = new HashSet<>();
    }

    public CalcFileSizeTask(OnProgressUpdateListener listener) {
        this();
        setOnProgressUpdateListener(listener);
    }

    protected Void doInBackground(File... files) {
        for (int i = 0, count = files.length; i < count; ++i) {
            File file = files[i];
            Long fileSize = 0L;

            Stack<File> fileStack = new Stack<>();
            fileStack.push(file);
            while (!fileStack.isEmpty()) {
                File fileCurrent = fileStack.pop();
                if (fileCurrent.isDirectory()) {
                    File[] fileChildren = fileCurrent.listFiles();
                    for (File fileChild : fileChildren)
                        fileStack.push(fileChild);
                }
                else
                    publishProgress(fileSize += fileCurrent.length());

                if (isCancelled()) break;
            }
            publishProgress(fileSize);

            if (isCancelled()) break;
        }
        return null;
    }

    protected void onProgressUpdate(Long... progress) {
        for (OnProgressUpdateListener listener : listeners)
            listener.run(progress[0]);
    }

    protected void onPostExecute(Void result) {

    }

    public void setOnProgressUpdateListener(OnProgressUpdateListener listener) {
        listeners.add(listener);
    }
}
