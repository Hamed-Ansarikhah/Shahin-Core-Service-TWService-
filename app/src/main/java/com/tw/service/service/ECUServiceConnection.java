package com.tw.service.service;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;

import com.hooshafzar.uart.IECUServiceCallbackInterface;
import com.hooshafzar.uart.IECUServiceInterface;

public class ECUServiceConnection {

    private Context context;
    private boolean isServiceBound = false;
    private boolean isServiceConnected = false;
    private Handler handler = new Handler(Looper.getMainLooper());
    private IECUServiceInterface ecuService;
    private IECUServiceCallbackInterface callback;

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.i("TAG", "onServiceConnected: ");
            isServiceConnected = true;
            ecuService = IECUServiceInterface.Stub.asInterface(service);
            try {
                if (callback != null) {
                    ecuService.registerCallback(callback);
                }
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.i("TAG", "onServiceDisconnected: ");
            isServiceConnected = false;
            if (isServiceBound) {
                // Reconnect for 60 seconds
                final int maxReconnectAttempts = 60;
                final int[] reconnectAttempts = {0};
                final long delayMillis = 1000L; // 1 second

                Runnable reconnectRunnable = new Runnable() {
                    @Override
                    public void run() {
                        Log.i("TAG", "Reconnecting to service: " + reconnectAttempts[0]);
                        if (!isServiceConnected && reconnectAttempts[0] < maxReconnectAttempts) {
                            bindToService(context);
                            reconnectAttempts[0]++;
                            handler.postDelayed(this, delayMillis);
                        } else {
                            handler.removeCallbacks(this);
                        }
                    }
                };

                handler.postDelayed(reconnectRunnable, delayMillis);
            } else {
                if (ecuService != null && callback != null) {
                    try {
                        ecuService.unregisterCallback(callback);
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                    ecuService = null;
                }
            }
        }
    };

    public ECUServiceConnection(Context context) {
        this.context = context;
    }

    public void bindToService(Context context) {
        Intent intent = new Intent(ACTION_ECU_SERVICE);
        intent.setPackage(UART_PACKAGE_NAME);
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
        isServiceBound = true;
    }

    public void unbindFromService(Context context) {
        Log.i("TAG", "unbindFromService: ");
        if (ecuService != null && callback != null) {
            try {
                ecuService.unregisterCallback(callback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        context.unbindService(serviceConnection);
        isServiceBound = false;
    }

    public void setCallback(IECUServiceCallbackInterface callback) {
        this.callback = callback;
    }

    private static final String ACTION_ECU_SERVICE = "com.hooshafzar.uart.service.HAfzarECUService";
    private static final String UART_PACKAGE_NAME = "com.hooshafzar.uart";
}
