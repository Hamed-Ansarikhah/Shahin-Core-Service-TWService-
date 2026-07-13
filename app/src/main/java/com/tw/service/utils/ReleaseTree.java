package com.tw.service.utils;

import android.util.Log;

import timber.log.Timber;

public class ReleaseTree extends Timber.Tree {

    public static final String USB_BROADCAST_TAG = "UsbBroadcast";
    public static final String PLAY_PAUSE_BROADCAST_TAG = "PlayPauseBroadcast";

    @Override
    protected void log(int priority, String tag, String message, Throwable t) {
        if (priority == Log.VERBOSE || priority == Log.DEBUG) {
            return;
        }
        if (!USB_BROADCAST_TAG.equals(tag) && !PLAY_PAUSE_BROADCAST_TAG.equals(tag)) {
            return;
        }
        if (message == null) {
            message = "";
        }
        if (t != null) {
            message += "\n" + Log.getStackTraceString(t);
        }
        Log.println(priority, tag, message);
    }
}
