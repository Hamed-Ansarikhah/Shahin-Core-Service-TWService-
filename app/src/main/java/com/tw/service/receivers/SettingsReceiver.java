package com.tw.service.receivers;

import static com.tw.service.TWService.mTW;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Handler;
import android.content.res.Configuration;
import android.os.LocaleList;
import android.os.PowerManager;
import android.util.Log;
import com.tw.service.TWApp;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Objects;

public class SettingsReceiver extends BroadcastReceiver {
    public static final String RESET_FACTORY_ACTION = "com.hooshafzar.RESET_FACTORY";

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

            if(Objects.equals(intent.getAction(), RESET_FACTORY_ACTION)){
                Log.d("SettingsReceiverTW", "onReceive: action reset factory");
                // clear all shared preferences
                SharedPreferences.Editor editor = sp.edit();
                editor.clear();
                editor.apply();

//                 clear data of apps
                Runtime.getRuntime().exec("pm clear " + "com.tw.bt");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.launcher2");
                //music
//                Runtime.getRuntime().exec("pm clear " + "com.lasuak.kvplayer");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.musicplayer");
                //video
//                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.videoplayer.shahin");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.videoplayer");
                //gallery
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.imageplayer.shahin");
                //EQ
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.shahineq");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.fp");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.uart");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.carinformation");
                Runtime.getRuntime().exec("pm clear " + "com.hooshafzar.settings");

                //turn touch beep off
                mTW.write(0x0104, 0x00, 0);
                //turn key beep off
                TWApp.keyBeepIsActive = 0;

                //set language to english
                try {
                    Class<?> classActivityManagerNative = Class.forName("android.app.ActivityManagerNative");
                    Method getDefault = classActivityManagerNative.getDeclaredMethod("getDefault");
                    Object objIActivityManager = getDefault.invoke(classActivityManagerNative);
                    Class<?> classIActivityManager = Class.forName("android.app.IActivityManager");
                    Method getConfiguration = classIActivityManager.getDeclaredMethod("getConfiguration");
                    Configuration config = (Configuration) getConfiguration.invoke(objIActivityManager);
                    config.setLocales(new LocaleList(new Locale("en", "US")));
                } catch (Exception e) {
                    e.printStackTrace();
                }
                //reboot
                try {
                    new Handler().postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
                                powerManager.reboot(null);
                            } catch (Exception e) {
                                Log.e("SettingsReceiver", "Reboot failed: " + e.getMessage());
                            }
                        }
                    }, 3000);
                } catch (Exception e) {
                    Log.e("SettingsReceiver", "Delayed reboot setup failed: " + e.getMessage());
                }
            }


        }catch (Exception e) {
            e.printStackTrace();
        }
    }
}