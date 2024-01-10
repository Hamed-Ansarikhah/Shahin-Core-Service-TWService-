package com.tw.service;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;

public class SRActivity extends Activity {
    public static final String TAG = "SRActivity";

    private TWTW mTW = null;

	private Handler mHandler = new Handler() {
		@Override
		public void handleMessage(Message msg) {
			switch(msg.what) {
			case 0x8202:
			case 0x0202:
				if(msg.arg1 == 0x03) {
					if(msg.arg2 == 0x00) {
						finish();
					}
				}
				if(msg.arg1==0x05)
				{
					mHandler.postDelayed(new Runnable() {
						@Override
						public void run() {
							finish();
						}
					}, 3000);
				}
				else if(msg.arg1==0x09)
				{
					finish();
				}
				break;
			case 0x020c:
			case 0x020b:
			case 0x9f1c:
				finish();
				break;
			}
		}
	};

    @Override
    public void onCreate(Bundle savedInstanceState) {
    	super.onCreate(savedInstanceState);
		mTW = TWTW.open();
		mTW.addHandler(TAG, mHandler);
    }

    @Override
	protected void onDestroy() {
		mTW.removeHandler(TAG);
		mTW.close();
		mTW = null;
		super.onDestroy();
	}
}