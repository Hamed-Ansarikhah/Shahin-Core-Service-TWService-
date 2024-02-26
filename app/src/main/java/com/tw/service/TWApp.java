package com.tw.service;

import android.app.Application;
import android.content.Intent;
import android.util.Log;

public class TWApp extends Application {

	public static int reverseVolume = 50 ;
	@Override
	public void onCreate() {
		startService(new Intent(this, TWService.class));
	}
}
