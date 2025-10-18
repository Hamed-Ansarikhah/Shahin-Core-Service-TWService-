package com.tw.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tw.service.TWApp;

public class TireStatusReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        Log.i("twservice TireStatusReceiver", "onReceive");

        if (intent != null && intent.getExtras() != null) {
            android.os.Bundle extras = intent.getExtras();
            TWApp.tpmsErrStateFL = extras.getBoolean("fl", false);
            TWApp.tpmsErrStateFR = extras.getBoolean("fr", false);
            TWApp.tpmsErrStateRL = extras.getBoolean("rl", false);
            TWApp.tpmsErrStateRR = extras.getBoolean("rr", false);
        }

        Log.i("twservice TireStatusReceiver", "tpmsErrState fl-fr-rl-rr : " + TWApp.tpmsErrStateFL + "-" + TWApp.tpmsErrStateFR + "-" + TWApp.tpmsErrStateRL + "-" + TWApp.tpmsErrStateRR);


    }

}
