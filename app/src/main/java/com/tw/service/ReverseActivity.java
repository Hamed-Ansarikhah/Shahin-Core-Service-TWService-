package com.tw.service;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.hardware.Camera;
import android.hardware.Camera.Parameters;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.tw.john.TWUtil;
import timber.log.Timber;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.WindowManager;
import android.view.WindowManager.LayoutParams;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.google.gson.Gson;
import com.hooshafzar.uart.IECUServiceCallbackInterface;
import com.tw.service.data.model.PowerDistributionData;
import com.tw.service.data.model.RearSensorState;
import com.tw.service.service.ECUServiceConnection;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;


public class ReverseActivity extends Activity implements SurfaceHolder.Callback {

	private ECUServiceConnection serviceConnection;
	Handler handler = new Handler(Looper.getMainLooper());
	Handler mainHandler = new Handler(Looper.getMainLooper());
	private static final int BLINK_INTERVAL = 500; // Blink interval in milliseconds
	private boolean isLeftBlinking = false;
	private boolean isRightBlinking = false;
	private Runnable leftBlinkRunnable;
	private Runnable rightBlinkRunnable;
	private Thread leftThread;
	private Thread rightThread;
	private static final String TAG = "ReverseActivity";

	public static final int REQUEST_REVERSE = 0x0304;
	public static final int REQUEST_REVERSE2 = 0x9e14;
	private static final int REVERSE_CHECK = 0xff00;
	private static final int CAR_BRIGHTNESS = 0xff01;
	private static final int CAR_CONTRAST = 0xff02;
	private static final int CAR_SATURATION = 0xff03;
	private static final int CAR_CAMERA_HIDE = 0xff04;
	private static final int OPEN = 0xff0d;
	private static final int CAMERA_HIDE = 0xff0e;
	private static final int SIGNAL = 0xff0f;

	private TWTW mTW = null;
	private Camera mCamera = null;
	// private int mCameraId = TWTW.mCameraId;
	private SurfaceView mSurfaceView = null;
	private FrameLayout mWarningImage;
	private int mCount = 0;
	private int mSignal = 0;
	private int mSignalCount = 0;
	private int mSignalConfirm = 0;
	private int mMcuReverse = 0;
	private int mWaitMcuReverseCount = 0;
	private static boolean isSignal = false;
	private int mSignalType = 0;

	private int w = 1024, h = 600;
	private boolean mPreview = false;

	private float reverseVolumeRatio = 0.5f ;
	private int lastVolumeLevel = 15 ;

