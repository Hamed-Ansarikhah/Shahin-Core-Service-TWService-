package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tw.service.TWApp;
import com.tw.service.TWService;

public class VolumeSettingsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {

            int reverseVolume = intent.getExtras().getInt("REVERSEVOLUME",-1);
            boolean hide = intent.getExtras().getBoolean("HIDE",false);

            Log.i("VolumeSettingsReceiver","reverseVolume "+reverseVolume+" - hide : "+hide);

            if(reverseVolume>-1) TWApp.reverseVolume = reverseVolume ;

        if(hide) {
            TWService twService = TWService.instance.get();
            if (twService != null) {
                twService.mVolumePanel.hide();
            }
        }
    }


}
