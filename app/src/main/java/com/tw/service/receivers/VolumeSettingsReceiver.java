package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import com.tw.service.TWApp;
import com.tw.service.TWService;

public class VolumeSettingsReceiver extends BroadcastReceiver {

    private SharedPreferences sp;

    @Override
    public void onReceive(Context context, Intent intent) {

        sp = context.getSharedPreferences(context.getPackageName(), Context.MODE_PRIVATE);


        int reverseVolume = intent.getExtras().getInt("REVERSEVOLUME",-1);
            boolean hide = intent.getExtras().getBoolean("HIDE",false);

            Log.i("VolumeSettingsReceiver","reverseVolume "+reverseVolume+" - hide : "+hide);

            if(reverseVolume>-1) {
                TWApp.reverseVolume = reverseVolume ;

                SharedPreferences.Editor editor = sp.edit();
                editor.putInt("REVERSE_VOLUME", reverseVolume);
                editor.apply();
            }

        if(hide) {
            TWService twService = TWService.instance.get();
            if (twService != null) {
                twService.mVolumePanel.hide();
            }
        }
    }


}
