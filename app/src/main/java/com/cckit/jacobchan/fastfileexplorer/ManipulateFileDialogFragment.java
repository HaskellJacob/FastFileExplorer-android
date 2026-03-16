package com.cckit.jacobchan.fastfileexplorer;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Environment;
import android.support.v4.app.DialogFragment;
import android.support.v7.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class ManipulateFileDialogFragment extends DialogFragment {
    private String mRootPath;
    private TextView mTextViewPath;
    private ListView mListViewFileItems;
    private String mCurPath;
    private FileListAdapter mFileListAdapter;
    private Boolean mDirIsRoot;

    private List<File> mTmpIdenticalFiles;

    private ImageButton mImageButtonDuplicate;
    private ImageButton mImageButtonCut;

    // HELPER
    private Boolean pathsAreIncompatible;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_fragment_manipulate_file, container);
        getDialog().setTitle("TestDialog");
        mRootPath = Environment.getExternalStorageDirectory().getAbsolutePath();
        mCurPath = ManageFileActivity.Instance.getCurPath();
        mTextViewPath = view.findViewById(R.id.textView_path);
        mListViewFileItems = view.findViewById(R.id.listView_fileItems);
        updateFileList(mCurPath);

        mTmpIdenticalFiles = new ArrayList<>();

        mImageButtonDuplicate = view.findViewById(R.id.imageButton_duplicate);
        mImageButtonCut = view.findViewById(R.id.imageButton_cut);
        mImageButtonDuplicate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ManageFileActivity.Instance.getFileListAdapter().processSelectedItems(new FileListAdapter.OnSelectedFileProcessedListener() {
                    @Override
                    public void run(String filePath) {
                        manipFile(Files.ManipType.COPY, filePath);
                    }
                }, new Utils.OnOperationFinishListener() {
                    @Override
                    public void run() {
                        onManipFileFinish(Files.ManipType.COPY);
                    }
                });
            }
        });
        mImageButtonCut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ManageFileActivity.Instance.getFileListAdapter().processSelectedItems(new FileListAdapter.OnSelectedFileProcessedListener() {
                    @Override
                    public void run(String filePath) {
                        manipFile(Files.ManipType.MOVE, filePath);
                    }
                }, new Utils.OnOperationFinishListener() {
                    @Override
                    public void run() {
                        onManipFileFinish(Files.ManipType.MOVE);
                    }
                });
            }
        });

        return view;
    }

    private void updateFileList(String path) {
        Files.updateFileList(
                getActivity(), path, mRootPath, mTextViewPath, mListViewFileItems
                , new BooleanSupplier() {
                    @Override
                    public boolean getAsBoolean() {
                        return true;
                    }
                }
                , new Files.OnFileListUpdatedListener() {
                    @Override
                    public void onUpdated(FileListAdapter listAdapter, Boolean dirIsRoot, String curPath) {
                        mFileListAdapter = listAdapter;
                        mDirIsRoot = dirIsRoot;
                        mCurPath = curPath;
                    }
                });
    }

    private void manipTmpIdenticalFiles(final Files.ManipType type) {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(getActivity());

        if (type == Files.ManipType.COPY)
            dialogBuilder.setTitle(R.string.eventDuplicateFile_msgConfirmCopy);
        else if (type == Files.ManipType.MOVE)
            dialogBuilder.setTitle(R.string.eventDuplicateFile_msgConfirmMove);

        dialogBuilder.setPositiveButton("yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                for (File fileSrc : mTmpIdenticalFiles) {
                    try {
                        if (fileSrc.isDirectory())
                            Files.manipDirectoryUnsafe(type, fileSrc, new File(mCurPath, fileSrc.getName()));
                        else
                            Files.manipFileUnsafe(type, fileSrc, new File(mCurPath, fileSrc.getName()));
                    }
                    catch (IOException e) {

                    }
                }
                onFileManipSucceed(type, Files.FileType.FILE);
                mTmpIdenticalFiles.clear();
            }
        });
        dialogBuilder.setNegativeButton("no", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                mTmpIdenticalFiles.clear();
                ManageFileActivity.Instance.setSelectMode(false, true);
            }
        });
        dialogBuilder.show();
    }

    private void manipFile(Files.ManipType type, String filePath) {
        pathsAreIncompatible = false;

        try {
            String fileName = filePath.substring(filePath.lastIndexOf("/"));
            File fileSrc = new File(filePath);
            File fileDest = new File(String.format("%1$s/%2$s", mCurPath, fileName));

            if (Files.isSubpathOf(fileDest, fileSrc) || fileSrc.getPath().equals(fileDest.getPath()))
                pathsAreIncompatible = true;
            else {
                if (fileSrc.isDirectory()) {
                    Files.manipDirectory(type, fileSrc, fileDest);
                }
                else {
                    if (!fileDest.exists())
                        Files.manipFile(type, fileSrc, fileDest);
                    else
                        mTmpIdenticalFiles.add(fileSrc);
                }
            }
        }
        catch (IOException e) {

        }
    }

    private void onManipFileFinish(Files.ManipType type) {
        ManageFileActivity.Instance.setSelectMode(false, true);
        if (!mTmpIdenticalFiles.isEmpty())
            manipTmpIdenticalFiles(type);
        else if (!pathsAreIncompatible)
            onFileManipSucceed(type, Files.FileType.FILE);
        else
            onFileManipFail(type, Files.FileType.FILE);
        dismiss();
    }

    private void onFileManipSucceed(Files.ManipType manipType, Files.FileType fileType) {
        if (manipType == Files.ManipType.COPY) {
            Toast.makeText(ManageFileActivity.Instance, "Copying succeeded", Toast.LENGTH_SHORT).show();
        }
        else if (manipType == Files.ManipType.MOVE) {
            Toast.makeText(ManageFileActivity.Instance, "Moving succeeded", Toast.LENGTH_SHORT).show();
        }
        ManageFileActivity.Instance.updateFileList(ManageFileActivity.Instance.getCurPath());
    }

    private void onFileManipFail(Files.ManipType manipType, Files.FileType fileType) {
        if (manipType == Files.ManipType.COPY) {
            Toast.makeText(ManageFileActivity.Instance, "Copying failed", Toast.LENGTH_SHORT).show();
        }
        else if (manipType == Files.ManipType.MOVE) {
            Toast.makeText(ManageFileActivity.Instance, "Moving failed", Toast.LENGTH_SHORT).show();
        }
    }
}
