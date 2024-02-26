package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tw.service.TWApp;

public class VolumeSettingsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {

            int reverseVolume = intent.getExtras().getInt("REVERSEVOLUME",-1);

            Log.i("VolumeSettingsReceiver","reverseVolume "+reverseVolume);

            if(reverseVolume>-1) TWApp.reverseVolume = reverseVolume ;

    }


}
