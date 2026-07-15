package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import timber.log.Timber;

import com.tw.service.TWService;
import com.tw.service.utils.TopAppHandler;

import java.lang.ref.WeakReference;
import java.util.Objects;

public class MediaStateReceiver extends BroadcastReceiver {

    private static final String MUSIC_PLAYER_PACKAGE = "com.hooshafzar.musicplayer";
    private static final String MUSIC_PLAYER_RECEIVER =
            "com.hooshafzar.musicplayer.receivers.MediaStateReceiver";
    private static final String ACTION_MEDIA_STATE = "com.hooshafzar.ACTION_MEDIA_STATE";

    private static boolean isMusicPlayerInForeground(Context context) {
        return MUSIC_PLAYER_PACKAGE.equals(TopAppHandler.getTopApplication(context));
    }

    private static void sendMusicPauseBroadcast(Context context) {
        Intent intent = new Intent(ACTION_MEDIA_STATE);
        intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        intent.setComponent(new ComponentName(MUSIC_PLAYER_PACKAGE, MUSIC_PLAYER_RECEIVER));
        intent.putExtra("playPauseState", "pause");
        context.sendBroadcast(intent);
        Timber.i("sendMusicPauseBroadcast: paused background music player");
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            boolean isPlaying = Objects.requireNonNull(intent.getExtras()).getBoolean("isPlaying", false);
            String mediaType = intent.getExtras().getString("mediaType", "");


            Timber.i("onReceive extra isPlaying : " + isPlaying);
            Timber.i("onReceive extra mediaType : " + mediaType);

            try {
                WeakReference<TWService> twService = TWService.instance;


                switch (mediaType) {
                    case "music":
                        if (twService != null && twService.get() != null) {
                            TWService svc = twService.get();
                            if (isPlaying) {
                                if (isMusicPlayerInForeground(context)) {
                                    svc.mTW.write(40465, 192, 3);
                                } else if (svc.mSource != 0x03) {
                                    Timber.i("background play while active source is not music: pause music instead of source request");
                                    sendMusicPauseBroadcast(context);
                                }
                            } else {
                                svc.mTW.write(40465, 192, 131);
                            }
                        }
                        break;
                    case "video":
                        if (twService != null) {
                            twService.get().mTW.write(40465, 192, isPlaying ? 9 : 137);
                        }
                        break;
                }
            } catch (Exception e) {
            }


        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
