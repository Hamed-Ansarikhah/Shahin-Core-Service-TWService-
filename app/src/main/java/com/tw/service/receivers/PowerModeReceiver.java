package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.tw.service.TWService;

public class PowerModeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean powerMode = intent.getExtras().getBoolean("POWERMODE",false);
        TWService twService = TWService.instance.get();
        if(twService!=null) {

                twService.powerMode(powerMode,false);

        }


    }
}
