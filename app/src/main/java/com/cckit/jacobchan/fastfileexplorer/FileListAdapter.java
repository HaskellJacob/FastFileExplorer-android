package com.cckit.jacobchan.fastfileexplorer;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;

public class FileListAdapter extends BaseAdapter {
    private String mFileListPath;
    private List<String> mFileItemNames;
    private List<String> mFileItemPaths;
    private Context mContext;
    private Boolean mListIsRoot;
    private List<Integer> mSelectedItemPositions;
    private Boolean[] mCheckBoxSelectStates;
    private Boolean mSelectMode;

    private Boolean mThumbnailIsEnabled;
    private Hashtable<File, Bitmap> mMapFile2Bitmap;

    private LinkedList<LoadImageThumbnailTask> mLoadImageThumbnailTasks;
    private LinkedList<LoadVideoThumbnailTask> mLoadVideoThumbnailTasks;

    public interface OnSelectedFileProcessedListener {
        void run(String filePath);
    }

    class ViewHolder
    {
        CheckBox mCheckBoxSelectState;
        ImageView mImageViewIcon;
        TextView mTextViewFileName;
        TextView mTextViewFileDate;
    }

    public FileListAdapter(
            Context context, String fileListPath, List<String> fileItemNames, List<String> fileItemPaths, Boolean listIsRoot) {
        mFileListPath = fileListPath;
        mFileItemNames = fileItemNames;
        mFileItemPaths = fileItemPaths;
        mContext = context;
        mListIsRoot = listIsRoot;
        mSelectedItemPositions = new ArrayList<>();
        mCheckBoxSelectStates = new Boolean[getCount()];
        mSelectMode = false;
        mThumbnailIsEnabled = false;
        mMapFile2Bitmap = new Hashtable<>();

        mLoadImageThumbnailTasks = new LinkedList<>();
        mLoadVideoThumbnailTasks = new LinkedList<>();

        resetSelectStates();
    }

    @Override
    public int getCount() {
        return mFileItemNames.size();
    }

