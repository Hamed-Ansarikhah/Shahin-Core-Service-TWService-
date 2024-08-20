package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import com.tw.service.TWApp;

public class UartReceiver extends BroadcastReceiver {

    private SharedPreferences sp;

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String statusType = intent.getExtras().getString("Status_Type","");

            sp = context.getSharedPreferences(context.getPackageName(), Context.MODE_PRIVATE);

            Log.i("UartReceiver", "onReceive extra statusType : " + statusType);
            switch (statusType){
                case "CarModel":

                    String carModel = intent.getExtras().getString("CarModel", TWApp.carModel+"");
                    try {
                        if(Integer.parseInt(carModel)!=TWApp.carModel){
                            TWApp.carModel = Integer.parseInt(carModel);

                            SharedPreferences.Editor editor = sp.edit();
                            editor.putString("CarModel", carModel);
                            editor.apply();
                        }

                    } catch (NumberFormatException e) {
                        throw new RuntimeException(e);
                    }



                    Log.i("UartReceiver", "onReceive extra carModel : " + carModel);
                    break;
                case "CarManufacturer":

                    String carManufacturer = intent.getExtras().getString("CarManufacturer", TWApp.carManufacturer+"");
                    try {
                        if(Integer.parseInt(carManufacturer)!=TWApp.carManufacturer){
                            TWApp.carManufacturer = Integer.parseInt(carManufacturer);

                            SharedPreferences.Editor editor = sp.edit();
                            editor.putString("CarManufacturer", carManufacturer);
                            editor.apply();
                        }

                    } catch (NumberFormatException e) {
                        throw new RuntimeException(e);
                    }



                    Log.i("UartReceiver", "onReceive extra carManufacturer : " + carManufacturer);

                    break;
            }
        }catch (Exception e) {
            e.printStackTrace();
        }
    }
}