	private final BroadcastReceiver rpaUpdateReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			// Check if the received broadcast has the action we are interested in.
			if ("com.tw.service.ACTION_RPA_UPDATE".equals(intent.getAction())) {
				Timber.d("RPA update received. Updating sensor images.");

				int rpaIsEnable = 1 ;
                try {
                    rpaIsEnable = Integer.parseInt(intent.getExtras().getString("RPA_VALUE","1"));
                } catch (Exception e) {
                }

                if(rpaIsEnable==1){
					ivRLSensor.setImageResource(R.drawable.rear_r6);
					ivRRSensor.setImageResource(R.drawable.rear_l6);
				}else{
					ivRLSensor.setImageResource(R.drawable.rear_r0);
					ivRRSensor.setImageResource(R.drawable.rear_l0);
				}

			}
		}
	};
	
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
		if (isCvbsCamera() || is2850Camera())//CVBS/AHD
		{
			mSignalType = getSignalType();
			setPreview(true);
		}
		mWarningImage.setVisibility(View.GONE);
	}

	private CameraView mCameraView;
	private CarCameraView mCarCameraView;
	private int mCarCameraBringtness = 20;
	private int mCarCameraContrast = 20;
	private int mCarCameraSaturation = 20;
	private int mRadarVoice = -1;
	private int mRadar = -1;
	private int mRadarSet = -1;
	private RelativeLayout mReverse;
	private RelativeLayout mRReverse;
	private LinearLayout mBReverse;
	private LinearLayout mBReverse2;
	private LinearLayout mBReverse3;
	private LinearLayout mBReverse4;
	private LinearLayout mBReverse5;
	private LinearLayout lin_settings;
	private LinearLayout mBReverse6;
	private Switch switch_settings_item1, switch_settings_item2;
	private TextView mFReverseD;
	private TextView mRReverseD;
	private ImageView mLreverse;
	private ImageView mLreverse2;
	private ImageView ivFrontLeftDoor;
	private ImageView ivFrontRightDoor;
	private ImageView ivRearLeftDoor;
	private ImageView ivRearRightDoor;
	private ImageView ivTrunkDoor;
	private ImageView ivHoodDoor;
	private ImageView ivSunroofDoor;

	private ImageView car_top_view;

	private ImageView tires_red_fl;
	private ImageView tires_red_fr;
	private ImageView tires_red_rl;
	private ImageView tires_red_rr;


	private ImageView ivFrontLeftDoor_closed;
	private ImageView ivFrontRightDoor_closed;
	private ImageView ivRearLeftDoor_closed;
	private ImageView ivRearRightDoor_closed;


	private ImageView ivRLSensor;
	private ImageView ivRRSensor;
	private RadarView mRV;
	//private boolean mMirror = false;
	private static Drawable mDrawable = null;
	private int mSW = 24;
	private boolean isFRadar = false;
	private boolean isInvalid = false;
	private ImageView mCamera_settings;
	private RelativeLayout rl_reverse3;
	private ReverseLineRuler reverseLineRuler;
	private Button btnAdjust;
	private Button btnReset;
	private int btnState = 0;
	private int reversingRulerState = 0;

	private int toV(int v, int m) {
		return v < m ? v * 11 / m + 1 : 0;
	}

	private int toV1(int v, int m) {
		return v < m ? v + 1 : 0;
	}

	private int toV2(int v) {
		return v >= 5 ? 0 : (v + 1) << 1;
	}

	private int toV11(int v) {
		if (v == 0) {
			return 1;
		} else if (v > 0xa5) {
			return 0;
		} else {
			return (v - 1) / 15 + 1;
		}
	}

	private int toV22(int v) {
		return v << 1;
	}

	private int getSysClassNode(String name) {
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
			if(isCvbsCamera()||(is2850Camera()))
			{
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/brightness "+brightness);
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/contrast "+contrast);
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp2850/saturation "+saturation);
			}
			else
			{
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/brightness "+brightness);
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/contrast "+contrast);
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/saturation "+saturation);
			}
		}
	}
	
	private boolean isCvbsCamera()
	{
		if(((TWTW.mCsiuse>=255)&&(TWTW.mTvdtype==2))
		||((TWTW.mCsiuse<=2)&&(TWTW.mTvdtype==1))
		)//CVBS
		return true;
		return false;
	}
	
	private boolean is2850Camera()
	{
		if((TWTW.mCsiuse<255)&&(TWTW.mTvdtype==1))//AHD
		return true;
		return false;
	}
	
	private boolean is720PCamera()
	{
		if(TWTW.mCsiuse<255)
		{
			if(((TWTW.mTvdtype==0)&&(TWTW.mTvdresolution==0||TWTW.mTvdresolution==1))
			||((TWTW.mTvdtype==1)&&(TWTW.mCsiuse==3||TWTW.mCsiuse==4||TWTW.mCsiuse==7||TWTW.mCsiuse==8))	
			)//720P
			return true;
		}
		else
		{
			if(TWTW.mTvdresolution==0||TWTW.mTvdresolution==1)//720P
			return true;
		}
		return false;
	}
	
	private boolean is1080PCamera()
	{
		if(TWTW.mCsiuse<255)
		{
			//if(TWTW.mTvdresolution==2||TWTW.mTvdresolution==3)//1080P
			if(((TWTW.mTvdtype==0)&&(TWTW.mTvdresolution==2||TWTW.mTvdresolution==3))
			||((TWTW.mTvdtype==1)&&(TWTW.mCsiuse==5||TWTW.mCsiuse==6||TWTW.mCsiuse==9||TWTW.mCsiuse==10))
			)//1080P
			return true;
		}
		else
		{
			if(TWTW.mTvdresolution==2||TWTW.mTvdresolution==3)//1080P
			return true;
		}
		return false;
	}

    private Handler mHandler = new Handler(Objects.requireNonNull(Looper.myLooper())) {
		@Override
		public void handleMessage(Message msg) {
			try {
				switch(msg.what) {
				 case CFG_REVERSE_TYPE: {
					 TWUtil tw = new TWUtil(0x11);
					 if(tw.open(null)==0)
					 {
                         tw.write(0xff02, 0, 0, String.format("run_command\nfdt set /soc@03000000/car_reverse tvd_type <0x%x>\nfdt set /soc@03000000/car_reverse csi_used <0x%x>\nfdt save",  mTvd_type,mCsi_type));
						 tw.close();
					 }
                     break;
                 }
				case REVERSE_CHECK:
					mTW.write(0x9e10, 1);
					break;
				case CAMERA_HIDE:
					//mCameraView.hide();
					break;
				case CAR_CAMERA_HIDE:
					mCarCameraView.hide();
					break;
				case CAR_BRIGHTNESS:
					if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {						
						mTW.ssWrite(0xF2, 0x0A,mCarCameraBringtness+30);
					}else if(TWTW.mModel == 0x16){
						mTW.ssWrite(0xc6, 0x47,mCarCameraBringtness+30);							
					}
					break;
				case CAR_CONTRAST:
					if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {						
						mTW.ssWrite(0xF2, 0x0B,mCarCameraContrast+30);
					}else if(TWTW.mModel == 0x16){
						mTW.ssWrite(0xc6, 0x48,mCarCameraContrast+30);						
					}					
					break;
				case CAR_SATURATION:
					if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {						
						mTW.ssWrite(0xF2, 0x0C,mCarCameraSaturation+30);
					}else if(TWTW.mModel == 0x16){
						mTW.ssWrite(0xc6, 0x49,mCarCameraSaturation+30);						
					}
					break;
				case OPEN:
					mSignalConfirm = 0;
					mSignal = -1;
					mCount = 0;	
					Timber.d("OPEN");
					if(mMcuReverse == 0 && ++mWaitMcuReverseCount < 5){
						Timber.d("OPEN1");
						removeMessages(OPEN);
						sendEmptyMessageDelayed(OPEN, 50);
					}else{
						Timber.d("OPEN2");
						openCamera();	
						removeMessages(SIGNAL);
						removeMessages(OPEN);
						sendEmptyMessageDelayed(SIGNAL, 5);
					}	
					
					break;
				case SIGNAL: {
					//Log.d(TAG,"SIGNAL");
					removeMessages(SIGNAL);
					mCount++;
					int signal = 1;//mTW.write(0x9f1d, TWTW.mCameraId - 4);
					if(isCvbsCamera()||is2850Camera())//CVBS/AHD
					{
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
							if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE", 0) != 0) {
								mLreverse.setVisibility(View.VISIBLE);
								if(mDrawable == null) {
									new RTLoader().execute();
								} else {
									if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE_DIRECTION", 0)==0){
										mDrawable.setLevel(mSW/4);
									}else{
										mDrawable.setLevel((48-mSW)/4);
									}
									mLreverse.setBackground(mDrawable);
								}
							}
							/*
							if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE2", 0) != 0) {
								mLreverse2.setVisibility(View.VISIBLE);
							}*/
							if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE2", 0) != 0) {
//								rl_reverse3.setVisibility(View.VISIBLE);rayan
								reversingRulerState=1;
							}else{
								reversingRulerState=0;
							}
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
							if(is720PCamera()||is1080PCamera())
							{
								if(mCount==10)
								{
									closeCamera();
									openCamera();
								}
								if(mCount > 20) {
									mWarningImage.setVisibility(View.VISIBLE);
									mLreverse.setVisibility(View.GONE);
									mLreverse2.setVisibility(View.GONE);
								}
							}
							else
							{
								if(mCount==5)
								{
									closeCamera();
									openCamera();
								}
								if(mCount > 10) {
									mWarningImage.setVisibility(View.VISIBLE);
									mLreverse.setVisibility(View.GONE);
									mLreverse2.setVisibility(View.GONE);
								}
							}
						}
					}
					else
					{
						if(mSignal == -1 && signal!=0){//the first time after open camera
							//Log.d(TAG,"SIGNAL1");
							try {
								setPreview(true);
								mSignal = signal;														
								if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE", 0) != 0) {
									mLreverse.setVisibility(View.VISIBLE);
									if(mDrawable == null) {
										new RTLoader().execute();
									} else {
										if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE_DIRECTION", 0)==0){
											mDrawable.setLevel(mSW/4);
										}else{
											mDrawable.setLevel((48-mSW)/4);
										}
										mLreverse.setBackground(mDrawable);
									}
								}
								/*
								if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE2", 0) != 0) {
									mLreverse2.setVisibility(View.VISIBLE);
								}*/
								if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE2", 0) != 0) {
//									rl_reverse3.setVisibility(View.VISIBLE);//rayan
									reversingRulerState=1;
								}else{
									reversingRulerState=0;
								}
							}catch (Exception e1) {
								mSignalConfirm = 5;
								e1.printStackTrace();
							}
						}
						if(mSignalConfirm > 0){
							if(--mSignalConfirm == 0){
								try {
									//Log.d(TAG,"SIGNAL2");
									setPreview(false);
									mCamera.release();
									mCamera = null;
									mSignal = signal;					
									sendEmptyMessageDelayed(OPEN, 100);//must delay,or camera thread may be die
								} catch (Exception e1) {
									mSignalConfirm = 5;
									e1.printStackTrace();
								}
							}
						}
						if(mSignal == signal) {//-1:first open  0:no single 1:ntsc  2:pal
							////Log.d(TAG,"mSignal = "+mSignal);
							mSignalConfirm = 5;
							mCount = 0;	
							signal = 0;							
						}	
						if(signal == 0) {
							if(!isSignal) {
								if(mCount > 10) {
									mWarningImage.setVisibility(View.VISIBLE);
								}
							}
						} else {
							mWarningImage.setVisibility(View.GONE);
							mLreverse.setVisibility(View.GONE);
							mLreverse2.setVisibility(View.GONE);
							isSignal = true;					
						}
					}						
					sendEmptyMessageDelayed(SIGNAL, 100);
					break;
				}
				case 0x0304:
					mMcuReverse = msg.arg1;
					break;
				case 0x0501: {
					byte[] obj = (byte[])msg.obj;
					if(TWTW.mCType == 1) {
						 if(TWTW.mModel == 0x64&&msg.arg1==0x40){
							mBReverse5.setVisibility(View.GONE);
							mReverse.setVisibility(View.GONE);
							switch (obj[1]&0xff) {
							case 1:
								break;
							case 2:
								break;
							case 3:
								break;
							case 4:
								break;
							case 5:
								break;
							case 6:
								break;
							case 7:
								break;
							case 8:
								break;
							case 9:
								break;
							case 0x0A:
								break;
							}
						}else if(TWTW.mModel == 0xf4) {
							switch(msg.arg2) {
							case 0x30:
								setSW1((obj[1]<<8) | (obj[0] & 0xff));
								break;
							}
						} else if(TWTW.mModel == 0x16) {
							switch(msg.arg1&0xff) {
							case 0x40:
								mMode = (obj[4] & 0xff);
								reverse4modeRefresh(mMode);								
								break;
							case 0xb0:
								mCarCameraBringtness = ((obj[2] & 0xff)-30);
								mCarCameraContrast = ((obj[3] & 0xff)-30);
								mCarCameraSaturation = ((obj[4] & 0xff)-30);
								break;							
							}
						} else if(TWTW.mModel == 0x27) {
							switch(msg.arg1) {
							case 0x22:
							case 0x23:
								if(mRadar == -1) {
									mRadar = 1;
									mReverse.setVisibility(View.VISIBLE);
									if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
								}
								switch(msg.arg1) {
								case 0x22:
									mRV.setRRadar(toV22(obj[0]), toV22(obj[1]), toV22(obj[2]), toV22(obj[3]));
									break;
								case 0x23:
									mRV.setFRadar(toV22(obj[0]), toV22(obj[1]), toV22(obj[2]), toV22(obj[3]));
									break;
								}
								mRV.invalidate();
								break;
							case 0x29:
								setSW5((obj[1]<<8) | (obj[0] & 0xff));
								break;							
							}
						} else if(TWTW.mModel != -1) {
							switch(msg.arg2) {
							case 0x32:
								if(obj[0] == 0x00) {
									if(mRadar == -1) {
										mRadar = 1;
										mReverse.setVisibility(View.VISIBLE);
										if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
									}
									mRV.setRRadar(toV1(obj[2], obj[1]), toV1(obj[3], obj[1]), toV1(obj[4], obj[1]), toV1(obj[5], obj[1]));
									mRV.invalidate();
								}
								break;
							}
						}
					} else if(TWTW.mCType == 2) {
						if(TWTW.mModel == 0xb5) {
							switch(msg.arg1) {
							case 0x1c:
								if(mRadar == -1) {
									mRadar = 1;
									mReverse.setVisibility(View.VISIBLE);
									if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
								}
								mRV.setRRadar(obj[0], obj[1], obj[2], obj[3]);
								mRV.invalidate();
								break;
							case 0x24: {
								int sw = obj[0] & 0x7f;
								if((obj[0] & 0x80) == 0x80) sw = -sw;
								setSW6(sw);
								break;
							}
							}
						} else if(TWTW.mModel != -1) {
							switch(msg.arg1) {
							case 0x32:
							case 0x42:
								if(obj[0] == 0x02) {
									if(mRadar == -1) {
										mRadar = 1;
										mReverse.setVisibility(View.VISIBLE);
										if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
									}
									switch(msg.arg1) {
									case 0x32:
										mRV.setRRadar(toV2(obj[1]), toV2(obj[2]), toV2(obj[2]), toV2(obj[3]));
										break;
									case 0x42:
										mRV.setFRadar(toV2(obj[1]), toV2(obj[2]), toV2(obj[2]), toV2(obj[3]));
										break;
									}
									mRV.invalidate();
								}
								break;
							}
						}
					} else {
						if(TWTW.mModel == 0x21 || TWTW.mModel == 0x22 || TWTW.mModel == 0x23 || TWTW.mModel == 0x26 || TWTW.mModel == 0x27) {
							switch(msg.arg1) {
							case 0x22:
							case 0x23:
								if(mRadar == -1) {
									mRadar = 1;
									mReverse.setVisibility(View.VISIBLE);
									if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
								}
								switch(msg.arg1) {
								case 0x22:
									mRV.setRRadar(toV22(obj[0]), toV22(obj[1]), toV22(obj[2]), toV22(obj[3]));
									break;
								case 0x23:
									mRV.setFRadar(toV22(obj[0]), toV22(obj[1]), toV22(obj[2]), toV22(obj[3]));
									break;
								}
								mRV.invalidate();
								break;
							case 0x29:
								setSW5((obj[1]<<8) | (obj[0] & 0xff));
								break;
							}
						} else if(TWTW.mModel == 0x30) {
							switch(msg.arg1) {
							case 0x1e:
								if((obj[4] & 0x80) == 0x80) {
									if(mRadar == -1) {
										mRadar = 1;
										mReverse.setVisibility(View.VISIBLE);
										if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
									}
									mRV.setRRadar(obj[0], obj[1], obj[2], obj[3]);
									mRV.invalidate();
								}
								break;
							case 0x29:
								if((obj[1] & 0x08) == 0x08) {
									obj[1] |= 0xf0;
								}
								setSW7((obj[1]<<8) | (obj[0] & 0xff));
								break;
							}
						} else if(TWTW.mModel == 0x96 || TWTW.mModel == 0x99) {
							switch(msg.arg1) {
							case 0x32:
								if(obj[0] == 0x02) {
									if(mRadar == -1) {
										mRadar = 1;
										mReverse.setVisibility(View.VISIBLE);
										if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
									}
									mRV.setRRadar(toV2(obj[1]), toV2(obj[2]), toV2(obj[2]), toV2(obj[3]));
									mRV.setFRadar(toV2(obj[4]), toV2(obj[5]), toV2(obj[5]), toV2(obj[6]));
									mRV.invalidate();
								}
								break;
							}
						} else if(TWTW.mModel != -1) {
							switch(msg.arg1) {
							case 0x22:
							case 0x23:
								if(mRadar == -1) {
									mRadar = 1;
									mReverse.setVisibility(View.VISIBLE);
									if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
									if(TWTW.mModel == 0x10 || TWTW.mModel == 0x11 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
										mBReverse.setVisibility(View.VISIBLE);
										if(mRadarVoice == -1) {
											mTW.ssWrite(0x90, 0x25);
										} else {
											((ImageView)findViewById(R.id.reverse_voice)).getDrawable().setLevel(mRadarVoice);
										}
									}else if(TWTW.mModel == 0x16){
										mBReverse4.setVisibility(View.INVISIBLE);
										if(mRadarVoice == -1) {
											mTW.ssWrite(0x90, 0x25);
										} else {
											((ImageView)findViewById(R.id.reverse_voice)).getDrawable().setLevel(mRadarVoice);
										}
									}
									mTW.write(0x8201, 0x01, 0x2b);
								}
								switch(msg.arg1) {
								case 0x22:
									if(TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
										mRV.setRRadar(toV11(obj[0] & 0xff), toV11(obj[1] & 0xff), toV11(obj[2] & 0xff), toV11(obj[3] & 0xff));
									} else {
										mRV.setRRadar(obj[0], obj[1], obj[2], obj[3]);
									}
									break;
								case 0x23:
									if(TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
										mRV.setFRadar(toV11(obj[0] & 0xff), toV11(obj[1] & 0xff), toV11(obj[2] & 0xff), toV11(obj[3] & 0xff));
									} else {
										mRV.setFRadar(obj[0], obj[1], obj[2], obj[3]);
									}
									break;
								}
								mRV.invalidate();
								break;
							case 0x25:
								if((TWTW.mModel & 0xf0) == 0x10) {
									mRadarVoice = ((obj[0] & 0x01) == 0x01) ? 1 : 0;
									((ImageView)findViewById(R.id.reverse_voice)).getDrawable().setLevel(mRadarVoice);
									if((obj[0] & 0x02) == 0x00) {
										mTW.write(REQUEST_REVERSE2, 0);
									}
								}
								break;
							case 0x26:
								if(TWTW.mModel == 0x10 || TWTW.mModel == 0x12) {
									setSW3((obj[1]<<8) | (obj[0] & 0xff));
								} else if(TWTW.mModel == 0x13) {
									setSW4((obj[1]<<8) | (obj[0] & 0xff));
								} else if(TWTW.mModel == 0x80  || (TWTW.mModel == 0x86)) {
									setSW8((obj[1]<<8) | (obj[0] & 0xff));
								}
								break;
							case 0x29:
								if(TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
									setSW2((obj[1]<<8) | (obj[0] & 0xff));
								}
								break;
							case 0x40:
								if(TWTW.mModel == 0x16){
									if((obj[0]&0xff) == 0xd0){
										mMode = (obj[1] & 0xff);
										mCarCameraBringtness = ((obj[2] & 0xff)-30);
										mCarCameraContrast = ((obj[3] & 0xff)-30);
										mCarCameraSaturation = ((obj[4] & 0xff)-30);
										reverse4modeRefresh(mMode);
									}	
								}
								break;
							case 0xE8:
								if(TWTW.mCType==4&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
								reverse5modeRefresh(obj[1] & 0xff);								
								mCarCameraBringtness = ((obj[2] & 0xff)-30);
								mCarCameraContrast = ((obj[3] & 0xff)-30);
								mCarCameraSaturation = ((obj[4] & 0xff)-30);
								break;	
								}
							}
						}
					}
					break;
				}
				case 0x0506: {
					if(msg.obj != null){
						byte[] obj = (byte[])msg.obj;
						setSW((obj[1]<<8) | (obj[0] & 0xff), (obj[3]<<8) | (obj[2] & 0xff));
					}
					break;
				}
				case 0x0507: {
					if(msg.obj == null){
						break;
					}
					byte[] obj = (byte[])msg.obj;
					if(mRadar == -1) {
						mRadar = 1;
						mReverse.setVisibility(View.VISIBLE);
						if(!isFRadar) mRReverse.setVisibility(View.VISIBLE);
						mTW.write(0x8201, 0x01, 0x2b);
					}
					if(!(isEffective(new int[]{obj[0]&0xff, obj[1]&0xff, obj[2]&0xff, obj[3]&0xff}, new int[]{obj[5]&0xff, obj[6]&0xff, obj[7]&0xff, obj[8]&0xff}, obj[4]&0xff, obj[9]&0xff))){
						if(isInvalid) {
							isInvalid = false;
						} else {
							break;
						}				
					} else {
						isInvalid = true;
					}
					mRV.setRRadar(toV(obj[0], obj[4]), toV(obj[1], obj[4]), toV(obj[2], obj[4]), toV(obj[3], obj[4]));
					mRV.setFRadar(toV(obj[5], obj[9]), toV(obj[6], obj[9]), toV(obj[7], obj[9]), toV(obj[8], obj[9]));
					try {
						int rmin = 0;
						for(int i = 10; i < 14; i++) {
							int j = obj[i] & 0xff;
							if(j != 0) {
								if(rmin == 0 || rmin > j) {
									rmin = j;
								}
							}
						}
						if(rmin == 0) {
							mRReverseD.setVisibility(View.GONE);
						} else {
							if(rmin > (obj[14] & 0xff)) {
								mRReverseD.setText(rmin + getString(R.string.cm));
								mRReverseD.setTextColor(0xffffffff);
							} else {
								mRReverseD.setText(R.string.stop);
								mRReverseD.setTextColor(0xffff0000);
							}
							mRReverseD.setVisibility(View.VISIBLE);
						}
						int fmin = 0;
						for(int i = 15; i < 19; i++) {
							int j = obj[i] & 0xff;
							if(j != 0) {
								if(fmin == 0 || fmin > j) {
									fmin = j;
								}
							}
						}
						if(fmin == 0) {
							mFReverseD.setVisibility(View.GONE);
						} else {
							if(fmin > (obj[19] & 0xff)) {
								mFReverseD.setText(fmin + getString(R.string.cm));
								mFReverseD.setTextColor(0xffffffff);
							} else {
								mFReverseD.setText(R.string.stop);
								mFReverseD.setTextColor(0xffff0000);
							}
							mFReverseD.setVisibility(View.VISIBLE);
						}
					} catch (Exception e) {
					}
					mRV.invalidate();
					break;
				}
				case 0x020b:
				case 0x9f1c:
					if(msg.arg1 == 0) {
						mCount = 0;
						removeMessages(SIGNAL);
						mLreverse.setVisibility(View.GONE);
						mLreverse2.setVisibility(View.GONE);
						//getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
						finish();
					}
					break;
				}
			} catch (Exception e) {
				Timber.e(e);
			}
		}		
	};
	
	public boolean isEffective(int[] arg1, int[] arg2, int arg1max, int arg2max){
		boolean flag1 = false;
		boolean flag2 = false;
		for(int arg : arg1) {
			if(arg > arg1max) {
				flag1 = false;
			} else {
				flag1 = true;
				break;
			}
		}
		for(int arg : arg2) {
			if(arg > arg2max) {
				flag2 = false;
			} else {
				flag2 = true;
				break;
			}
		}
		return ((flag2|flag1) ? true : false);
	}

    @Override
    public void onCreate(Bundle savedInstanceState) {
    	super.onCreate(savedInstanceState);
    	setContentView(R.layout.reverse);

		ivRLSensor = findViewById(R.id.iv_rear_left_sensor);
		ivRRSensor = findViewById(R.id.iv_rear_right_sensor);

		serviceConnection = new ECUServiceConnection(getApplicationContext());
		new Thread(() -> {
			// Perform long-running operations here

			// Update UI or perform operations that require main thread access using Handler
			handler.post(() -> {
				serviceConnection.setCallback(new IECUServiceCallbackInterface.Stub() {
					@Override
					public void onNewData(String data) {
					}

					@Override
					public void onNewDoorState(String data) {
					}

					@Override
					public void onNewTireState(String data) {

					}

					@Override
					public void onNewTPMSState(String data) {
						runOnUiThread(() -> {

							new Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
								setRedTiresVisibility(TWApp.tpmsErrStateFL,tires_red_fl);
								setRedTiresVisibility(TWApp.tpmsErrStateFR,tires_red_fr);
								setRedTiresVisibility(TWApp.tpmsErrStateRL,tires_red_rl);
								setRedTiresVisibility(TWApp.tpmsErrStateRR,tires_red_rr);
							}, 500);
						});
					}

					@Override
					public void onNewEngineSpeed(String data) {
					}

					@Override
					public void onNewODOMeter(String data) {
					}

					@Override
					public void onNewPowerDistributionState(String data) {
						if (data != null) {
							Gson gson = new Gson();
							PowerDistributionData dataModel = gson.fromJson(data, PowerDistributionData.class);
							handleDoorState(dataModel);

						}
					}

					@Override
					public void onNewRearSensorState(String data) {
						Gson gson = new Gson();
						RearSensorState dataModel = gson.fromJson(data, RearSensorState.class);
						int leftDistance = dataModel.getRearLeftSensorDistanceMeasurement();
						int rightDistance = dataModel.getRearRightSensorDistanceMeasurement();


						if(dataModel.getSensorEnableStatus()==1 && TWApp.rpaIsEnable==1) {
							if(dataModel.getRearLeftSensorState()==0){
								int leftImageResource = getLeftImageResource(leftDistance);
								ivRLSensor.setImageResource(leftImageResource);
								updateLeftSensorImage(ivRLSensor, leftImageResource, leftDistance);
							}else{
								ivRLSensor.setImageResource(R.drawable.rear_left_disable);
							}

							if(dataModel.getRearRightSensorState()==0){
								int rightImageResource = getRightImageResource(rightDistance);
								ivRRSensor.setImageResource(rightImageResource);
								updateRightSensorImage(ivRRSensor, rightImageResource, rightDistance);
							}else{
								ivRRSensor.setImageResource(R.drawable.rear_right_disable);
							}



						}else{
							ivRLSensor.setImageResource(R.drawable.rear_r0);
							ivRRSensor.setImageResource(R.drawable.rear_l0);
						}
					}

				});
				serviceConnection.bindToService(getApplicationContext());
			});
		}).start();

		ivFrontLeftDoor = (ImageView) findViewById(R.id.iv_fl_door);
		ivFrontRightDoor = (ImageView) findViewById(R.id.iv_fr_door);
		ivRearLeftDoor = (ImageView) findViewById(R.id.iv_rl_door);
		ivRearRightDoor = (ImageView) findViewById(R.id.iv_rr_door);
		ivFrontLeftDoor_closed = (ImageView) findViewById(R.id.iv_fl_door_closed);
		ivFrontRightDoor_closed = (ImageView) findViewById(R.id.iv_fr_door_closed);
		ivRearLeftDoor_closed = (ImageView) findViewById(R.id.iv_rl_door_closed);
		ivRearRightDoor_closed = (ImageView) findViewById(R.id.iv_rr_door_closed);
		ivHoodDoor = (ImageView) findViewById(R.id.iv_bonnet_door);
		ivTrunkDoor = (ImageView) findViewById(R.id.iv_trunk_door);
		ivSunroofDoor = (ImageView) findViewById(R.id.iv_sunroof_door);
		car_top_view = (ImageView) findViewById(R.id.car_top_view);

		tires_red_fl = (ImageView) findViewById(R.id.tires_red_fl);
		tires_red_fr = (ImageView) findViewById(R.id.tires_red_fr);
		tires_red_rl = (ImageView) findViewById(R.id.tires_red_rl);
		tires_red_rr = (ImageView) findViewById(R.id.tires_red_rr);

		setSources();

		mTW = TWTW.open();
		if(isCvbsCamera()||is2850Camera())//CVBS/AHD
		setChannel(0);
    	mWarningImage = (FrameLayout)findViewById(R.id.warning_image);
        mSurfaceView = (SurfaceView)findViewById(R.id.surface_view);
		SurfaceHolder holder = mSurfaceView.getHolder();
		holder.addCallback(this);
		holder.setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);        
    	mReverse = (RelativeLayout)findViewById(R.id.reverse);
    	mRReverse = (RelativeLayout)findViewById(R.id.rreverse);
    	mBReverse = (LinearLayout)findViewById(R.id.breverse);
    	mBReverse2 = (LinearLayout)findViewById(R.id.breverse2);
    	mBReverse3 = (LinearLayout)findViewById(R.id.breverse3);
    	mBReverse4 = (LinearLayout)findViewById(R.id.breverse4);
		mBReverse6 = (LinearLayout)findViewById(R.id.breverse6);
    
    	
    	mRV = (RadarView)findViewById(R.id.reverse_rv);
    	mFReverseD = (TextView)findViewById(R.id.freverse_d);
    	mRReverseD = (TextView)findViewById(R.id.rreverse_d);
    	mLreverse=(ImageView)findViewById(R.id.lreverse);
    	mLreverse2=(ImageView)findViewById(R.id.lreverse2);
        mRV.setR(-15, 10, 2);
        mRV.setPercent(50);
        mRV.setAngle(330, -30);
        mCamera_settings = (ImageView) findViewById(R.id.camera_settings);
        mCameraView = new CameraView();
        //mMirror = Settings.System.getInt(getContentResolver(), "SYSTEM_MIRROR", 0) != 0;
        isFRadar = Settings.System.getInt(getContentResolver(), "SYSTEM_FRADAR", 0) != 0;
		/*
		if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE", 0) != 0) {
			findViewById(R.id.lreverse).setVisibility(View.VISIBLE);
				if(mDrawable == null) {
					new RTLoader().execute();
				} else {
					mDrawable.setLevel(mSW/4);
					findViewById(R.id.lreverse).setBackground(mDrawable);
				}
		}
		if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE2", 0) != 0) {
			findViewById(R.id.lreverse2).setVisibility(View.VISIBLE);
		}*/
		

     	reverseLineRuler=(ReverseLineRuler) findViewById(R.id.lreverse3);
		btnAdjust=(Button)findViewById(R.id.btn_adjust);
		btnReset=(Button)findViewById(R.id.btn_reset);
     	rl_reverse3=(RelativeLayout)findViewById(R.id.rl_reverse3);
		/*
     	if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE3", 0) != 0) {
     		rl_reverse3.setVisibility(View.VISIBLE);
			reversingRulerState=1;
		}else{
			reversingRulerState=0;
		}*/
		if (TWTW.mCType==4) {
			if (TWTW.mModel==0x11||TWTW.mModel==0x16) {
				mMode2=0;
			}
		}

