package com.cckit.jacobchan.fastfileexplorer;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Stack;
import java.util.function.BooleanSupplier;

public class Files {
    public enum FileType { FILE, DIRECTORY }
    public enum ManipType { COPY, MOVE }

    public interface OnFileListUpdatedListener {
        void onUpdated(FileListAdapter listAdapter, Boolean dirIsRoot, String curPath);
    }

    public static void copyDirectory(File fileSrc, File fileDest)
            throws IOException {

        if (fileSrc.isDirectory()) {
            if (!fileDest.exists())
                fileDest.mkdirs();

            String[] children = fileSrc.list();
            for (int i = 0; i < children.length; ++i) {
                copyDirectory(
                        new File(fileSrc, children[i]), new File(fileDest, children[i]));
            }
        }
        else
            copyFile(fileSrc, fileDest);
    }

    public static void copyFile(File fileSrc, File fileDest)
            throws IOException {
        InputStream in = new FileInputStream(fileSrc);
        OutputStream out = new FileOutputStream(fileDest);

        // Copy the bits from instream to outstream
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) > 0) {
            out.write(buf, 0, len);
        }
        in.close();
        out.close();
    }

    public static void manipDirectory(ManipType type, File fileSrc, File fileDest)
            throws IOException {
        if (fileSrc.isDirectory()) {
            if (!fileDest.exists())
                fileDest.mkdirs();

            String[] children = fileSrc.list();
            for (int i = 0; i < children.length; ++i) {
                manipDirectory(type
                        , new File(fileSrc, children[i]), new File(fileDest, children[i]));
            }
        }
        else
            manipFile(type, fileSrc, fileDest);

        if (type == ManipType.MOVE)
            deleteDirectory(fileSrc);
    }

    public static Boolean manipFile(ManipType type, File fileSrc, File fileDest)
            throws IOException {
        switch (type) {
            case COPY:
                copyFile(fileSrc, fileDest);
                return true;
            case MOVE:
                if (!fileSrc.renameTo(fileDest))
                    return false;
                return true;
        }
        return true;
    }

    public static void manipDirectoryUnsafe(ManipType type, File fileSrc, File fileDest)
            throws IOException {
        if (fileSrc.isDirectory()) {
            if (!fileDest.exists())
                fileDest.mkdirs();

            String[] children = fileSrc.list();
            for (int i = 0; i < children.length; ++i) {
                manipDirectoryUnsafe(type
                        , new File(fileSrc, children[i]), new File(fileDest, children[i]));
            }
        }
        else
            manipFileUnsafe(type, fileSrc, fileDest);

        if (type == ManipType.MOVE)
            deleteDirectory(fileSrc);
    }

    public static void manipFileUnsafe(ManipType type, File fileSrc, File fileDest)
            throws IOException {
        switch (type) {
            case COPY:
                copyFile(fileSrc, fileDest);
                break;
            case MOVE:
                fileSrc.renameTo(fileDest);
                break;
        }
    }

    public static boolean deleteDirectory(File file) {
        if (file.exists()) {
            File[] files = file.listFiles();
            for (int i = 0; i < files.length; i++) {
                if (files[i].isDirectory()) {
                    deleteDirectory(files[i]);
                } else {
                    files[i].delete();
                }
            }
        }
        return file.delete();
    }

    public static void delete(File path) {
        if (path.isDirectory())
            deleteDirectory(path);
        else
            path.delete();
    }

    public static Boolean isSubpathOf(File file0, File file1) {
        for (File file = file0;
             file.getParentFile() != null;) {
            if (file.getPath().equals(file1.getPath()))
                return true;
            else
                file = file.getParentFile();
        }
        return false;
    }

    public static Long calcFileSizeRec(File file) {
        if (file.isDirectory()) {
            Long size = 0L;

            File[] fileChildren = file.listFiles();
            for (File fileChild : fileChildren)
                size += calcFileSizeRec(fileChild);

            return size;
        }
        return file.length();
    }

    public static Long calcFileSize(File file) {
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
                fileSize += fileCurrent.length();
        }

        return fileSize;
    }

    public static Boolean fileIsBackFolder(File current, File target) {
        String currentPath = current.getAbsolutePath();
        return target.getAbsolutePath().equals(
                currentPath.substring(0, currentPath.lastIndexOf("/")));
    }

    public static String getLastModifiedDate(File file)
    {
        SimpleDateFormat m_dateFormat=new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        return m_dateFormat.format(file.lastModified());
    }

    public static void updateFileList(
            final Context context, final String path, final String rootPath
            , final TextView textViewPath, final ListView listView
            , final BooleanSupplier predicateRespond2Click
            , final OnFileListUpdatedListener callback) {
        FileListAdapter listAdapter;
        Boolean dirIsRoot = true;

        final List<String> fileNames = new ArrayList<>();
        final List<String> filePaths = new ArrayList<>();
        List<String> nonDirFileNames = new ArrayList<>();
        List<String> nonDirFilePaths = new ArrayList<>();

        File dir = new File(path);
        File[] dirFiles = dir.listFiles();

        if (!path.equals(rootPath)) {
            fileNames.add("../");
            filePaths.add(dir.getParent());
            dirIsRoot = false;
        }

        Arrays.sort(dirFiles);
        for (int i = 0; i < dirFiles.length; ++i) {
            File dirFile = dirFiles[i];
            if (dirFile.isDirectory()) {
                fileNames.add(dirFile.getName());
                filePaths.add(dirFile.getPath());
            }
            else {
                nonDirFileNames.add(dirFile.getName());
                nonDirFilePaths.add(dirFile.getPath());
            }
        }
        for (String fileName : nonDirFileNames)
            fileNames.add(fileName);
        for (String filePath : nonDirFilePaths)
            filePaths.add(filePath);

        textViewPath.setText(path);
        listAdapter = new FileListAdapter(context, path, fileNames, filePaths, dirIsRoot);
        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int position, long id) {
                if (!predicateRespond2Click.getAsBoolean())
                    return;

                File file = new File(filePaths.get(position));
                if (file.isDirectory())
                    updateFileList(context, file.getPath(), rootPath, textViewPath, listView, predicateRespond2Click, callback);
                else
                    Files.openFile(context, file);
            }
        });

        callback.onUpdated(listAdapter, dirIsRoot, path);
    }

    public static Float byteToMegabyte(Float sizeByte) {
        return sizeByte * 0.00000095367F;
    }

    public static void openFile(Context context, File file) {
        //Uri uri = Uri.fromFile(file);
        Uri uri = CustomFileProvider.getUriForFile(
                context
                , String.format("%1$s.%2$s", context.getApplicationContext().getPackageName(), "customfileprovider")
                , file);

        Intent intent = new Intent(Intent.ACTION_VIEW);

        if (file.toString().contains(".doc") || file.toString().contains(".docx")) {
            // Word document
            intent.setDataAndType(uri, "application/msword");
        } else if(file.toString().contains(".pdf")) {
            // PDF file
            intent.setDataAndType(uri, "application/pdf");
        } else if(file.toString().contains(".ppt") || file.toString().contains(".pptx")) {
            // Powerpoint file
            intent.setDataAndType(uri, "application/vnd.ms-powerpoint");
        } else if(file.toString().contains(".xls") || file.toString().contains(".xlsx")) {
            // Excel file
            intent.setDataAndType(uri, "application/vnd.ms-excel");
        } else if(file.toString().contains(".zip") || file.toString().contains(".rar")) {
            // Zip file
            intent.setDataAndType(uri, "application/zip");
        } else if(file.toString().contains(".rtf")) {
            // RTF file
            intent.setDataAndType(uri, "application/rtf");
        } else if(file.toString().contains(".wav") || file.toString().contains(".mp3")) {
            // WAV audio file
            intent.setDataAndType(uri, "audio/x-wav");
        } else if(file.toString().contains(".gif")) {
            // GIF file
            intent.setDataAndType(uri, "image/gif");
        } else if(file.toString().contains(".jpg") || file.toString().contains(".jpeg") || file.toString().contains(".png")) {
            // JPG file
            intent.setDataAndType(uri, "image/jpeg");
        } else if(file.toString().contains(".txt")) {
            // Text file
            intent.setDataAndType(uri, "text/plain");
        } else if(file.toString().contains(".3gp") || file.toString().contains(".mpg") || file.toString().contains(".mpeg") || file.toString().contains(".mpe") || file.toString().contains(".mp4") || file.toString().contains(".avi")) {
            // Video files
            intent.setDataAndType(uri, "video/*");
        } else {
            intent.setDataAndType(uri, "*/*");
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        PackageManager packageManager = context.getPackageManager();
        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
        if (resolveInfos.size() > 0)
            context.startActivity(intent);
        else
            Toast.makeText(context, "The file cannot be opened", Toast.LENGTH_SHORT).show();
    }
}
