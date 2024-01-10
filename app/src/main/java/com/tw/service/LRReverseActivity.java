package com.tw.service;

import android.app.Activity;
import android.hardware.Camera;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.provider.Settings;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.widget.FrameLayout;

public class LRReverseActivity extends Activity implements SurfaceHolder.Callback {
    private static final String TAG = "LRReverseActivity";

    private static final int GONE = 0xff00;
    private static final int SIGNAL = 0xff0f;
    private static final int EXIT = 0xff01;

    private TWTW mTW = null;
    private Camera mCamera = null;
    private int mCameraId = 4;
    private SurfaceView mSurfaceView = null;
	private FrameLayout mWarningImage;
	private int mCount = 0;
	private int mSignalCount = 0;
	private int mSignalType = 0;

	private int w = 1024, h = 600;
	private boolean mPreview = false;
	private boolean mMirror = false;
	public void setPreview(boolean on) {
		if (on && !mPreview) {
			mPreview = true;
			if(mCamera != null) {
				mSurfaceView.setVisibility(View.VISIBLE);
				//mCamera.startPreview();
			}
		} else if (!on && mPreview) {
			if(mCamera != null) {
				mCamera.stopPreview();
				mSurfaceView.setVisibility(View.GONE);
			}
			mPreview = false;
		}
	}

    private void startPreview() {
		mWarningImage.setVisibility(View.GONE);
		mCount = 0;
		mHandler.removeMessages(SIGNAL);
		mHandler.sendEmptyMessageDelayed(SIGNAL, 300);
	}

	private RelativeLayout mHB;
	
