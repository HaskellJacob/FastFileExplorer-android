package com.cckit.jacobchan.fastfileexplorer;

import android.content.Intent;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.util.Log;

import com.google.android.gms.ads.MobileAds;

public class MainActivity extends AppCompatActivity {
    public static MainActivity Instance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Instance = this;

        MobileAds.initialize(this, Integer.toString(R.string.admob_app_id));
        //Utils.makeVmPolicyIgnoreUriExposure();
        startActivity(new Intent(this, ManageFileActivity.class));
    }

    public void quitApp() {
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(homeIntent);
    }
}
