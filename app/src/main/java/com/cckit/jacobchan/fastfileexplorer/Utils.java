package com.cckit.jacobchan.fastfileexplorer;

import android.os.StrictMode;

public class Utils {
    public interface OnOperationFinishListener {
        void run();
    }

    public static void makeVmPolicyIgnoreUriExposure() {
        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());
    }
}
