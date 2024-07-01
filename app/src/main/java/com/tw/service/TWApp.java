package com.tw.service;

import android.app.Application;
import android.content.Intent;
import android.util.Log;

public class TWApp extends Application {

	public static int reverseVolume = 50 ;

	public static final int saina = 0;
	public static final int quick = 1;
	public static final int sp100Sd = 2;
	public static final int sp100Hb = 3;
	public static final int atlas = 4;
	public static final int sahand = 5;
	public static final int p90 = 6;
	public static  int carModel = 2;

	@Override
	public void onCreate() {
		startService(new Intent(this, TWService.class));
	}
}
