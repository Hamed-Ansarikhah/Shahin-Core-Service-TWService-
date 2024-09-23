package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import com.tw.service.TWApp;

public class SettingsReceiver extends BroadcastReceiver {

    private SharedPreferences sp;

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            int isActive = intent.getExtras().getInt("beepkey_isactive",0);

            sp = context.getSharedPreferences(context.getPackageName(), Context.MODE_PRIVATE);

            Log.i("SettingsReceiver", "onReceive extra beep isActive : " + isActive);

                        if(isActive!=TWApp.keyBeepIsActive){
                            TWApp.keyBeepIsActive = isActive;

                            SharedPreferences.Editor editor = sp.edit();
                            editor.putInt("beepkey_isactive", isActive);
                            editor.apply();
                        }

        }catch (Exception e) {
            e.printStackTrace();
        }
    }
}