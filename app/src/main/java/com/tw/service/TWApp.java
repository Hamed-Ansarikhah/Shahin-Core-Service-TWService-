package com.tw.service;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import com.tw.service.BuildConfig;
import com.tw.service.utils.ReleaseTree;

import timber.log.Timber;

public class TWApp extends Application {

	public static int reverseVolume = 100 ;

	public static int volumeMax = 40 ;


	public static final int saina = 0;
	public static final int quick = 1;
	public static final int sp100Sd = 2;
	public static final int sp100Hb = 3;
	public static final int atlas = 4;
	public static final int sahand = 5;
	public static final int p90 = 6;


	public static final int saipa = 0;
	public static final int pk = 2;


	public static  int carModel = 2;
	public static  int carManufacturer = 0;

	public static  int keyBeepIsActive = 0;
    public static boolean tpmsErrStateFL = false;
	public static boolean tpmsErrStateFR = false;
	public static boolean tpmsErrStateRL = false;
	public static boolean tpmsErrStateRR = false;
	public static int rpaIsEnable = 1;
//    public static String systemPassword = "111111";
//	public static boolean isPassWordEntered = false;


	private SharedPreferences sp;


	@Override
	public void onCreate() {

		super.onCreate();
        if (BuildConfig.DEBUG) {
            Timber.plant(new Timber.DebugTree());
        } else {
            Timber.plant(new ReleaseTree());
        }
		SharedPreferences prefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);

		startService(new Intent(this, TWService.class));

		try {
			carModel = Integer.parseInt(prefs.getString("CarModel", "2"));
		} catch (NumberFormatException e) {
		}

		try {
			carManufacturer = Integer.parseInt(prefs.getString("CarManufacturer", "0"));
		} catch (NumberFormatException e) {
		}

		try {
			keyBeepIsActive = prefs.getInt("beepkey_isactive", 0);
		} catch (NumberFormatException e) {
		}

		try {
			rpaIsEnable = Integer.parseInt(prefs.getString("RPA_ENABLE", "1"));
		} catch (NumberFormatException e) {
		}

		try {
			reverseVolume = prefs.getInt("REVERSE_VOLUME", 100);
		} catch (NumberFormatException e) {
		}

	}
}
