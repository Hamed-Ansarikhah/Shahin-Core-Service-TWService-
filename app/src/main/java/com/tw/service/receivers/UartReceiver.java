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
                    }

                    Log.i("UartReceiver", "onReceive extra carManufacturer : " + carManufacturer);

                    break;
                case "RPA":
                    String rpaIsEnable = intent.getExtras().getString("RPA", TWApp.rpaIsEnable+"");

                    try {
                        TWApp.rpaIsEnable = Integer.parseInt(rpaIsEnable);
                    } catch (Exception e) {
                    }


                    SharedPreferences.Editor editor = sp.edit();
                    editor.putString("RPA_ENABLE", rpaIsEnable);
                    editor.apply();

                    Log.i("UartReceiver", "rpa : " + rpaIsEnable);

                    // --- The new broadcast code from above goes here ---
                    final String ACTION_RPA_UPDATE = "com.tw.service.ACTION_RPA_UPDATE";
                    Intent rpaUpdateIntent = new Intent(ACTION_RPA_UPDATE);
                    rpaUpdateIntent.putExtra("RPA_VALUE", rpaIsEnable);
                    context.sendBroadcast(rpaUpdateIntent);
                    Log.d("UartReceiver", "RPA update broadcast sent.");
                    // --- End of new code ---


                    break;

            }
        }catch (Exception e) {
            e.printStackTrace();
        }
    }
}