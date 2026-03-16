package com.cckit.jacobchan.fastfileexplorer;

import android.content.DialogInterface;
import android.os.Bundle;
import android.support.v4.app.DialogFragment;
import android.support.v7.app.AlertDialog;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.io.File;

public class FileInfoDialogFragment extends DialogFragment {
    private File mFile;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_fragment_file_info, container);
        final TextView textViewFileSize = view.findViewById(R.id.textView_fileSize);
        Button buttonRename = view.findViewById(R.id.button_rename);
        Button buttonDelete = view.findViewById(R.id.button_delete);

        new CalcFileSizeTask(new CalcFileSizeTask.OnProgressUpdateListener() {
            @Override
            public void run(Long progress) {
                String fileSizeStr = Float.toString(Files.byteToMegabyte(progress.floatValue()));
                textViewFileSize.setText(String.format("File Size: %1$smb", fileSizeStr));
            }
        }).execute(mFile);
        //String fileSizeStr = Float.toString(Files.byteToMegabyte(Files.calcFileSize(mFile).floatValue()));
        //textViewFileSize.setText(String.format("File Size: %1$smb", fileSizeStr));

        buttonRename.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                renameFile(mFile);
            }
        });
        buttonDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                deleteFile(mFile);
            }
        });

        return view;
    }

    public void setFile(File file) {
        mFile = file;
    }

    private void renameFile(final File file) {
        final AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(getActivity());

        final EditText editTextInput = new EditText(getActivity());
        editTextInput.setInputType(InputType.TYPE_CLASS_TEXT);
        editTextInput.setText(file.getName());

        dialogBuilder.setView(editTextInput);
        dialogBuilder.setTitle("Rename the file");
        dialogBuilder.setPositiveButton("yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                file.renameTo(new File(file.getParent(), editTextInput.getText().toString()));
                ManageFileActivity.Instance.updateFileList(file.getParent());
            }
        });
        dialogBuilder.setNegativeButton("no", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {

            }
        });
        dialogBuilder.show();
    }

    private void deleteFile(final File file) {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(getActivity());

        dialogBuilder.setTitle("Confirm deletion");
        dialogBuilder.setPositiveButton("yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                Files.delete(file);
                if (getActivity() instanceof ManageFileActivity) {
                    ManageFileActivity activity = (ManageFileActivity)getActivity();
                    activity.updateFileList(activity.getCurPath());
                }
            }
        });
        dialogBuilder.setNegativeButton("no", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {}
        });
        dialogBuilder.show();
    }
}
