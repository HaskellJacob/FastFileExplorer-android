package com.cckit.jacobchan.fastfileexplorer;

import android.Manifest;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.support.v4.app.ActivityCompat;
import android.support.v4.content.ContextCompat;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.support.v7.widget.Toolbar;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;

import java.io.File;
import java.io.IOException;
import java.util.function.BooleanSupplier;

public class ManageFileActivity extends AppCompatActivity {
    public static ManageFileActivity Instance;

    private String mRootPath;
    private TextView mTextViewPath;
    private ListView mListViewFileItems;
    private String mCurPath;
    private FileListAdapter mFileListAdapter;
    private Boolean mDirIsRoot;

    private ManipulateFileDialogFragment mManipulateFileDialogFragment;
    private AboutDialogFragment mAboutDialogFragment;
    private FileInfoDialogFragment mFileInfoDialogFragment;

    private MenuItem mMenuItemDelete;
    private MenuItem mMenuItemManip;

    private Switch mSwitchSelectMode;
    private Switch mSwitchThumbnail;

    private AdView mAdView;

    private boolean mAdMobIsEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Instance = this;

        super.onCreate(savedInstanceState);
        setContentView(!mAdMobIsEnabled ? R.layout.activity_manage_file : R.layout.activity_manage_file_admob);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this
                    , new String[] {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                            , Manifest.permission.WRITE_EXTERNAL_STORAGE
                    }, 138);
        }

        mCurPath = mRootPath = Environment.getExternalStorageDirectory().getAbsolutePath();
        mTextViewPath = findViewById(R.id.textView_path);
        mListViewFileItems = findViewById(R.id.listView_fileItems);
        mSwitchSelectMode = findViewById(R.id.switch_selectMode);
        mSwitchThumbnail = findViewById(R.id.switch_imagePreview);
        setSupportActionBar((Toolbar)findViewById(R.id.toolbar_appbar));
        this.updateFileList(mRootPath);

        mListViewFileItems.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long l) {
                if (mFileListAdapter.selectMode())
                    return false;
                File file = new File(mFileListAdapter.getFileItemPath(i));
                if (mFileListAdapter.fileIsBackFolder(file))
                    return false;
                mFileInfoDialogFragment.setFile(file);
                mFileInfoDialogFragment.show(getSupportFragmentManager(), "TestDialog");
                return true;
            }
        });
        mSwitchSelectMode.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                setSelectMode(b, false);
            }
        });
        mSwitchThumbnail.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                setThumbnail(b, false);
            }
        });

        // AdMob
        if (mAdMobIsEnabled)
            this.setupAdMob();
        //! AdMob
    }

    @Override
    protected void onStart() {
        super.onStart();
        mManipulateFileDialogFragment = new ManipulateFileDialogFragment();
        mAboutDialogFragment = new AboutDialogFragment();
        mFileInfoDialogFragment = new FileInfoDialogFragment();
        updateSwitchStates();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu0, menu);
        mMenuItemDelete = menu.findItem(R.id.action_delete_files);
        mMenuItemManip = menu.findItem(R.id.action_manip_file);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu (Menu menu) {
        mMenuItemDelete.setEnabled(mFileListAdapter.itemIsSelected());
        mMenuItemManip.setEnabled(mFileListAdapter.itemIsSelected());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_create_folder:
                createFile(Files.FileType.DIRECTORY);
                return true;
            case R.id.action_create_file:
                createFile(Files.FileType.FILE);
                return true;
            case R.id.action_delete_files:
                deleteSelectedFiles();
                return true;
            case R.id.action_select_mode:
                toggleSelectMode();
                return true;
            case R.id.action_manip_file:
                mManipulateFileDialogFragment.show(getSupportFragmentManager(), "ManipFile");
                return true;
            case R.id.action_about:
                mAboutDialogFragment.show(getSupportFragmentManager(), "About");
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }


    @Override
    public void onBackPressed() {
        if (mDirIsRoot)
            MainActivity.Instance.quitApp();
        else
            updateFileList(new File(mCurPath).getParent());
    }

    public FileListAdapter getFileListAdapter() {
        return mFileListAdapter;
    }

    public String getCurPath() {
        return mCurPath;
    }

    public void updateFileList(final String path) {
        Files.updateFileList(this, path, mRootPath, mTextViewPath, mListViewFileItems
                , new BooleanSupplier() {
                    @Override
                    public boolean getAsBoolean() {
                        return !mFileListAdapter.selectMode();
                    }
                }
                , new Files.OnFileListUpdatedListener() {
                    @Override
                    public void onUpdated(FileListAdapter listAdapter, Boolean dirIsRoot, String curPath) {
                        mFileListAdapter = listAdapter;
                        mDirIsRoot = dirIsRoot;
                        mCurPath = curPath;

                        setSelectMode(false, true);
                        setThumbnail(false, true);
                    }
                });
    }

    public void setSelectMode(Boolean state, Boolean switchIsUpdated) {
        mFileListAdapter.setSelectMode(state);
        if (switchIsUpdated)
            mSwitchSelectMode.setChecked(state);
    }

    public void setThumbnail(Boolean state, Boolean switchIsUpdated) {
        mFileListAdapter.setThumbnail(state);
        if (switchIsUpdated)
            mSwitchThumbnail.setChecked(state);
    }

    public void toggleSelectMode() {
        this.setSelectMode(!mFileListAdapter.selectMode(), true);
    }

    public void updateSwitchStates() {
        mSwitchSelectMode.setChecked(mFileListAdapter.selectMode());
        mSwitchThumbnail.setChecked(mFileListAdapter.thumbnailIsEnabled());
    }

    private void createFile(final Files.FileType fileType) {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);

        final EditText editTextInput = new EditText(this);
        editTextInput.setInputType(InputType.TYPE_CLASS_TEXT);

        dialogBuilder.setView(editTextInput);
        dialogBuilder.setTitle(
                (fileType == Files.FileType.DIRECTORY)
                    ? R.string.set_folder_name
                    : (fileType == Files.FileType.FILE)
                        ? R.string.set_file_name
                        : R.string.default_msg

        );
        dialogBuilder.setPositiveButton("yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                File file = new File(mCurPath, editTextInput.getText().toString());
                switch (fileType) {
                    case FILE:
                        try {
                            if (!file.createNewFile())
                                Toast.makeText(
                                        ManageFileActivity.this, "error: duplicate file name", Toast.LENGTH_SHORT).show();
                        }
                        catch (IOException e) {

                        }
                        break;
                    case DIRECTORY:
                        if (!file.exists())
                            file.mkdir();
                        else
                            Toast.makeText(
                                    ManageFileActivity.this, "error: duplicate folder name", Toast.LENGTH_SHORT).show();
                        break;
                    default:
                        break;
                }

                updateFileList(mCurPath);
            }
        });
        dialogBuilder.show();
    }

    private void deleteSelectedFiles() {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);

        dialogBuilder.setTitle("Confirm deletion");
        dialogBuilder.setPositiveButton("yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                mFileListAdapter.processSelectedItems(new FileListAdapter.OnSelectedFileProcessedListener() {
                    @Override
                    public void run(String filePath) {
                        Files.delete(new File(filePath));
                        updateFileList(mCurPath);
                    }
                }, new Utils.OnOperationFinishListener() {
                    @Override
                    public void run() {}
                });
            }
        });
        dialogBuilder.setNegativeButton("no", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                setSelectMode(false, true);
            }
        });
        dialogBuilder.show();
    }

    private void setupAdMob() {
        mAdView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        mAdView.loadAd(adRequest);
    }
}
