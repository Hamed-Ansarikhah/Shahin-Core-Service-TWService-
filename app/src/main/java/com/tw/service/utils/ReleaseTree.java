package com.tw.service.utils;

import android.util.Log;

import timber.log.Timber;

public class ReleaseTree extends Timber.Tree {

    @Override
    protected void log(int priority, String tag, String message, Throwable t) {
        if (priority == Log.VERBOSE || priority == Log.DEBUG) {
            return;
        }

        // اینجا می‌تونی لاگ رو بفرستی Crashlytics یا هرجای دیگه
        // FirebaseCrashlytics.getInstance().log(message);
        // if (t != null) {
        //     FirebaseCrashlytics.getInstance().recordException(t);
        // }
    }
}
