package com.tw.service.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;

import com.tw.service.R;

public class SoundEffectPlayer {
    private static ToneGenerator toneGenerator;

    public static void init(Context context) {
        if (toneGenerator == null) {
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
//            toneGenerator.setAudioAttributes(audioAttributes);
//            toneGenerator.
        }
    }

    public static void playBeepSound() {
        if (toneGenerator != null) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2);

        }
    }

    public static void release() {
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}