    @Override
    public Object getItem(int position) {
        return mFileItemNames.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        View view = null;
        ViewHolder viewHolder = null;

        if (convertView == null || mThumbnailIsEnabled) {
            LayoutInflater layoutInflater = LayoutInflater.from(mContext);
            view = layoutInflater.inflate(R.layout.list_item, null);

            viewHolder = new ViewHolder();
            viewHolder.mCheckBoxSelectState = view.findViewById(R.id.checkBox_tick);
            viewHolder.mImageViewIcon = view.findViewById(R.id.imageView_icon);
            viewHolder.mTextViewFileName = view.findViewById(R.id.textView_fileName);
            viewHolder.mTextViewFileDate = view.findViewById(R.id.textView_fileDate);

            view.setTag(R.string.view_id_0, viewHolder);
        }
        else {
            view = convertView;
            viewHolder = (ViewHolder)view.getTag(R.string.view_id_0);
        }

        File file = new File(mFileItemPaths.get(position));

        viewHolder.mCheckBoxSelectState.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (mCheckBoxSelectStates[position] = b)
                    mSelectedItemPositions.add(position);
                else
                    mSelectedItemPositions.remove((Object)position);
            }
        });

        setFileIcon(viewHolder, file);
        viewHolder.mTextViewFileName.setText(mFileItemNames.get(position));
        viewHolder.mTextViewFileDate.setText(Files.getLastModifiedDate(file));
        if (mSelectMode){
            viewHolder.mCheckBoxSelectState.setChecked(mCheckBoxSelectStates[position]);
            viewHolder.mCheckBoxSelectState.setVisibility(
                    this.fileIsBackFolder(file) ? View.INVISIBLE : View.VISIBLE
            );
        }
        else {
            resetSelectStates();
            viewHolder.mCheckBoxSelectState.setVisibility(View.INVISIBLE);
        }

        return view;
    }

    public void processSelectedItems(OnSelectedFileProcessedListener callback0, Utils.OnOperationFinishListener callback1) {
        for (Integer position : mSelectedItemPositions)
            callback0.run(mFileItemPaths.get(position));
        callback1.run();
    }

    public void setSelectMode(Boolean state) {
        if (!(mSelectMode = state)) {
            if (!mSelectedItemPositions.isEmpty())
                mSelectedItemPositions.clear();
        }
        notifyDataSetChanged();
    }

    public void setThumbnail(Boolean state) {
        if (!(mThumbnailIsEnabled = state)) {
            if (!mLoadImageThumbnailTasks.isEmpty()){
                for (LoadImageThumbnailTask task : mLoadImageThumbnailTasks)
                    task.cancel(true);
                mLoadImageThumbnailTasks.clear();
            }
            if (!mLoadVideoThumbnailTasks.isEmpty()){
                for (LoadVideoThumbnailTask task : mLoadVideoThumbnailTasks)
                    task.cancel(true);
                mLoadVideoThumbnailTasks.clear();
            }
        }
        notifyDataSetChanged();
    }

    public Boolean itemIsSelected() {
        return mSelectedItemPositions.size() != 0;
    }

    public Boolean thumbnailIsEnabled() {
        return mThumbnailIsEnabled;
    }

    public Boolean selectMode() {
        return mSelectMode;
    }

    public String getFileItemPath(Integer position) {
        return mFileItemPaths.get(position);
    }

    private void setFileIcon(final ViewHolder viewHolder, File file) {
        String filePath = file.getAbsolutePath();
        int lastIndex = filePath.lastIndexOf(".");
        if (lastIndex != -1) {
            String fileExtension = filePath.substring(lastIndex);
            if (mThumbnailIsEnabled
                    && (fileExtension.equalsIgnoreCase(".jpeg")
                    || fileExtension.equalsIgnoreCase(".jpg")
                    || fileExtension.equalsIgnoreCase(".png"))) {
                LoadImageThumbnailTask task = null;
                (task = new LoadImageThumbnailTask(new LoadImageThumbnailTask.OnProgressUpdateListener() {
                    @Override
                    public void run(Pair<File, Bitmap> progress) {
                        if (!mMapFile2Bitmap.containsKey(progress.first))
                            mMapFile2Bitmap.put(progress.first, progress.second);
                        viewHolder.mImageViewIcon.setImageBitmap(mMapFile2Bitmap.get(progress.first));
                    }
                })).execute(file);
                mLoadImageThumbnailTasks.addLast(task);
                task.setOnCancelledListener(new LoadImageThumbnailTask.OnCancelledListener() {
                    @Override
                    public void run() {
                        notifyDataSetChanged();
                    }
                });
            }
            else if (mThumbnailIsEnabled
                    && (fileExtension.equalsIgnoreCase(".mp4")
                    || fileExtension.equalsIgnoreCase(".wav"))) {
                LoadVideoThumbnailTask task = null;
                (task = new LoadVideoThumbnailTask(new LoadVideoThumbnailTask.OnProgressUpdateListener() {
                    @Override
                    public void run(Pair<File, Bitmap> progress) {
                        if (!mMapFile2Bitmap.containsKey(progress.first))
                            mMapFile2Bitmap.put(progress.first, progress.second);
                        viewHolder.mImageViewIcon.setImageBitmap(mMapFile2Bitmap.get(progress.first));
                    }
                })).execute(file);
                mLoadVideoThumbnailTasks.addLast(task);
                task.setOnCancelledListener(new LoadVideoThumbnailTask.OnCancelledListener() {
                    @Override
                    public void run() {
                        notifyDataSetChanged();
                    }
                });
            }
            else
                viewHolder.mImageViewIcon.setImageResource(getFileIconRes(file));
        }
        else
            viewHolder.mImageViewIcon.setImageResource(getFileIconRes(file));
    }

    private int getFileIconRes(File file) {
        if (file.isDirectory()) {
            if (this.fileIsBackFolder(file))
                return R.drawable.ic_back;
            else
                return R.drawable.ic_directory;
        }
        else {
            String filePath = file.getAbsolutePath();
            int lastIndex = filePath.lastIndexOf(".");
            if (lastIndex == -1)
                return R.drawable.ic_file;
            String fileExtension = filePath.substring(lastIndex);

            if (fileExtension.equalsIgnoreCase(".png"))
                return R.drawable.ic_png;
            else if (fileExtension.equalsIgnoreCase(".jpg"))
                return R.drawable.ic_jpg;
            else if (fileExtension.equalsIgnoreCase(".jpeg"))
                return R.drawable.ic_jpeg;
            else if (fileExtension.equalsIgnoreCase(".rar"))
                return R.drawable.ic_rar;
            else if (fileExtension.equalsIgnoreCase(".zip"))
                return R.drawable.ic_zip;
            else if (fileExtension.equalsIgnoreCase(".mp3"))
                return R.drawable.ic_mp3;
            else if (fileExtension.equalsIgnoreCase(".mp4"))
                return R.drawable.ic_mp4;
            else if (fileExtension.equalsIgnoreCase(".pdf"))
                return R.drawable.ic_pdf;
            else if (fileExtension.equalsIgnoreCase(".mobi"))
                return R.drawable.ic_mobi;
            else if (fileExtension.equalsIgnoreCase(".gif"))
                return R.drawable.ic_gif;
            else if (fileExtension.equalsIgnoreCase(".html"))
                return R.drawable.ic_html;
            else if (fileExtension.equalsIgnoreCase(".ppt"))
                return R.drawable.ic_ppt;
            else if (fileExtension.equalsIgnoreCase(".txt"))
                return R.drawable.ic_txt;
            else if (fileExtension.equalsIgnoreCase(".wav"))
                return R.drawable.ic_wav;
            else if (fileExtension.equalsIgnoreCase(".exe"))
                return R.drawable.ic_exe;
            else if (fileExtension.equalsIgnoreCase(".dll"))
                return R.drawable.ic_dll;
            else if (fileExtension.equalsIgnoreCase(".doc"))
                return R.drawable.ic_doc;
            else if (fileExtension.equalsIgnoreCase(".css"))
                return R.drawable.ic_css;
            else if (fileExtension.equalsIgnoreCase(".csv"))
                return R.drawable.ic_csv;
            else if (fileExtension.equalsIgnoreCase(".php"))
                return R.drawable.ic_php;
            else
                return R.drawable.ic_file;
        }
    }

    public Boolean fileIsBackFolder(File file) {
        return Files.fileIsBackFolder(new File(mFileListPath), file);
    }

    private void resetSelectStates() {
        for (int i = 0; i < mCheckBoxSelectStates.length; ++i)
            mCheckBoxSelectStates[i] = false;
    }
}
