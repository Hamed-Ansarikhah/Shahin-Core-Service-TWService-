package com.tw.service.utils;

import android.app.ActivityManager;
import android.content.Context;

public class TopAppHandler {

    public static String getTopApplication(Context context) {
        if (context == null) {
            return "";
        }
        try {
            ActivityManager activityManager = ((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE));
            if (activityManager != null) {
                String runningPackage = activityManager.getRunningTasks(1).get(0).topActivity.getPackageName();
                return runningPackage;
            } else {
                return "";
            }
        } catch (Exception e) {
            e.printStackTrace(); // It's good practice to log the exception
            return "";
        }
    }
}