//		setReverseVolume();

	}

	private void setSources() {
		switch (TWApp.carModel){
			case TWApp.atlas:
			case TWApp.quick:
			case TWApp.sp100Hb:

				ivFrontLeftDoor.setImageResource(R.drawable.car_top_view_fl_atlas_r);
				ivFrontRightDoor.setImageResource(R.drawable.car_top_view_fr_atlas_r);
				ivRearLeftDoor.setImageResource(R.drawable.car_top_view_rl_atlas_r);
				ivRearRightDoor.setImageResource(R.drawable.car_top_view_rr_atlas_r);
				ivFrontLeftDoor_closed.setImageResource(R.drawable.car_top_view_fl_c_atlas);
				ivFrontRightDoor_closed.setImageResource(R.drawable.car_top_view_fr_c_atlas);
				ivRearLeftDoor_closed.setImageResource(R.drawable.car_top_view_rl_c_atlas);
				ivRearRightDoor_closed.setImageResource(R.drawable.car_top_view_rr_c_atlas);
				ivHoodDoor.setImageResource(R.drawable.car_top_view_bonnet_atlas_r);
				ivTrunkDoor.setImageResource(R.drawable.car_top_view_tl_atlas_r);
				ivSunroofDoor.setImageResource(R.drawable.car_top_view_roof_atlas);
				car_top_view.setImageResource(R.drawable.car_top_view3_atlas);


				break;
			case TWApp.sp100Sd:
			case TWApp.saina:

				ivFrontLeftDoor.setImageResource(R.drawable.car_top_view_fl_r);
				ivFrontRightDoor.setImageResource(R.drawable.car_top_view_fr_r);
				ivRearLeftDoor.setImageResource(R.drawable.car_top_view_rl_r);
				ivRearRightDoor.setImageResource(R.drawable.car_top_view_rr_r);
				ivFrontLeftDoor_closed.setImageResource(R.drawable.car_top_view_fl_c);
				ivFrontRightDoor_closed.setImageResource(R.drawable.car_top_view_fr_c);
				ivRearLeftDoor_closed.setImageResource(R.drawable.car_top_view_rl_c);
				ivRearRightDoor_closed.setImageResource(R.drawable.car_top_view_rr_c);
				ivHoodDoor.setImageResource(R.drawable.car_top_view_bonnet_r);
				ivTrunkDoor.setImageResource(R.drawable.car_top_view_tl_r);
				ivSunroofDoor.setImageResource(R.drawable.car_top_view_sunroof);
				car_top_view.setImageResource(R.drawable.car_top_view6);
				break;
		}

	}

	private void handleDoorState(final PowerDistributionData data) {
		runOnUiThread(() -> {
			setDoorVisibility(data.getDoorAjarFRD(), ivFrontRightDoor);
			setDoorVisibility(data.getDoorAjarFLD(), ivFrontLeftDoor);
			setDoorVisibility(data.getDoorAjarRRD(), ivRearRightDoor);
			setDoorVisibility(data.getDoorAjarRLD(), ivRearLeftDoor);

			setDoorVisibility(data.getDoorAjarFRD()== 0 ? 1 : 0, ivFrontRightDoor_closed);
			setDoorVisibility(data.getDoorAjarFLD()== 0 ? 1 : 0, ivFrontLeftDoor_closed);
			setDoorVisibility(data.getDoorAjarRRD()== 0 ? 1 : 0, ivRearRightDoor_closed);
			setDoorVisibility(data.getDoorAjarRLD()== 0 ? 1 : 0, ivRearLeftDoor_closed);


			setDoorVisibility(data.getDoorAjarTalgt(), ivTrunkDoor);
			setDoorVisibility(data.getDoorAjarHood(), ivHoodDoor);
			setDoorVisibility(data.getDoorAjarSunrf() == 0 ? 1 : 0, ivSunroofDoor);

//			setRedTiresVisibility(TWApp.tpmsErrStateFL,tires_red_fl);
//			setRedTiresVisibility(TWApp.tpmsErrStateFR,tires_red_fr);
//			setRedTiresVisibility(TWApp.tpmsErrStateRL,tires_red_rl);
//			setRedTiresVisibility(TWApp.tpmsErrStateRR,tires_red_rr);
		});
	}

	private void setDoorVisibility(int doorStatus, View doorView) {
		if (doorStatus == 1) {
			doorView.setVisibility(View.GONE);
		} else {
			doorView.setVisibility(View.VISIBLE);
		}
	}

	private void setRedTiresVisibility(boolean tireErrStatus, View tireView) {
		if (tireErrStatus) {
			tireView.setVisibility(View.VISIBLE);
		} else {
			tireView.setVisibility(View.INVISIBLE);
		}
	}



	private void updateLeftSensorImage(ImageView sensorView, int imageResource, int distance) {
		runOnUiThread(() -> {
			sensorView.setImageResource(imageResource);

		});

		// Get current blinking state with hysteresis
		boolean shouldBlink = getShouldBlinkLeft(distance);

//		 Only start/stop blinking if state has changed to avoid animation glitches
		if (shouldBlink && !previousBlinkingStateLeft) {
			startBlinkingAnimationLeft(sensorView);
		} else if (!shouldBlink && previousBlinkingStateLeft) {
			stopBlinkingAnimationLeft(sensorView);
		}

		previousBlinkingStateLeft = shouldBlink;
	}
	private void updateRightSensorImage(ImageView sensorView, int imageResource, int distance) {
		sensorView.setImageResource(imageResource);

//		 Get current blinking state with hysteresis
		boolean shouldBlink = getShouldBlinkRight(distance);

		// Only start/stop blinking if state has changed to avoid animation glitches
		if (shouldBlink && !previousBlinkingStateRight) {
			startBlinkingAnimationRight(sensorView);
		} else if (!shouldBlink && previousBlinkingStateRight) {
			stopBlinkingAnimationRight(sensorView);
		}

		previousBlinkingStateRight = shouldBlink;
	}

	private void startBlinkingAnimationLeft(ImageView sensorView) {
		// Correct blinking animation: fully visible to fully invisible
		Animation anim = new AlphaAnimation(1.0f, 0.0f);
		anim.setDuration(500); // 1" blink period with 50% duty cycle = 500ms on/off
		anim.setRepeatMode(Animation.REVERSE);
		anim.setRepeatCount(Animation.INFINITE);
		sensorView.startAnimation(anim);
	}
	private void startBlinkingAnimationRight(ImageView sensorView) {
		// Correct blinking animation: fully visible to fully invisible
		Animation anim = new AlphaAnimation(1.0f, 0.0f);
		anim.setDuration(500); // 1" blink period with 50% duty cycle = 500ms on/off
		anim.setRepeatMode(Animation.REVERSE);
		anim.setRepeatCount(Animation.INFINITE);
		sensorView.startAnimation(anim);
	}

	private void stopBlinkingAnimationLeft(ImageView sensorView) {
		sensorView.clearAnimation();
		sensorView.setAlpha(1.0f); // Ensure full visibility when not blinking
	}
	private void stopBlinkingAnimationRight(ImageView sensorView) {
		sensorView.clearAnimation();
		sensorView.setAlpha(1.0f); // Ensure full visibility when not blinking
	}

	private int getLeftImageResource(int distance) {
		// Determine which segment should be active based on distance
		int activeSegment = getLeftActiveSegment(distance);
		Timber.i("left :"+activeSegment);

		switch (activeSegment) {
			case 0:
				return R.drawable.rear_l6; // No segments active (no detection or >150cm)
			case 1:
				return R.drawable.rear_l1; // Segment 1 only (0-25cm, Red-Blink)
			case 2:
				return R.drawable.rear_l1; // Segment 2 only (25-50cm, Red)
			case 3:
				return R.drawable.rear_l2; // Segments 1-2 (50-75cm, Yellow)
			case 4:
				return R.drawable.rear_l3; // Segments 1-3 (75-100cm, Yellow)
			case 5:
				return R.drawable.rear_l4; // Segments 1-4 (100-125cm, Green)
			case 6:
				return R.drawable.rear_l5; // Segments 1-5 (125-150cm, Green)
			case 7:
				return R.drawable.rear_l6; // All 6 segments (>150cm, Green)
			default:
				return R.drawable.rear_l6; // Default to no segments
		}
	}

	private int getRightImageResource(int distance) {
		// Determine which segment should be active based on distance
		int activeSegment = getRightActiveSegment(distance);
		Timber.i("right :"+activeSegment);

		switch (activeSegment) {
			case 0:
				return R.drawable.rear_r6; // No segments active (no detection or >150cm)
			case 1:
				return R.drawable.rear_r1; // Segment 1 only (0-25cm, Red-Blink)
			case 2:
				return R.drawable.rear_r1; // Segment 2 only (25-50cm, Red)
			case 3:
				return R.drawable.rear_r2; // Segments 1-2 (50-75cm, Yellow)
			case 4:
				return R.drawable.rear_r3; // Segments 1-3 (75-100cm, Yellow)
			case 5:
				return R.drawable.rear_r4; // Segments 1-4 (100-125cm, Green)
			case 6:
				return R.drawable.rear_r5; // Segments 1-5 (125-150cm, Green)
			case 7:
				return R.drawable.rear_r6; // All 6 segments (>150cm, Green)
			default:
				return R.drawable.rear_r6; // Default to no segments
		}
	}

	// Store previous states for hysteresis
	private boolean previousBlinkingStateLeft = false;
	private boolean previousBlinkingStateRight = false;


	int previousRightDistance = 0;

	private int getRightActiveSegment(int distance) {

		int newActiveSegment;

		if(distance>=previousRightDistance){
			if (distance < 0) {
				newActiveSegment = 0; // No detection
			} else if (distance < 27) {
				newActiveSegment = 1; // 0-25cm: Segment 1 Red-Blink
			} else if (distance < 52) {
				newActiveSegment = 2; // 25-50cm: Segment 2 Red
			} else if (distance < 77) {
				newActiveSegment = 3; // 50-75cm: Segments 1-2 Yellow
			} else if (distance < 102) {
				newActiveSegment = 4; // 75-100cm: Segments 1-3 Yellow
			} else if (distance < 127) {
				newActiveSegment = 5; // 100-125cm: Segments 1-4 Green
			} else if (distance < 152) {
				newActiveSegment = 6; // 125-150cm: Segments 1-5 Green
			} else {
				newActiveSegment = 7; // >150cm: All 6 segments Green
			}
		}else{
			if (distance < 0) {
				newActiveSegment = 0; // No detection
			} else if (distance <= 23) {
				newActiveSegment = 1; // 0-25cm: Segment 1 Red-Blink
			} else if (distance <= 48) {
				newActiveSegment = 2; // 25-50cm: Segment 2 Red
			} else if (distance <= 73) {
				newActiveSegment = 3; // 50-75cm: Segments 1-2 Yellow
			} else if (distance <= 98) {
				newActiveSegment = 4; // 75-100cm: Segments 1-3 Yellow
			} else if (distance <= 123) {
				newActiveSegment = 5; // 100-125cm: Segments 1-4 Green
			} else if (distance <= 148) {
				newActiveSegment = 6; // 125-150cm: Segments 1-5 Green
			} else {
				newActiveSegment = 7; // >150cm: All 6 segments Green
			}
		}

		previousRightDistance = distance ;
		return newActiveSegment;
	}

	int previousLeftDistance = 0;

	private int getLeftActiveSegment(int distance) {

		int newActiveSegment;

		if(distance>=previousLeftDistance){
			if (distance < 0) {
				newActiveSegment = 0; // No detection
			} else if (distance < 27) {
				newActiveSegment = 1; // 0-25cm: Segment 1 Red-Blink
			} else if (distance < 52) {
				newActiveSegment = 2; // 25-50cm: Segment 2 Red
			} else if (distance < 77) {
				newActiveSegment = 3; // 50-75cm: Segments 1-2 Yellow
			} else if (distance < 102) {
				newActiveSegment = 4; // 75-100cm: Segments 1-3 Yellow
			} else if (distance < 127) {
				newActiveSegment = 5; // 100-125cm: Segments 1-4 Green
			} else if (distance < 152) {
				newActiveSegment = 6; // 125-150cm: Segments 1-5 Green
			} else {
				newActiveSegment = 7; // >150cm: All 6 segments Green
			}
		}else{
			if (distance < 0) {
				newActiveSegment = 0; // No detection
			} else if (distance <= 23) {
				newActiveSegment = 1; // 0-25cm: Segment 1 Red-Blink
			} else if (distance <= 48) {
				newActiveSegment = 2; // 25-50cm: Segment 2 Red
			} else if (distance <= 73) {
				newActiveSegment = 3; // 50-75cm: Segments 1-2 Yellow
			} else if (distance <= 98) {
				newActiveSegment = 4; // 75-100cm: Segments 1-3 Yellow
			} else if (distance <= 123) {
				newActiveSegment = 5; // 100-125cm: Segments 1-4 Green
			} else if (distance <= 148) {
				newActiveSegment = 6; // 125-150cm: Segments 1-5 Green
			} else {
				newActiveSegment = 7; // >150cm: All 6 segments Green
			}
		}

		previousLeftDistance = distance ;
		return newActiveSegment;
	}



	private boolean getShouldBlinkLeft(int distance) {
		boolean newBlinkingState;

		// Blinking should only be active in 0-25cm range (Red-Blink)
		if (distance >= 0 && distance <= 25) {
			newBlinkingState = true;
		} else {
			newBlinkingState = false;
		}

		// Apply hysteresis for blinking state
		if (newBlinkingState != previousBlinkingStateLeft) {
			boolean shouldUpdate = false;

			if (newBlinkingState && !previousBlinkingStateLeft) {
				// Entering blink zone (distance decreasing), use lower threshold
				if (distance <= 23) { // 25-2cm hysteresis
					shouldUpdate = true;
				}
			} else if (!newBlinkingState && previousBlinkingStateLeft) {
				// Exiting blink zone (distance increasing), use upper threshold
				if (distance >= 27) { // 25+2cm hysteresis
					shouldUpdate = true;
				}
			}

			if (!shouldUpdate) {
				newBlinkingState = previousBlinkingStateLeft; // Keep previous state
			}
		}

		return newBlinkingState;
	}

	private boolean getShouldBlinkRight(int distance) {
		boolean newBlinkingState;

		// Blinking should only be active in 0-25cm range (Red-Blink)
		if (distance >= 0 && distance <= 25) {
			newBlinkingState = true;
		} else {
			newBlinkingState = false;
		}

		// Apply hysteresis for blinking state
		if (newBlinkingState != previousBlinkingStateRight) {
			boolean shouldUpdate = false;

			if (newBlinkingState && !previousBlinkingStateRight) {
				// Entering blink zone (distance decreasing), use lower threshold
				if (distance <= 23) { // 25-2cm hysteresis
					shouldUpdate = true;
				}
			} else if (!newBlinkingState && previousBlinkingStateRight) {
				// Exiting blink zone (distance increasing), use upper threshold
				if (distance >= 27) { // 25+2cm hysteresis
					shouldUpdate = true;
				}
			}

			if (!shouldUpdate) {
				newBlinkingState = previousBlinkingStateRight; // Keep previous state
			}
		}

		return newBlinkingState;
	}

	private void setReverseVolume() {
		WeakReference<TWService> twService = TWService.instance ;
		if(twService != null && twService.get() != null){
			TWService service = twService.get();
			// Always suppress volume dialog while Reverse is active (including during calls)
			service.hideVolume = true;
			if (service.mVolumePanel != null) {
				service.mVolumePanel.hide();
			}
			Timber.d("hideVolume set to: " + service.hideVolume);

			// Skip reverse volume attenuation during an active call
			if (service.mCall != 1) {
				float reverseVolumeRatio = ((float) TWApp.reverseVolume / 100f);
				Timber.d("reverseVolumeRatio = " + reverseVolumeRatio);

				lastVolumeLevel = service.mVolumePanel.getmLevel();
				Timber.d("lastVolumeLevel = " + lastVolumeLevel);

				int reverseVolume = (int) ((float) lastVolumeLevel * reverseVolumeRatio);
				Timber.d("reverseVolume = " + reverseVolume);

				mTW.write(0x0203, 0x01, reverseVolume);

				Timber.d("mTW.write called with addr=0x0203, cmd=0x01, value=" + reverseVolume);
			}
		}
	}

	private void showCamera_settings(){
    	if(mCamera_settings.getVisibility()==View.GONE){
    	//	mCamera_settings.setVisibility(View.VISIBLE);rayan
    	}else{
    		if(mCameraView.isShow){
    			mCameraView.hide();		
    		}else{
    			mCamera_settings.setVisibility(View.GONE);
    		}
    	}
    }
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
    	if(keyCode == KeyEvent.KEYCODE_MENU) {
    		mCameraView.show();
    		return false;
    	}
    	return super.onKeyDown(keyCode, event);
    }

    private class CameraView {
		private WindowManager mWindowManager;
		private LayoutParams mLayoutParams;
		private View mView;
		private boolean isShow = false;
		private static final int MAX = 100;
		private TextView reverse_ahd;
		private TextView ok_cis;
		final List<Integer> rb_id = new ArrayList<>();
		final List<String> rb_name = new ArrayList<>();

		public CameraView() {
			mView = ((LayoutInflater)getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.camera, null);
			reverse_ahd=(TextView)mView.findViewById(R.id.reverse_ahd);
			ok_cis=(TextView)mView.findViewById(R.id.tv_camera_cis);
			ok_cis.setOnClickListener(new OnClickListener() {
				
				@Override
				public void onClick(View arg0) {
						hide();
						showCISDialog();
				}
			});
	        mTvd_type = mTW.write(0xfff3, 0, 0, "car_reverse\ntvd_type");
			mCsi_type = mTW.write(0xfff3, 0, 0, "car_reverse\ntvd_resolution");
			if(TWTW.mCsiuse<255)
			{
				if(mTvd_type==1)
				{
					mCsi_type = TWTW.mCsiuse;
				}
				else if(mTvd_type==2)
				{
					mTvd_type = 1;
					mCsi_type = 0;
				}
			}
			rb_id.add(R.id.ahd_auto);
			rb_id.add(R.id.ahd_ntsc);
			rb_id.add(R.id.ahd_pal);
			rb_id.add(R.id.ahd_25f);
			rb_id.add(R.id.ahd_30f);
			rb_id.add(R.id.ahd_1080p_25f);
			rb_id.add(R.id.ahd_1080p_30f);
			rb_id.add(R.id.tvi_25f);
			rb_id.add(R.id.tvi_30f);
			rb_id.add(R.id.tvi_1080p_25f);
			rb_id.add(R.id.tvi_1080p_30f);
			
			rb_name.add(getString(R.string.reverse_ahd_auto));
			rb_name.add(getString(R.string.reverse_ahd_ntsc));
			rb_name.add(getString(R.string.reverse_ahd_pal));
			rb_name.add(getString(R.string.reverse_ahd_25f));
			rb_name.add(getString(R.string.reverse_ahd_30f));
			rb_name.add(getString(R.string.reverse_ahd_1080p_25f));
			rb_name.add(getString(R.string.reverse_ahd_1080p_30f));
			rb_name.add(getString(R.string.reverse_tvi_25f));
			rb_name.add(getString(R.string.reverse_tvi_30f));
			rb_name.add(getString(R.string.reverse_tvi_1080p_25f));
			rb_name.add(getString(R.string.reverse_tvi_1080p_30f));
			for(int id : rb_id){
				if (rb_id.get(mCsi_type) == id) {
					((RadioButton)mView.findViewById(id)).setChecked(true);
					cis_string = rb_name.get(mCsi_type);
					reverse_ahd.setText(rb_name.get(mCsi_type));
				}else{
					((RadioButton)mView.findViewById(id)).setChecked(false);
				}
			}
			OnCheckedChangeListener checkedChangeListener=new OnCheckedChangeListener(){

				@Override
				public void onCheckedChanged(CompoundButton checkedId, boolean checked) {
					if (!checked) {
						return;
					}
	                for (int i = 0; i < rb_id.size(); i++) {
						if (checkedId.getId() == rb_id.get(i)) {
							mCsi_type = i;
							reverse_ahd.setText(rb_name.get(i));
							cis_string = rb_name.get(i);
							((RadioButton)mView.findViewById(rb_id.get(i))).setChecked(true);
			                Timber.i("mCsi_type:  "+mCsi_type);
			                mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/av/resolution "+mCsi_type);
							TWTW.mCsiuse = mCsi_type;
						}else{
							((RadioButton)mView.findViewById(rb_id.get(i))).setChecked(false);
						}
					}
		    		mHandler.removeMessages(SIGNAL);
		    		mWarningImage.setVisibility(View.GONE);
		    		closeCamera();
					openCamera();
	                mHandler.removeMessages(CAMERA_HIDE);
					mHandler.sendEmptyMessageDelayed(CAMERA_HIDE, 5000);
	            
				}};
			SeekBar.OnSeekBarChangeListener onSeekBarChangeListener = new SeekBar.OnSeekBarChangeListener() {
				@Override
				public void onStopTrackingTouch(SeekBar seekBar) {
				}

				@Override
				public void onStartTrackingTouch(SeekBar seekBar) {
				}

				@Override
				public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
					if(fromUser) {
						progress -= MAX/2;
						switch(seekBar.getId()) {
						case R.id.brightness_level:
							((TextView)mView.findViewById(R.id.brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
							break;
						case R.id.contrast_level:
							((TextView)mView.findViewById(R.id.contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
							break;
						case R.id.saturation_level:
							((TextView)mView.findViewById(R.id.saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
							break;
						}
						int brightness = ((SeekBar)mView.findViewById(R.id.brightness_level)).getProgress() - MAX/2;
						brightness+=100;
						if(brightness < 0) {
							brightness = 0;
						} else if(brightness > 255) {
							brightness = 255;
						}
						int contrast = ((SeekBar)mView.findViewById(R.id.contrast_level)).getProgress() - MAX/2;
						contrast+=100;
						if(contrast < 0) {
							contrast = 0;
						} else if(contrast > 255) {
							contrast = 255;
						}
						int saturation = ((SeekBar)mView.findViewById(R.id.saturation_level)).getProgress() - MAX/2;
						saturation+=100;
						if(saturation < 0) {
							saturation = 0;
						} else if(saturation > 255) {
							saturation = 255;
						}
						if(mCamera != null) setAnalogInputColor(brightness, contrast, saturation);
						mHandler.removeMessages(CAMERA_HIDE);
						mHandler.sendEmptyMessageDelayed(CAMERA_HIDE, 5000);
					}
				} 
			};
			((SeekBar)mView.findViewById(R.id.brightness_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			((SeekBar)mView.findViewById(R.id.contrast_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			((SeekBar)mView.findViewById(R.id.saturation_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			OnClickListener onClickListener = new OnClickListener() {
				@Override
				public void onClick(View view) {
					switch(view.getId()) {
					case R.id.brightness_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.brightness_level)).getProgress() - MAX/2;
						if(--progress < (-MAX/2)) {
							progress = -MAX/2;
						}
						((TextView)mView.findViewById(R.id.brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.brightness_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.brightness_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.brightness_level)).getProgress() - MAX/2;
						if(++progress > MAX/2) {
							progress = MAX/2;
						}
						((TextView)mView.findViewById(R.id.brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.brightness_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.contrast_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.contrast_level)).getProgress() - MAX/2;
						if(--progress < -MAX/2) {
							progress = -MAX/2;
						}
						((TextView)mView.findViewById(R.id.contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.contrast_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.contrast_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.contrast_level)).getProgress() - MAX/2;
						if(++progress > MAX/2) {
							progress = MAX/2;
						}
						((TextView)mView.findViewById(R.id.contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.contrast_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.saturation_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.saturation_level)).getProgress() - MAX/2;
						if(--progress < -MAX/2) {
							progress = -MAX/2;
						}
						((TextView)mView.findViewById(R.id.saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.saturation_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.saturation_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.saturation_level)).getProgress() - MAX/2;
						if(++progress > MAX/2) {
							progress = MAX/2;
						}
						((TextView)mView.findViewById(R.id.saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.saturation_level)).setProgress(progress + MAX/2);
						break;
					}
					case R.id.tv_layout_frame:
						((TextView)mView.findViewById(R.id.tv_layout_frame)).setTextColor(Color.WHITE);
						((TextView)mView.findViewById(R.id.tv_layout_camera)).setTextColor(Color.GRAY);
						((TextView)mView.findViewById(R.id.tv_layout_frame)).getCompoundDrawables()[3].setLevel(1);
						((TextView)mView.findViewById(R.id.tv_layout_camera)).getCompoundDrawables()[3].setLevel(0);
						mView.findViewById(R.id.layout_frame).setVisibility(View.VISIBLE);
						mView.findViewById(R.id.scrollViewCamera).setVisibility(View.GONE);
						break;
					case R.id.tv_layout_camera:
						((TextView)mView.findViewById(R.id.tv_layout_frame)).setTextColor(Color.GRAY);
						((TextView)mView.findViewById(R.id.tv_layout_camera)).setTextColor(Color.WHITE);
						((TextView)mView.findViewById(R.id.tv_layout_frame)).getCompoundDrawables()[3].setLevel(0);
						((TextView)mView.findViewById(R.id.tv_layout_camera)).getCompoundDrawables()[3].setLevel(1);
						mView.findViewById(R.id.layout_frame).setVisibility(View.GONE);
						mView.findViewById(R.id.scrollViewCamera).setVisibility(View.VISIBLE);
						break;
					case R.id.tv_camera_reset:
						reset();
						break;
					case R.id.lev_arrow:
						if (btnStateCamera==0) {
							btnStateCamera=1;			
							mView.findViewById(R.id.layout_camera).setVisibility(View.VISIBLE);	
							((ImageView)mView.findViewById(R.id.lev_arrow)).getDrawable().setLevel(btnStateCamera);
						}else {
							btnStateCamera=0;
							mView.findViewById(R.id.layout_camera).setVisibility(View.GONE);
							((ImageView)mView.findViewById(R.id.lev_arrow)).getDrawable().setLevel(btnStateCamera);
						}						
						break;
					case R.id.reversing_ruler_line:
						if (reversingRulerState==0) {
							reversingRulerState=1;			
//							rl_reverse3.setVisibility(View.VISIBLE);rayan
//							mView.findViewById(R.id.reversing_ruler_line_settings).setVisibility(View.VISIBLE);	rayan
						}else {
							reversingRulerState=0;
							rl_reverse3.setVisibility(View.GONE);
							mView.findViewById(R.id.reversing_ruler_line_settings).setVisibility(View.GONE);							
						}	
						((ImageView)mView.findViewById(R.id.reversing_ruler_line)).getDrawable().setLevel(reversingRulerState);
						Settings.System.putInt(getContentResolver(), "SYSTEM_LINE2", reversingRulerState);
						break;
					case R.id.reversing_ruler_line_settings:
						reverseLineRuler.adjustLineRuler();
						mHandler.removeMessages(CAMERA_HIDE);
						btnReset.setVisibility(View.VISIBLE); 
						btnAdjust.setVisibility(View.VISIBLE); 
						mHandler.sendEmptyMessageDelayed(CAMERA_HIDE, 10);
						return;
					}
					int brightness = ((SeekBar)mView.findViewById(R.id.brightness_level)).getProgress() - MAX/2;
					brightness+=100;
					if(brightness < 0) {
						brightness = 0;
					} else if(brightness > 255) {
						brightness = 255;
					}
					int contrast = ((SeekBar)mView.findViewById(R.id.contrast_level)).getProgress() - MAX/2;
					contrast+=100;
					if(contrast < 0) {
						contrast = 0;
					} else if(contrast > 255) {
						contrast = 255;
					}
					int saturation = ((SeekBar)mView.findViewById(R.id.saturation_level)).getProgress() - MAX/2;
					saturation+=100;
					if(saturation < 0) {
						saturation = 0;
					} else if(saturation > 255) {
						saturation = 255;
					}
					if(mCamera != null) setAnalogInputColor(brightness, contrast, saturation);
					mHandler.removeMessages(CAMERA_HIDE);
					mHandler.sendEmptyMessageDelayed(CAMERA_HIDE, 5000);
				}
			};
			mView.findViewById(R.id.brightness_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.brightness_up).setOnClickListener(onClickListener);
			mView.findViewById(R.id.contrast_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.contrast_up).setOnClickListener(onClickListener);
			mView.findViewById(R.id.saturation_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.saturation_up).setOnClickListener(onClickListener);
			mView.findViewById(R.id.tv_camera_reset).setOnClickListener(onClickListener);
			mView.findViewById(R.id.tv_layout_frame).setOnClickListener(onClickListener);
			mView.findViewById(R.id.tv_layout_camera).setOnClickListener(onClickListener);
			mView.findViewById(R.id.lev_arrow).setOnClickListener(onClickListener);
			mView.findViewById(R.id.reversing_ruler_line_settings).setOnClickListener(onClickListener);
			mView.findViewById(R.id.reversing_ruler_line).setOnClickListener(onClickListener);
			((RadioButton)mView.findViewById(R.id.ahd_auto)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_pal)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_ntsc)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_pal)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_25f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_30f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.tvi_25f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.tvi_30f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_1080p_25f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.ahd_1080p_30f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.tvi_1080p_25f)).setOnCheckedChangeListener(checkedChangeListener);
			((RadioButton)mView.findViewById(R.id.tvi_1080p_30f)).setOnCheckedChangeListener(checkedChangeListener);
			if(TWTW.mCsiuse==255)
			mView.findViewById(R.id.tv_layout_camera).setVisibility(View.GONE);
			mWindowManager = (WindowManager)getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(450, 450, 0, 0,
				LayoutParams.TYPE_PHONE, 
				LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE, 
				PixelFormat.RGBA_8888);
		}

		public void show() {
			if(TWTW.mModel == 0x16){
				if(mCarCameraView!=null && mCarCameraView.isShow){
					mCarCameraView.hide();
				}
			}			
			if(!isShow) {
				int brightness = getIntPref("brightness", 0);
				((TextView)mView.findViewById(R.id.brightness_title)).setText(getString(R.string.brightness) + "(" + brightness + ")");
				((SeekBar)mView.findViewById(R.id.brightness_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.brightness_level)).setProgress(brightness + MAX/2);
				int contrast = getIntPref("contrast", 0);
				((TextView)mView.findViewById(R.id.contrast_title)).setText(getString(R.string.contrast) + "(" + contrast + ")");
				((SeekBar)mView.findViewById(R.id.contrast_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.contrast_level)).setProgress(contrast + MAX/2);
				int saturation = getIntPref("saturation", 0);
				((TextView)mView.findViewById(R.id.saturation_title)).setText(getString(R.string.saturation) + "(" + saturation + ")");
				((SeekBar)mView.findViewById(R.id.saturation_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.saturation_level)).setProgress(saturation + MAX/2);
				((TextView)mView.findViewById(R.id.tv_layout_frame)).setTextColor(Color.WHITE);
				((TextView)mView.findViewById(R.id.tv_layout_camera)).setTextColor(Color.GRAY);
				((TextView)mView.findViewById(R.id.tv_layout_frame)).getCompoundDrawables()[3].setLevel(1);
				((TextView)mView.findViewById(R.id.tv_layout_camera)).getCompoundDrawables()[3].setLevel(0);
				((ImageView)mView.findViewById(R.id.reversing_ruler_line)).getDrawable().setLevel(reversingRulerState);
				mView.findViewById(R.id.layout_frame).setVisibility(View.VISIBLE);
				mView.findViewById(R.id.scrollViewCamera).setVisibility(View.GONE);
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
				mCsi_type = mTW.write(0xfff3, 0, 0, "car_reverse\ntvd_resolution");
				if(TWTW.mCsiuse<255)
				{
					if(mTvd_type==1)
					{
						mCsi_type = TWTW.mCsiuse;
					}
					else if(mTvd_type==2)
					{
						mTvd_type = 1;
						mCsi_type = 0;
					}
				}
				for (int i = 0; i < rb_id.size(); i++) {
					if (mCsi_type == i) {
						((RadioButton)mView.findViewById(rb_id.get(i))).setChecked(true);
						reverse_ahd.setText(rb_name.get(mCsi_type));
					}else{
						((RadioButton)mView.findViewById(rb_id.get(i))).setChecked(false);
					}
				}
			}
		}

		public void hide() {
			if(isShow) {
				setIntPref("brightness", ((SeekBar)mView.findViewById(R.id.brightness_level)).getProgress() - MAX/2);
				setIntPref("contrast", ((SeekBar)mView.findViewById(R.id.contrast_level)).getProgress() - MAX/2);
				setIntPref("saturation", ((SeekBar)mView.findViewById(R.id.saturation_level)).getProgress() - MAX/2);
				mWindowManager.removeView(mView);
				isShow = false;
				//mCsi_type = mTW.write(0xfff3, 0, 0, "car_reverse\ntvd_resolution");
			}
		}
		public void reset() {
			if(isShow) {
	        	try {
					Parameters parameters = mCamera.getParameters();
//					parameters.setBrightness(String.format(Locale.US, "%d", 128));
					mCamera.setParameters(parameters);
//					parameters.setContrast(String.format(Locale.US, "%d", 128));
					mCamera.setParameters(parameters);
//					parameters.setSaturation(String.format(Locale.US, "%d", 128));
					mCamera.setParameters(parameters);
				} catch (Exception e) {
				}
				SystemProperties.set("persist.camera.brightness0", String.format(Locale.US, "%d", 128));
				SystemProperties.set("persist.camera.contrast0", String.format(Locale.US, "%d", 128));
				SystemProperties.set("persist.camera.saturation0", String.format(Locale.US, "%d", 128));
				((TextView)mView.findViewById(R.id.brightness_title)).setText(getString(R.string.brightness) + "(" + 0 + ")");
				((SeekBar)mView.findViewById(R.id.brightness_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.brightness_level)).setProgress(0 + MAX/2);
				((TextView)mView.findViewById(R.id.contrast_title)).setText(getString(R.string.contrast) + "(" + 0 + ")");
				((SeekBar)mView.findViewById(R.id.contrast_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.contrast_level)).setProgress(0 + MAX/2);
				((TextView)mView.findViewById(R.id.saturation_title)).setText(getString(R.string.saturation) + "(" + 0 + ")");
				((SeekBar)mView.findViewById(R.id.saturation_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.saturation_level)).setProgress(0 + MAX/2);				
			}
		}
	}
    private class CarCameraView {
		private WindowManager mWindowManager;
		private LayoutParams mLayoutParams;
		private View mView;
		private boolean isShow = false;
		private static final int MAX = 40;

		public CarCameraView() {
			mView = ((LayoutInflater)getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.car_camera, null);
			SeekBar.OnSeekBarChangeListener onSeekBarChangeListener = new SeekBar.OnSeekBarChangeListener() {
				@Override
				public void onStopTrackingTouch(SeekBar seekBar) {
				}

				@Override
				public void onStartTrackingTouch(SeekBar seekBar) {
				}

				@Override
				public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
					if(fromUser) {
						switch(seekBar.getId()) {
						case R.id.car_camera_brightness_level:
							((TextView)mView.findViewById(R.id.car_camera_brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
							mHandler.removeMessages(CAR_BRIGHTNESS);
							mHandler.sendEmptyMessageDelayed(CAR_BRIGHTNESS, 200);
							mCarCameraBringtness = progress;
							Timber.i("onProgressChanged:" + progress);
							//mTW.write(0xc6, 0x47,progress+30);
							break;
						case R.id.car_camera_contrast_level:
							((TextView)mView.findViewById(R.id.car_camera_contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
							//mTW.write(0xc6, 0x48,progress+30);
							mCarCameraContrast = progress;
							mHandler.removeMessages(CAR_CONTRAST);
							mHandler.sendEmptyMessageDelayed(CAR_CONTRAST, 200);
							break;
						case R.id.car_camera_saturation_level:
							((TextView)mView.findViewById(R.id.car_camera_saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
							mCarCameraSaturation = progress;
							mHandler.removeMessages(CAR_SATURATION);
							mHandler.sendEmptyMessageDelayed(CAR_SATURATION, 200);
							break;
						}
					}
				}
			};
			((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).setOnSeekBarChangeListener(onSeekBarChangeListener);
			OnClickListener onClickListener = new OnClickListener() {
				@Override
				public void onClick(View view) {
					switch(view.getId()) {
					case R.id.car_camera_brightness_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).getProgress();
						if(--progress <= 0) {
							progress = 0;
						}
						((TextView)mView.findViewById(R.id.car_camera_brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraBringtness = progress;
							mTW.ssWrite(0xF2, 0x0A,mCarCameraBringtness+30-1);
						}else {
							mCarCameraBringtness = progress;						
							mTW.ssWrite(0xc6, 0x47,mCarCameraBringtness+30);
						}
						Timber.i("onProgressChanged:" + progress);
						break;
					}
					case R.id.car_camera_brightness_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).getProgress();
						if(++progress > MAX) {
							progress = MAX;
						}
						((TextView)mView.findViewById(R.id.car_camera_brightness_title)).setText(getString(R.string.brightness) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraBringtness = progress;
							mTW.ssWrite(0xF2, 0x0A,mCarCameraBringtness+30+1);
						}else {
							mCarCameraBringtness = progress;
							mTW.ssWrite(0xc6, 0x47,mCarCameraBringtness+30);
						}
						break;
					}
					case R.id.car_camera_contrast_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).getProgress();
						if(--progress < 0) {
							progress = 0;
						}
						((TextView)mView.findViewById(R.id.car_camera_contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraContrast = progress;						
							mTW.ssWrite(0xF2, 0x0B,mCarCameraContrast+30-1);
						}else {
							mCarCameraContrast = progress;
							mTW.ssWrite(0xc6, 0x48,mCarCameraContrast+30);
						}
						break;
					}
					case R.id.car_camera_contrast_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).getProgress();
						if(++progress > MAX) {
							progress = MAX;
						}
						((TextView)mView.findViewById(R.id.car_camera_contrast_title)).setText(getString(R.string.contrast) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraContrast = progress;						
							mTW.ssWrite(0xF2, 0x0B,mCarCameraContrast+30+1);
						}else {
							mCarCameraContrast = progress;
							mTW.ssWrite(0xc6, 0x48,mCarCameraContrast+30);
						}
						break;
					}
					case R.id.car_camera_saturation_down: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).getProgress();
						if(--progress < 0) {
							progress = 0;
						}
						((TextView)mView.findViewById(R.id.car_camera_saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraSaturation = progress;						
							mTW.ssWrite(0xF2, 0x0C,mCarCameraSaturation+30-1);
						}else {	
							mCarCameraSaturation = progress;
							mTW.ssWrite(0xc6, 0x49,mCarCameraSaturation+30);
						}
						break;
					}
					case R.id.car_camera_saturation_up: {
						int progress = ((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).getProgress();
						if(++progress > MAX) {
							progress = MAX;
						}
						((TextView)mView.findViewById(R.id.car_camera_saturation_title)).setText(getString(R.string.saturation) + "(" + progress + ")");
						((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).setProgress(progress);
						if (TWTW.mCameraId==3&&(TWTW.mModel == 0x16||TWTW.mModel == 0x11)) {
							mCarCameraSaturation = progress;						
							mTW.ssWrite(0xF2, 0x0C,mCarCameraSaturation+30+1);
						}else {
							mCarCameraSaturation = progress;
							mTW.ssWrite(0xc6, 0x49,mCarCameraSaturation+30);
						}
						break;
					}
					}
				}
			};
			mView.findViewById(R.id.car_camera_brightness_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.car_camera_brightness_up).setOnClickListener(onClickListener);
			mView.findViewById(R.id.car_camera_contrast_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.car_camera_contrast_up).setOnClickListener(onClickListener);
			mView.findViewById(R.id.car_camera_saturation_down).setOnClickListener(onClickListener);
			mView.findViewById(R.id.car_camera_saturation_up).setOnClickListener(onClickListener);
			mWindowManager = (WindowManager)getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(450, 290, 0, 0,
				LayoutParams.TYPE_PHONE, 
				LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE, 
				PixelFormat.RGBA_8888);
		}

		public void show() {
			if(mCameraView!=null && mCameraView.isShow){
				mCameraView.hide();
			}
			if(!isShow) {
				int brightness = mCarCameraBringtness;
				((TextView)mView.findViewById(R.id.car_camera_brightness_title)).setText(getString(R.string.brightness) + "(" + brightness + ")");
				((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.car_camera_brightness_level)).setProgress(brightness);
				int contrast = mCarCameraContrast;
				((TextView)mView.findViewById(R.id.car_camera_contrast_title)).setText(getString(R.string.contrast) + "(" + contrast + ")");
				((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.car_camera_contrast_level)).setProgress(contrast);
				int saturation = mCarCameraSaturation;
				((TextView)mView.findViewById(R.id.car_camera_saturation_title)).setText(getString(R.string.saturation) + "(" + saturation + ")");
				((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).setMax(MAX);
				((SeekBar)mView.findViewById(R.id.car_camera_saturation_level)).setProgress(saturation);
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}

		public void hide() {
			if(isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}
	}   
    

    private int getIntPref(String name, int def) {
        SharedPreferences prefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);
        return prefs.getInt(name, def);
    }

    private void setIntPref(String name, int value) {
        SharedPreferences prefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);
        Editor ed = prefs.edit();
        ed.putInt(name, value);
        ed.commit();
    }

    @Override
	protected void onDestroy() {
		restoreVolume();

		mTW.close();
		mTW = null;
		if (mCameraView.isShow) {
			mCameraView.hide();
		}
		/*
		boolean isForward = Settings.System.getInt(getContentResolver(), "SYSTEM_FOWARD_SWITCH", 0)!=0;//倒车结束是否进入前视
    	if (isForward && (TWTW.mTvdtype != 0) && (TWTW.mTvdtype<4)) {
    		Intent it = new Intent();
        	it.setClass(this, LRReverseActivity.class);
        	startActivity(it);
		}*/

		super.onDestroy();
	}

	private void restoreVolume() {
		WeakReference<TWService> twService = TWService.instance ;
		if(twService != null && twService.get() != null) {
			TWService service = twService.get();
			if(service.mCall != 1) {
				mTW.write(0x0203, 0x01, lastVolumeLevel);
				sendVolumeLevelBroadcast(lastVolumeLevel);
			}
			new Handler().postDelayed(() -> {
				TWService s = twService.get();
				// Only restore volume-dialog visibility when Reverse is no longer active
				if (s != null && s.mReverse == 0) {
					s.hideVolume = false;
				}
			}, 500);
		}
	}

	private void openCamera() {
    	if(mCamera == null) {
    		try {
				if(TWTW.mCameraId==3){
				//mTW.write(0x9f18, 0);
					mTW.write(0x9f11, getIntPref("brightness", 0));
					mTW.write(0x9f12, getIntPref("contrast", 0));
					mTW.write(0x9f13, getIntPref("saturation", 0));
				}			
				
				int brightness = getIntPref("brightness", 0);
				brightness+=100;
    			if(brightness < 0) {
    				brightness = 0;
    			} else if(brightness > 255) {
    				brightness = 255;
    			}
    			int contrast = getIntPref("contrast", 0);
				contrast+=100;
    			if(contrast < 0) {
    				contrast = 0;
    			} else if(contrast > 255) {
    				contrast = 255;
    			}
    			int saturation = getIntPref("saturation", 0);
				saturation+=100;
    			if(saturation < 0) {
    				saturation = 0;
    			} else if(saturation > 255) {
    				saturation = 255;
    			}
    			setAnalogInputColor(brightness, contrast, saturation);
			
    			mCamera = Camera.open(TWTW.mCameraId);
				Parameters param = mCamera.getParameters();
				if(isCvbsCamera())//CVBS
				param.setPreviewSize(1920, 480);
				else if(is1080PCamera())
				param.setPreviewSize(1920, 1072);//param.setPreviewSize(1920, 960);
				else
				param.setPreviewSize(1280, 720);
				mCamera.setParameters(param);
					
				//if((TWTW.mMirror==1)||mMirror) mCamera.setCameraFlipStatus(1);
				//if(mMirror) mCamera.setCameraFlipStatus(1);
				//else mCamera.setCameraFlipStatus(0);
				// if((TWTW.mMirror&0x01)==0x01) 
				// {
				// 	if((TWTW.mMirror&0x10)==0x10) 
				// 	mCamera.setCameraFlipStatus(3);
				// 	else
				// 	mCamera.setCameraFlipStatus(1);
				// }
				// else
				// {
				// 	if((TWTW.mMirror&0x10)==0x10) 
				// 	mCamera.setCameraFlipStatus(2);
				// 	else
				// 	mCamera.setCameraFlipStatus(0);
				// }
    			
    		} catch (Exception e) {
    		}
    	}
		startPreview();
		mSignalCount = 0;
    }
	
	private void closeCamera()
	{
		setPreview(false);
		if(mCamera != null) {
			mCamera.release();
			mCamera = null;
		}
	}

    @Override
    protected void onResume() {
        super.onResume();
		if(isCvbsCamera()||is2850Camera())//CVBS/AHD
		setChannel(0);
		mTW.addHandler(TAG, mHandler);
		//if(TWTW.mReverseUnused!=2)
		mTW.write(REQUEST_REVERSE, 1);

//		mTW.write(0x0104, 2, 10);


		mHandler.sendEmptyMessageDelayed(OPEN, 10);
		mWaitMcuReverseCount = 0;
		mMcuReverse = 0;
		if(TWTW.mModel == 0x71) {
			//if(mRadar == -1) {
			//	mRadar = 1;
				mReverse.setVisibility(View.VISIBLE);
				mBReverse2.setVisibility(View.VISIBLE);
			//}
		}
		mHandler.removeMessages(REVERSE_CHECK);
		mHandler.sendEmptyMessageDelayed(REVERSE_CHECK, 500);


		setReverseVolume();

		IntentFilter filter = new IntentFilter("com.tw.service.ACTION_RPA_UPDATE");
		registerReceiver(rpaUpdateReceiver, filter);
		Timber.d("RPA update receiver registered.");
    }

    @Override
    protected void onPause() {
		super.onPause();
		mTW.removeHandler(TAG);
		mHandler.removeMessages(OPEN);
		mHandler.removeMessages(SIGNAL);
		//setPreview(false);
		closeCamera();
		mWarningImage.setVisibility(View.GONE);
		/*
		if(mCamera != null) {
			mCamera.release();
			mCamera = null;
		}*/
		//if(TWTW.mReverseUnused!=2)
		mTW.write(REQUEST_REVERSE, 0);

		unregisterReceiver(rpaUpdateReceiver);
		Timber.d("RPA update receiver unregistered.");

    }

	public void touch(int x, int y) {
		x = x * 255 / (w - 1);
		y = y * 255 / (h - 1);
		mTW.write(0x020a, 0x00, x | (y<<8));
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		int x = (int)event.getX();
		int y = (int)event.getY();
		switch(event.getActionMasked()) {
		case MotionEvent.ACTION_DOWN: {
			showCamera_settings();
			try{
				if((x > 170) && x < (w - 130)){//inc touch area
					if (mMode2!=-1) {
							if(mBReverse6.getVisibility() == View.VISIBLE){
							mReverse.setVisibility(View.GONE);
								mBReverse6.setVisibility(View.GONE);
						}else{
								mBReverse6.setVisibility(View.VISIBLE);
							mBReverse4.setVisibility(View.GONE);
							mReverse.setVisibility(View.VISIBLE);
							if(TWTW.mCType == 1)
								mTW.ssWrite(0x90, 0x40,0x40);
							else
								mTW.ssWrite(0x90, 0x40,0xd0);							
						}
					}else if(TWTW.mModel == 0x16){				
						if(mBReverse4.getVisibility() == View.VISIBLE){
							mReverse.setVisibility(View.GONE);
							mBReverse4.setVisibility(View.GONE);
						}else{
							mBReverse4.setVisibility(View.VISIBLE);
							mReverse.setVisibility(View.VISIBLE);
							if(TWTW.mCType == 1)
								mTW.ssWrite(0x90, 0x40,0x40);
							else
								mTW.ssWrite(0x90, 0x40,0xd0);							
						}
					}else if(TWTW.mModel == 0x12 && TWTW.mCType == 4){				
						if(mBReverse.getVisibility() == View.VISIBLE){
							mBReverse.setVisibility(View.GONE);
						}else{
							mReverse.setVisibility(View.VISIBLE);
							mBReverse.setVisibility(View.VISIBLE);						
						}
					}else if(TWTW.mModel == 0x22 || TWTW.mModel == 0x23 || TWTW.mModel == 0x26 || TWTW.mModel == 0x27){
						if(mBReverse3.getVisibility() == View.VISIBLE){
							mReverse.setVisibility(View.GONE);
							mBReverse3.setVisibility(View.GONE);
						}							
						else{
							mReverse.setVisibility(View.VISIBLE);
							mBReverse3.setVisibility(View.VISIBLE);
						}						
					}
					else{
						if(mRadar >= 0) {
							if(++mRadar > 1) {
								mRadar = 0;
							}
							mReverse.setVisibility((mRadar == 1) ? View.VISIBLE : View.GONE);
						}
					}
				}	
			} catch (Exception e) {
				Timber.e(e);
			}				
			break;
		}
		case MotionEvent.ACTION_UP:
			touch(x, y);
			break;
		case MotionEvent.ACTION_MOVE:
			break;
		case MotionEvent.ACTION_CANCEL:
			break;
		}
		return super.onTouchEvent(event);
	}    
    
    private int mMode = 0;
    private int mMode2 = -1;
    
    public void onClick(View v) {
    	switch(v.getId()) {
    	case R.id.reverse_close:
    		if(TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
        		mTW.ssWrite(0xc6, 0x01, 0x00);
    		} else {
    			mTW.write(0x0507, 0x00);
    		}
    		break;
    	case R.id.reverse3_close:
    		mBReverse3.setVisibility(View.GONE);
    		break;
    	case R.id.reverse_voice:
    		if(TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
        		mTW.ssWrite(0xc6, 0x00, (mRadarVoice == 1) ? 0x00 : 0x01);
    		} else if(TWTW.mModel == 0x11 || TWTW.mModel == 0x16){
    			mTW.ssWrite(0xc6, 0xab, (mRadarVoice == 1) ? 0x00 : 0x01);
    		}
    		break;
    	case R.id.reverse_mode:
			if(++mMode > 1) {
				mMode = 0;
			}
    		if(TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
    			mTW.ssWrite(0xc6, 0x02, mMode);
    		}
    		break;
    	case R.id.reverse_switch:
    		if((TWTW.mModel & 0xf0) == 0x10) {
				mTW.sendHandler(TWService.TAG, 0xff05);
    		}
    		break;
    	case R.id.reverse4_close:
    		mBReverse4.setVisibility(View.INVISIBLE);
    		break;
    	case R.id.reverse4_voice:
    		mTW.ssWrite(0xc6, 0xab, (mRadarVoice == 1) ? 0x00 : 0x01);
    		break;
    	case R.id.reverse4_mode1:
    		mTW.ssWrite(0xc6, 0x46, 0);
    		break;
    	case R.id.reverse4_mode2:
    		mTW.ssWrite(0xc6, 0x46, 1);
    		break;
    	case R.id.reverse4_mode3:
    		mTW.ssWrite(0xc6, 0x46, 2);
    		break;
    	case R.id.reverse4_mode4:
    		mTW.ssWrite(0xc6, 0x46, 3);
    		break;
    	case R.id.reverse5_close:
    		mBReverse6.setVisibility(View.INVISIBLE);
    		break;
    	case R.id.reverse5_mode1:
    		mTW.ssWrite(0xF2, 0x01, 0xFF);
    		break;
    	case R.id.reverse5_mode2:
    		mTW.ssWrite(0xF2, 0x02, 0xFF);
    		break;
    	case R.id.reverse5_mode3:
    		mTW.ssWrite(0xF2, 0x03, 0xFF);
    		break;
    	case R.id.reverse5_mode4:
    		mTW.ssWrite(0xF2, 0x09, 0xFF);
    		break;
    	case R.id.reverse4_display_set:
    	case R.id.reverse5_display_set:
    		if(mCarCameraView == null){
    			mCarCameraView = new CarCameraView();
    		}
    		if(TWTW.mCType == 1)
				mTW.ssWrite(0x90, 0x40,0xb0);
			else
				mTW.ssWrite(0x90, 0x40,0xd0);
    		mTW.ssWrite(0x90, 0x40,0xb0);
    		if(mCarCameraView.isShow)
    			mCarCameraView.hide();	
    		else
    			mCarCameraView.show();
    		break;
    	case R.id.reverse_fv:
    		if(TWTW.mModel == 0x71) {
        		mTW.ssWrite(0xc6, 0x02, 0x01);
        		mTW.ssWrite(0xc7, 0x01);
    		}
    		break;
    	case R.id.reverse_wa:
    		if(TWTW.mModel == 0x21 || TWTW.mModel == 0x22 || TWTW.mModel == 0x23 || TWTW.mModel == 0x26 || TWTW.mModel == 0x27) {
    			if (TWTW.mCType==4) {
    				mTW.ssWrite(0xF2, 0x02, 0xFF);
    			}else if (TWTW.mCType==8) {
    				if (TWTW.mModel == 0x26) {
    					mTW.write(0x0501, 0x84, 0x01,new byte[]{ (byte)0x01});
					} else if (TWTW.mModel == 0x23) {
						mTW.write(0x0501, 0x8A, 0x01,new byte[]{ (byte)0x01});
					}  				
				}else {
        		mTW.ssWrite(0xc6, 0x40, 0x01);
				}
    		}
    		break;
    	case R.id.reverse_std:
    		if(TWTW.mModel == 0x21 || TWTW.mModel == 0x22 || TWTW.mModel == 0x23 || TWTW.mModel == 0x26 || TWTW.mModel == 0x27) {
    			if (TWTW.mCType==4) {
    				mTW.ssWrite(0xF2, 0x01, 0xFF);
    			}else if (TWTW.mCType==8) {
    				if (TWTW.mModel == 0x26) {
    					mTW.write(0x0501, 0x84, 0x01,new byte[]{ (byte)0x00});
					} else if (TWTW.mModel == 0x23) {
						mTW.write(0x0501, 0x8A, 0x01,new byte[]{ (byte)0x00});
					}  				
				}else {
        		mTW.ssWrite(0xc6, 0x40, 0x00);
				}
    		}
    		break;
    	case R.id.reverse_ol:
    		if(TWTW.mModel == 0x21 || TWTW.mModel == 0x22 || TWTW.mModel == 0x23 || TWTW.mModel == 0x26 || TWTW.mModel == 0x27) {
    			if (TWTW.mCType==4) {
    				mTW.ssWrite(0xF2, 0x03, 0xFF);
    			}else if (TWTW.mCType==8) {
    				if (TWTW.mModel == 0x26) {
    					mTW.write(0x0501, 0x84, 0x01,new byte[]{ (byte)0x02});
					} else if (TWTW.mModel == 0x23) {
						mTW.write(0x0501, 0x8A, 0x01,new byte[]{ (byte)0x02});
					}  				
				}else {
        		mTW.ssWrite(0xc6, 0x40, 0x02);
				}
    		}
    		break;
    	case R.id.camera_settings:
    		if(mCameraView.isShow)
    			mCameraView.hide();	
    		else
    			mCameraView.show();
    		break;
		case R.id.btn_adjust:
    		if (btnState==0){
    			btnAdjust.setText(getString(R.string.save));
                btnReset.setVisibility(View.VISIBLE);
                reverseLineRuler.adjustLineRuler();
                btnState=1;
            }else {
                btnAdjust.setText(getString(R.string.adjust));                
                reverseLineRuler.saveLineRuler();
                btnReset.setVisibility(View.GONE);
                btnState=0;
            }
    		break;
    	case R.id.btn_reset:
    		reverseLineRuler.resetLineRuler();
    		break;
    			
    	
    		
    	}
    }

	private class RTLoader extends AsyncTask<Void, Void, Drawable> {
		@Override
		protected Drawable doInBackground(Void... params) {
			try {
				return getResources().getDrawable(R.drawable.reverse_l_bg);
			} catch (Exception e) {
			}
			return null;
		}

		@Override
		protected void onPostExecute(Drawable drawable) {
			if(drawable != null) {
				try {
					mDrawable = drawable;
					if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE_DIRECTION", 0)==0){
						mDrawable.setLevel(mSW/4);
					}else{
						mDrawable.setLevel((48-mSW)/4);
					}
					findViewById(R.id.lreverse).setBackground(mDrawable);
				} catch (Exception e) {
				}
			}
		}
	}

	private void setSW1(int sw) {
		// 0x2600
		sw /= -405;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW2(int sw) {
		// 0x4d80
		sw /= -826;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW3(int sw) {
		// 0x3100
		sw /= 522;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW4(int sw) {
		// 0x218
		sw /= 22;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW5(int sw) {
		// 0x1200
		sw /= -192;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW6(int sw) {
		// 50
		sw /= 2;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW7(int sw) {
		// 360
		sw /= 15;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW8(int sw) {
		// 7800
		sw /= 325;
		sw += 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW(int sw, int max) {
		sw = -sw * 24 / max + 24;
		if(sw > 48) {
			sw = 48;
		} else if(sw < 0) {
			sw = 0;
		}
		setSW(sw);
	}

	private void setSW(int sw) {
		if(mSW != sw) {
			mSW = sw;
			if(mDrawable != null) {
				if(Settings.System.getInt(getContentResolver(), "SYSTEM_LINE_DIRECTION", 0)==0){
					mDrawable.setLevel(mSW/4);
				}else{
					mDrawable.setLevel((48-mSW)/4);
				}
			}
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

	public void reverse4modeRefresh(int mode) {
		((ImageView)findViewById(R.id.reverse4_mode1)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse4_mode2)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse4_mode3)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse4_mode4)).getDrawable().setLevel(0);
		switch(mode){
			case 0:
				((ImageView)findViewById(R.id.reverse4_mode1)).getDrawable().setLevel(1);
				break;
			case 1:
				((ImageView)findViewById(R.id.reverse4_mode2)).getDrawable().setLevel(1);
				break;
			case 2:
				((ImageView)findViewById(R.id.reverse4_mode3)).getDrawable().setLevel(1);
				break;
			case 3:
				((ImageView)findViewById(R.id.reverse4_mode4)).getDrawable().setLevel(1);
				break;			
		}
	}


	
	public void reverse5modeRefresh(int mode) {
		((ImageView)findViewById(R.id.reverse5_mode1)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse5_mode2)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse5_mode3)).getDrawable().setLevel(0);
		((ImageView)findViewById(R.id.reverse5_mode4)).getDrawable().setLevel(0);
		switch(mode){
			case 1:
				((ImageView)findViewById(R.id.reverse5_mode1)).getDrawable().setLevel(1);
				break;
			case 2:
				((ImageView)findViewById(R.id.reverse5_mode2)).getDrawable().setLevel(1);
				break;
			case 3:
				((ImageView)findViewById(R.id.reverse5_mode3)).getDrawable().setLevel(1);
				break;
			case 9:
				((ImageView)findViewById(R.id.reverse5_mode4)).getDrawable().setLevel(1);
				break;			
		}
	}
	private int btnStateCamera=0;
	private String cis_string= "";
    private int mCsi_type = 0;//倒车制式
    private int mTvd_type = 0;//倒车模式：0:360 1:ahd 2:cvbs
	private static final int CFG_REVERSE_TYPE = 0xfff7;
    private void showCISDialog(){
        final AlertDialog.Builder normalDialog = new AlertDialog.Builder(this);
        normalDialog.setTitle(cis_string);
        normalDialog.setPositiveButton(getString(R.string.ok),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        mHandler.removeMessages(CFG_REVERSE_TYPE);
                        mHandler.sendEmptyMessageDelayed(CFG_REVERSE_TYPE,200);
                    }
                });
        normalDialog.setNegativeButton(getString(R.string.canal),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                    }
                });
        normalDialog.show();
    }


	public void sendVolumeLevelBroadcast(int level) {
		final Intent intent = new Intent();
		intent.setAction("com.android.level");
		intent.putExtra("level", level);
//		intent.putExtra("level", getCurrentMusicVolume());
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.shahineq", "com.hooshafzar.shahineq.receivers.VolumeLevelReceiver"));
		sendBroadcast(intent);

	}
}