	private int getSysClassNode(String name)
	{
		int v = 0;
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader(name));
				String s = br.readLine();
				v = Integer.parseInt(s);
			} catch (Exception e) {
			} finally {
				if(br != null) {
					br.close();
				}
			}
		} catch (Exception e) {
		}
		return v;
	}
	
	private void setSysClassNode(String name, String data)
	{
		try {
			BufferedWriter bw = null;
			try {
				bw = new BufferedWriter(new FileWriter(name));
				bw.write(data);
				bw.flush();
			} catch (Exception e) {
			} finally {
				if(bw != null) {
					bw.close();
				}
			}
		} catch (Exception e) {
		}
	}
	
	private int getSignal(){
		return getSysClassNode("/sys/devices/tp2850/signal");
	}
	
	private int getRealSignal(){
		return getSysClassNode("/sys/devices/tp2850/realsignal");
	}
	
	private int getSignalType(){
		return getSysClassNode("/sys/devices/tp2850/type");
	}
	
	private void setChannel(int ch)
	{
		if(mTW!=null)
		mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/channel "+ch);
	}
	
	private void setAnalogInputColor(int brightness,int contrast,int saturation)
	{
		if(mTW!=null)
		{
			mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/brightness "+brightness);
			mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/contrast "+contrast);
			mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/saturation "+saturation);
		}
	}
	
	public static final int ACTIVITY_RUSEME = 0x07;
	public static final int ACTIVITY_PAUSE = 0x87;
	
	private int mService = 0;	
	public void requestService(int activity) {
		mService = activity;
		//mTWUtil.write(REQUEST_SERVICE, activity);
	}

	private Handler mHandler = new Handler() {
		@Override
		public void handleMessage(Message msg) {
			switch(msg.what) {
//			case 0x020c:
//				if(msg.arg1 == 0) {
//					finish();
//					break;
//				}
//				break;
			case SIGNAL:
				removeMessages(SIGNAL);
				if((mService&0x80)==0x80) break;
				mCount++;
				//if(mTW.write(0x9f1d, mCameraId - 4) != 0) {
				if(getSignal() != 0){
					if(mSignalType!=getSignalType())
					{
						mSignalType = getSignalType();
						closeCamera();
						openCamera();
					}
					else
					//setPreview(true);
					mWarningImage.setVisibility(View.GONE);
					mCount = 0;
					if(mSignalCount<12)
					mSignalCount++;
					else if(mSignalCount==12)
					{
						mSignalCount++;
						if(getRealSignal()==0)
						{
							closeCamera();
							openCamera();
						}
					}
				} else {
					//setPreview(false);
					if(mCount==5)
					{
						closeCamera();
						openCamera();
					}
					if(mCount > 10) {
						mWarningImage.setVisibility(View.VISIBLE);
						mCount = 0;
					}
				}
				sendEmptyMessageDelayed(SIGNAL, 100);
				break;
			case GONE:
				mHB.setVisibility(View.GONE);
				break;
			case EXIT:
				finish();
				break;
			}
		}
	};

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.lrreverse);
		mTW = TWTW.open();
		setChannel(1);
        mWarningImage = (FrameLayout)findViewById(R.id.warning_image);
        mSurfaceView = (SurfaceView)findViewById(R.id.surface_view);
		SurfaceHolder holder = mSurfaceView.getHolder();
		holder.addCallback(this);
		holder.setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);
        mHB = (RelativeLayout)findViewById(R.id.hb);
        
        int exitDelay=Settings.System.getInt(getContentResolver(), "SYSTEM_FOWARD_SWITCH", 0);
        if (exitDelay!=0) {
			switch (exitDelay) {
			case 1://延迟10s后关闭
				mHandler.sendEmptyMessageDelayed(EXIT, 10000);
				break;
			case 2://延迟15s后关闭
				mHandler.sendEmptyMessageDelayed(EXIT, 15000);			
				break;
			case 3://延迟20s后关闭
				mHandler.sendEmptyMessageDelayed(EXIT, 20000);
				break;

			default:
				break;
			}
			if(mTW!=null)
			mMirror = (mTW.write(0xfff3, 0, 0, "car_reverse\nmirror")&0x02) == 0x02;
		}
    }
	
	private void openCamera()
	{
		if((mService&0x80)==0x80) return;
		if(mCamera == null) {
			try {
				setAnalogInputColor(100, 100, 100);
				mCamera = Camera.open(mCameraId);
				Camera.Parameters param = mCamera.getParameters();			
				param.setPreviewSize(1920, 480);
				mCamera.setParameters(param);
				
				// if(mMirror) mCamera.setCameraFlipStatus(1);
				// else mCamera.setCameraFlipStatus(0);
			} catch (Exception e) {
			}
		}
		startPreview();
		setPreview(true);
		mSignalCount = 0;
	}
	
	private void closeCamera()
	{
		if((mService&0x80)==0x80) return;
		setPreview(false);
		if(mCamera != null) {
			mCamera.release();
			mCamera = null;
		}
	}

	@Override
	protected void onDestroy() {
		mTW.sendHandler(TWService.TAG, 0x020c, 0);
		mTW.close();
		mTW = null;
		super.onDestroy();
	}

	@Override
	protected void onPause() {
		mTW.write(0x020c, 0x00);
		mHandler.removeMessages(EXIT);
		mTW.removeHandler(TAG);
		mHandler.removeMessages(SIGNAL);
		//setPreview(false);
		closeCamera();
		mWarningImage.setVisibility(View.GONE);
		/*
		if(mCamera != null) {
			mCamera.release();
			mCamera = null;
		}*/
		requestService(ACTIVITY_PAUSE);
		super.onPause();
	}

	@Override
	protected void onResume() {
		super.onResume();
		setChannel(1);
		mTW.addHandler(TAG, mHandler);
		changCameraId();
		requestService(ACTIVITY_RUSEME);
		mTW.write(0x020c, 0x01);
		if(TWService.getSystemVersion().startsWith("ZHC")){
			mTW.write(0x0301, (1<<7) | (1<<6), 0x0e);
		}else{
			mTW.write(0x0301, (1<<7) | (1<<6), 0x06);
		}
		//try {
		//	mCamera = Camera.open(mCameraId);
			//mCamera.setAnalogInputColor(32, 102, 100);
		//} catch (Exception e) {
		//}
		//startPreview();
		openCamera();
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		switch(event.getActionMasked()) {
		case MotionEvent.ACTION_DOWN: {
			if(mHB.getVisibility() != View.VISIBLE) {
				mHB.setVisibility(View.VISIBLE);
				mHandler.removeMessages(GONE);
				mHandler.sendEmptyMessageDelayed(GONE, 2000);
			}
			break;
		}
		case MotionEvent.ACTION_UP:
			break;
		case MotionEvent.ACTION_MOVE:
			break;
		case MotionEvent.ACTION_CANCEL:
			break;
		}
		return super.onTouchEvent(event);
	}
	
	public void onClick(View v) {
    	switch(v.getId()) {
    	case R.id.back:
    		finish();
    		break;
    	}
    }

	@Override
	public void surfaceChanged(SurfaceHolder holder, int format, int _w, int _h) {
		w = _w;
		h = _h;
	}

	@Override
	public void surfaceCreated(SurfaceHolder holder) {
		try {
			if(mCamera != null) {
				mCamera.setPreviewDisplay(holder);
				mCamera.startPreview();
			}
		} catch (Exception e) {
		}
	}

	@Override
	public void surfaceDestroyed(SurfaceHolder holder) {
		if(mCamera != null) {
			mCamera.stopPreview();
		}
	}
	private boolean isContainsN6502() {
		return getSystemVersion().contains("N6502");
	}
	
	static String getSystemVersion(){
        String systemVersion = "";
        try {
               String v1 = SystemProperties.get("ro.tw.version");
               if(v1 != null && v1.length() > 0) {
                   systemVersion = v1;
               }
              BufferedReader br = null;
              try {
                   br = new BufferedReader(new FileReader("/system/etc/version"));
                   String v2 = br.readLine();
                   if(v2 != null && v2.length() > 0) {
                        systemVersion = v2;
                   }
                   } catch (Exception e) {
              } finally {
                   if(br != null) {
                        br.close();
                        br = null;
                   }
              }
              } catch (Exception e) {
              }
        if(TextUtils.isEmpty(systemVersion)){
              return systemVersion;
        }
        int index = systemVersion.lastIndexOf("_")+1;
        systemVersion = systemVersion.substring(index);
        return systemVersion;
   }
	
	private void changCameraId(){
		if (isContainsN6502()) {
			mCameraId = 4;
		}else{
			mCameraId = 4;
		}
	}
}