package com.tw.service.service;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;

import com.tw.service.R;

public class PasswordOverlayService extends Service {

    private WindowManager windowManager;
    private View overlayView;

    @Override
    public void onCreate() {
        super.onCreate();

        // Inflate the overlay view
        LayoutInflater inflater = LayoutInflater.from(this);
        overlayView = inflater.inflate(R.layout.activity_password, null);

        // Set up the window manager
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        // Set up the overlay view parameters
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT, // Use TYPE_SYSTEM_ALERT to show the overlay in front of the status bar
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_FULLSCREEN,
                PixelFormat.OPAQUE
        );
        params.gravity = Gravity.CENTER;

        // Add the overlay view to the window manager
        windowManager.addView(overlayView, params);

        // startCountdown();

        Log.i("hamedhamedhamed", "logo overlay onCreate");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        // Remove the overlay view from the window manager
        if (overlayView != null) {
            windowManager.removeView(overlayView);
        }

        Log.i("hamedhamedhamed", "logo overlay onDestroy");

    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

//    private Job job;

//    private void startCountdown() {
//        job = CoroutineScope.INSTANCE.launch(Dispatchers.getIO(), () -> {
//            int displayLogoTime = 5;
//            while (displayLogoTime > 0) {
//                displayLogoTime--;
//                try {
//                    delay(1000); // Delay for 1 second (adjust as needed)
//                } catch (InterruptedException e) {
//                    e.printStackTrace();
//                }
//            }
//            // MyApplication.doorsOverlayCountdown = 6;
//            stopSelf();
//            return null;
//        });
//    }
}
