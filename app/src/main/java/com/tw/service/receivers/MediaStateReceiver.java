package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tw.service.TWService;

import java.lang.ref.WeakReference;
import java.util.Objects;

public class MediaStateReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            boolean isPlaying = Objects.requireNonNull(intent.getExtras()).getBoolean("isPlaying", false);
            String mediaType = intent.getExtras().getString("mediaType", "");


            Log.i("MediaStateReceiver", "onReceive extra isPlaying : " + isPlaying);
            Log.i("MediaStateReceiver", "onReceive extra mediaType : " + mediaType);

            try {
                WeakReference<TWService> twService = TWService.instance;

                switch (mediaType) {
                    case "music":
                        if (twService != null) {
                            twService.get().mTW.write(40465, 192, isPlaying ? 3 : 131);
                        }
                        break;
                    case "video":
                        if (twService != null) {
                            twService.get().mTW.write(40465, 192, isPlaying ? 9 : 137);
                        }
                        break;
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }


        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
