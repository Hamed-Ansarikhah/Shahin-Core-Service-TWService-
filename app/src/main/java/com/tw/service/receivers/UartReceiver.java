package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tw.service.TWApp;

public class UartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String statusType = intent.getExtras().getString("statusType","");
            switch (statusType){
                case "CarModel":

                    int carModel = intent.getExtras().getInt("CarModel", TWApp.carModel);

                    Log.i("UartReceiver", "onReceive extra "+carModel);
                    break;
                case "CarManufacturer":

                    break;
            }
        }catch (Exception e) {
            e.printStackTrace();
        }
    }
}