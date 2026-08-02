package com.tw.service;

import static com.tw.service.utils.TopAppHandler.getTopApplication;

import android.app.ActivityManager;
import android.app.ActivityManager.RunningTaskInfo;
import android.app.ActivityManagerNative;
import android.app.ActivityTaskManager;
import android.app.AlarmManager;
import android.app.IActivityManager;
import android.app.Instrumentation;
import android.app.Service;
import android.app.UiModeManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.AudioManager.OnAudioFocusChangeListener;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileUtils;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.LocaleList;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteException;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.method.ScrollingMovementMethod;
import android.tw.john.InteractionController;
import android.tw.john.TWUtil;
import com.tw.service.utils.ReleaseTree;

import timber.log.Timber;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnLongClickListener;
import android.view.WindowManager;
import android.view.WindowManager.LayoutParams;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class TWService extends Service {
	public static final String TAG = "TWService";
	private static final boolean DBG = false;

	private static final String CONFIG = "/data/tw/config";

	public static final int REQUEST_DVD = 0xff02;
	public static final int REQUEST_A2DP = 0xff08;

	public static TWTW mTW = null;

	private int mRadarVoice = -1;
	private int mparkingAssist = -1;
	public int mReverse = 0;
	private boolean bSleep = false;
	private boolean bPoweroff = false;
	private int mLRReverse = 0;
	public int mSource = -1;
	private int mbkSource = -1;
	public int mCall = 0;
	private int mActivity = 0;
	private int mLevel = 0, mMax = 0;
//	private float normalizeVolumeRatio =4f/3f;
	private float normalizeVolumeRatio =1;
	public static WeakReference<TWService> instance;
	private int mSR = 0;
	private boolean isSystemNavi = false;
	private int mConfig = -1;
	private int mShutdownTime = 0;
	private boolean isStartRecorder = false;
	private boolean isStartNavi = false;
	private boolean isDoor = false;
	private boolean isFRadar = false;
	private boolean isAir = false;
	private boolean isRoundadas = false;
	private boolean isBaony = false;
	private boolean isZt360 = false;
	private boolean isTWDvr = false;
	private boolean isAt360 = false;
	private boolean isLd360 = false;
	private boolean isStart360 = false;
	private boolean isZsender = false;
	private boolean isCsender = false;
	private boolean isEQ = false;
	private boolean isYoufang4G = false;
	//private boolean isAUX = false;
	//private boolean isTV = false;
	private boolean isBTMusicMode = false;
	private int mStartTA = 0;
	private int mRdsFlag = 0;
	private boolean isInvalid = false;
	private static final int DV_MUSIC = 15;
	private static final int DV_MUSIC_IIS = 13; //IIS 13
	private static final int DV_MUSIC_NAVI = 11;
	private static final int DV_V_NAVI = 15;
	private static final int DV_V_CALL = 15;
	private int mMusic = DV_MUSIC;
	private int mMusicNavi = DV_MUSIC_NAVI;
	private int mVNavi = DV_V_NAVI;
	private boolean isMusicPlaying = false;
	private boolean isMusicResume = false;
	private ComponentName mTopActivity = null;
	private ComponentName m360TopActivity = null;
	private boolean isGTBT = false;
	private Toast mToast;
	private int mMode = 0;
	private static final int mModeId[] = {
			R.string.radio, R.string.navi, R.string.music, R.string.video,
			R.string.bt, R.string.tv, R.string.aux, R.string.ipod,
			R.string.disc, 0
	};
	private int mModeMedia = 0;
	private static final int mModeMediaId[] = {R.string.music, R.string.video, 0};

	private static final int REVERSE_CHECK = 0xff00;
	private static final int MODE_ID = 0xff01;
	private static final int MM_ID = 0xff02;
	private static final int BV_HIDE = 0xff03;
	private static final int FRV_HIDE = 0xff04;
	private static final int FRV_SHOW = 0xff05;
	private static final int DOOR_HIDE = 0xff06;
	private static final int START_RECORDER = 0xff07;
	private static final int END_RECORDER = 0xff08;
	private static final int SHUTDOWN = 0xff09;
	private static final int START_NAVI = 0xff0a;
	private static final int START_TA = 0xff0b;
	private static final int TA_EVENT = 0xff0c;
	private static final int HEARTBEAT = 0xff0f;
	private static final int REQUEST_BT = 0xff10;
	private static final int UNMUTE_MUSIC = 0xff11;
	private static final int REQUEST_SHUTDOWN = 0xffff;
	private static final int NET_START = 0xfffd;
	private static final int NET_STOP = 0xfffc;
	private static final int NET_MSG = 0x9f1d;
	private static final int NET_MSG_TIMEOUT = 0xfffa;
	private static final int NET_MSG_DELAYED = 0xfff9;
	private static final int SLEEP_TIMEOUT = 0xfffe;

	private static final int INITAUDIOMANAGER = 0xfff8;

	private static final int REQUEST_RESET = 0xff12;
	private static final int PREINSTALL_START = 0xff13;
	private static final int PREINSTALL_COMPLETE = 0xff14;
	private static final int RESET_START = 0xff15;
	private static final int SHOW360ERROR_START = 0xff16;
	private static final int CPUTOHOT_START = 0xff17;
	private static final int CPUTOHOT_END = 0xff18;
	private static final int CPUTEMP_SHOW = 0xff19;

	private static final int START_FREEMEM = 0xff20;
	private static final int START_SENDER = 0xff21;

	private static final int START_PENGHUIAPK = 0xff29;
	private static final int START_PENGHUIAPK2 = 0xff22;
	private static final int START_PENGHUIAPK2_1 = 0xff30;
	private static final int START_PENGHUIAPK3 = 0xff23;
	private static final int SHOWBOOTANIM_START = 0xff24;
	private static final int SHOWBOOTANIM_END = 0xff25;
	private static final int GOTO_FORWARD = 0xff26;
	private static final int START_QZSCONNECT = 0xff27;
	private static final int START_QZSCONNECT2 = 0xff28;
	private Boolean isStartPengHuiapk2 = true;
	private Boolean isStartPengHuiapk2_1 = true;
	private Boolean isStartPengHuiapk = true;
	private Boolean isStartPengHuiapk3 = true;
	public final String TW_OPEN_RECENTS = "com.android.systemui.recents.TWOPEN";
	private static final String EASYCONN_BROADCAST = "net.easyconn.a2dp.acquire";

	private boolean isCfgFinished = false;
	private boolean isPrestallFinished = false;

	private int sleepSource = -1;
	private int lastSleepSource = -1; //rayan
	private int sleepMode = 0;
	private String sleepPath = null;
	private boolean bWifiOn = false;
	private boolean bWifiApOn = false;
	private boolean bWifiWakeupOn = false;
	private boolean bWifiScanOn = false;
	private int netRun = -1;
	private int net_arg1 = 0;
	protected boolean nightMode;
	private boolean nightModeold;
	private int reverseMute;
	private int currentLightValue;
	private int blmode;
	private int oem;
	private int dspCode;
	//private int test360count=0;
	private String naviName = "";
	private String naviPackName = "";
	private String mdisp = "";
	private boolean lowMem = false;
	private boolean cpuHotEnable = false;
	private boolean cpuHot = false;
	private boolean copyFiles = false;
	private boolean startBootAnim = false;
	private boolean carplayPhoneCall = false;
	private boolean carplayConnected = false;
	private boolean carplayMirrorConnected = false;
	private boolean carplayMirrorChangeSource = false;
	//for dvr tcpip
	///*
	private Thread mDvrThreadClient = null;
	private Socket mDvrSocketClient = null;
	private OutputStream mDvrOutputClient = null;
	private InputStream mDvrInputClient = null;

	private int mPasswordPage = 0;
	private boolean mPowerMode = false;

	private int mLockScreen = 0;

	//===================temperature========================
	public int overHeatLimit = 115 ;
	public boolean showTextViews = false ;

	//=================rayan_bootanimation==================
	private boolean SHOW_BOOT_ANIMATION = false;

	//=================reverse ready (FastReverse -> ReverseActivity handoff)==================
	// Tells the MCU that Android has finished booting and is ready to take over
	// the reverse-gear display (0x9f17). Until this is sent, the MCU keeps showing
	// its own native "FastReverse" camera view because Android isn't up yet.
	// This must be sent the instant boot really completes (Launcher visible),
	// not on a delayed poll that can be stuck behind other boot-time work on mHandler.
	private HandlerThread mReverseReadyThread;
	private Handler mReverseReadyHandler;
	private volatile boolean mReverseReadySent = false;
	private BroadcastReceiver mBootCompletedReceiver;

	private final Handler handler = new Handler();
	private Runnable runnable;
	final Runnable mScreenshotTimeout = new Runnable() {
		@Override
		public void run() {
			synchronized (mScreenshotLock) {
				if (mScreenshotConnection != null) {
					unbindService(mScreenshotConnection);
					mScreenshotConnection = null;
				}
			}
		}
	};
	private final long elapsedTimeToShowBootAnim = 20; //second

//	private long startTime = 0;
	boolean hideVolume = false;


	private void DvrConnect() {
		if (mDvrSocketClient == null) {
			try {
				//Log.e(TAG, "=======DvrConnect======");
				mDvrSocketClient = new Socket("192.168.42.100", 5677);
				if (mDvrSocketClient != null) {
					mDvrInputClient = mDvrSocketClient.getInputStream();
					mDvrOutputClient = mDvrSocketClient.getOutputStream();
					mDvrThreadClient = new Thread(DvrThreadClient);
					mDvrThreadClient.start();
//					DvrGetProductInfo(0, 0, 0);
					DvrGetProductInfo(1, 1, 5);
				}
			} catch (Exception e) {
				Timber.e("=======TCP/IP connect error======");
				unregisterDvrConnect();
				DvrConnect();
			}
		} else {
//			DvrGetProductInfo(1, 0, 0);
		}
	}

	private Runnable DvrThreadClient = new Runnable() {
		public void run() {
			do {
				try {
					int count = 0;
					byte[] b = new byte[1024];
					if ((count = mDvrInputClient.read(b)) > 0) {
						String data = new String(b, 0, count, "UTF-8");
						String voltage = data.substring(data.lastIndexOf("<voltage>") + 9, data.lastIndexOf("</voltage>"));
						String record = data.substring(data.lastIndexOf("<record>") + 8, data.lastIndexOf("</record>"));
						Intent intent = new Intent("com.tw.launcher.dvrinfo");
						intent.putExtra("msg_Voltage", voltage);
						intent.putExtra("msg_Record", record);
						sendBroadcast(intent);
					}
				} catch (Exception e) {
					Timber.e("=======Dvr.read error======" + e);
				}
			} while (mDvrSocketClient != null);
		}
	};

	private void DvrSendStr(String data) {
		if (mDvrOutputClient != null) {
			try {
				Timber.d("DvrSendStr:" + data);
				mDvrOutputClient.write(data.getBytes());
			} catch (Exception e) {
				Timber.e("=======DvrSendStr====error==");
			}
		}
	}
	private boolean usbBroadcastIsAllowed = true;
	private boolean usbBroadcastIsAllowedAfterBoot = true;

	private void updateUsbBroadcastIsAllowed() {
		usbBroadcastIsAllowed = !bSleep && mReverse == 0 && mPasswordPage == 0;
		Timber.i("updateUsbBroadcastIsAllowed: " + usbBroadcastIsAllowed
				+ " (bSleep=" + bSleep + " mReverse=" + mReverse + " mPasswordPage=" + mPasswordPage + ")");
	}

	private void unregisterDvrConnect() {
		try {
			if (mDvrSocketClient != null) {
				mDvrSocketClient.close();
				mDvrSocketClient = null;
			}
		} catch (Exception e) {
		}
		if (mDvrThreadClient != null) {
			mDvrThreadClient.interrupt();
			mDvrThreadClient = null;
		}
	}
	//*/

	private void startNet() {
	}

	private void stopNet() {
	}

	private void setBlightLevelChange() {
		int blightMode = 0;
		if (blmode == 0) {
			blightMode = nightMode ? 1 : 0;
		} else if (blmode == 1) {
			blightMode = 0;
		} else if (blmode == 2) {
			blightMode = 1;
		}
		if (currentLightValue > 7) {
			mTW.write(0x0204, blightMode, 5);
		} else if (currentLightValue > 3) {
			mTW.write(0x0204, blightMode, 1);
		} else {
			mTW.write(0x0204, blightMode, 10);
		}
	}
	private final BroadcastReceiver mPackReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			try {
				String action = intent.getAction();
				if (Intent.ACTION_PACKAGE_ADDED.equals(action)) {
					Uri packageUri = intent.getData();
					if (packageUri == null) {
						return;
					}

					String packageName = packageUri.getSchemeSpecificPart();
					if (packageName == null) {
						Timber.e("No package name");
						return;
					}

					Intent it = getPackageManager().getLaunchIntentForPackage(packageName);
					if (it != null && it.getComponent() != null) {
						ComponentName cn = it.getComponent();
						if (!TextUtils.equals(packageName, "com.zjinnova.zlink")) {
							return;
						}
						// Suding Carplay:  com.zjinnova.zlink/com.suding.speedplay.ui.MainActivity
						// ZhiJian Carplay: com.zjinnova.zlink/com.zjinnova.android.zlink.features.main.MainActivity

						Timber.d("ACTION_PACKAGE_ADDED:" + "ComponentName:" + cn);

						if (cn.toString().startsWith("ComponentInfo{com.zjinnova.zlink/com.suding")) {
							SystemProperties.set("persist.sys.tw.link", "0");
						} else if (cn.toString().startsWith("ComponentInfo{com.zjinnova.zlink/com.zjinnova")) {
							SystemProperties.set("persist.sys.tw.link", "2");
						}
					}

				}
			} catch (Exception e) {
				Timber.d("mPackReceiver:" + e.getMessage());
			}
		}
	};	private final Handler mHandler = new Handler(Objects.requireNonNull(Looper.myLooper())) {
		@Override
		public void handleMessage(Message msg) {
			try {

				Timber.i("msg.what = " + msg.what + " - " + "msg.arg1 = " + msg.arg1 + " - " + "msg.arg2 = " + msg.arg2);
//				String objMsg = "NULL";
//				if(msg.obj != null){
//					objMsg = msg.obj.toString();
//				}
//				Log.i("CHECKALLMESSAGES", "msg.what = " + msg.what + " - " + "msg.arg1 = " + msg.arg1 + " - " + "msg.arg2 = " + msg.arg2+" - " + "msg.obj = " + objMsg);

				switch (msg.what) {


					case 0x0204: {
						nightMode = msg.arg1 == 1 ? true : false;
						int dayValue = msg.arg2 & 0xff;
						int nightValue = (msg.arg2 >> 8) & 0xff;
						currentLightValue = 0;
						if (blmode == 0) {
							currentLightValue = nightMode ? nightValue : dayValue;
						} else if (blmode == 1) {
							currentLightValue = dayValue;
						} else if (blmode == 2) {
							currentLightValue = nightValue;
						}
						if (nightModeold != nightMode) {
							if (carplayConnected) {
								if (nightMode)
									sendBroadcast(new Intent("com.zjinnova.zlink.action.OUT_DARK_START"));
								else
									sendBroadcast(new Intent("com.zjinnova.zlink.action.OUT_DARK_STOP"));
							}
							nightModeold = nightMode;
						}
					}
					break;
					case 0x0102: {
						if (blmode != msg.arg2) {
							blmode = msg.arg2;
							//changeUiMode();
						}
						mTW.write(0x0204, 0xff);
					}
					case INITAUDIOMANAGER: {
						initmAudioManager();
						break;
					}
					case NET_MSG_DELAYED:
						mTW.write(0x0202, 0x08, msg.arg1);
						break;
					case NET_MSG_TIMEOUT: {
						if (bSleep) {
							if (mSR != 0x02) {
								Timber.e("BUGBUG");
							}
							mHandler.removeMessages(NET_MSG_DELAYED);
							if (SystemProperties.getInt("persist.tw.kill", 0) == 0)
								killPackages(true,false);
							mTW.write(0x0202, 0x08, 0);
							Timber.i("+SLEEP3");
							net_arg1 = 0;
							mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state mem");
						}
						break;
					}
					case UNMUTE_MUSIC:
						Timber.d("UNMUTE_MUSIC");
						muteMusic(false);
						break;
					case TA_EVENT:
						mHandler.removeMessages(TA_EVENT);
						showTaTpSt(false);
						break;
					case RETURN_BRAKE: // rayan_brake
						//mBrake = !(msg.arg1 == 0);
						mBrake = (msg.arg1 == 0);

						sendBrakeBroadcast(mBrake);

						Timber.i("brake state changed : "+mBrake);//mBrake = > 0 : brake engaged - 1 : brake not engaged
//						Log.i("TWService","brake state changed msg.arg2 : "+msg.arg2);//mBrake = > 0 : brake engaged - 1 : brake not engaged
						break;
//					case YOUTUBE:
//						if("com.google.android.youtube".equals(getTopApplication(getApplication()))  && !mBrake && !windowWaning && SystemProperties.getInt("sys.tw.forcepip", 0) != 1){
//							ytbWindowManager.addView(warningView, ytbLayoutParams);
//							windowWaning = true;
//						}else if(windowWaning && (!"com.google.android.youtube".equals(getTopApplication(getApplication())) || mBrake || SystemProperties.getInt("sys.tw.forcepip", 0) == 1)){
//							ytbWindowManager.removeView(warningView);
//							windowWaning = false;
//						}
//						mHandler.removeMessages(YOUTUBE);
//						mHandler.sendEmptyMessageDelayed(YOUTUBE, 1000);
//						break;
					case START_TA:
						if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
							break;
						}
						String ta2 = Settings.System.getString(getContentResolver(), "SYSTEM_TA2");
						if (ta2 != null && ta2.length() > 0) {
							Settings.System.putString(getContentResolver(), "SYSTEM_TA2", "");
							ComponentName ta = ComponentName.unflattenFromString(ta2);
							String packageName = null;
							if (ta != null && (packageName = ta.getPackageName()) != null) {
								ComponentName cn = getTA();
								if (cn == null || !packageName.equals(cn.getPackageName())) {
									Intent it = new Intent();
									it.setComponent(ta);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								}
							}
						}
						break;
					case START_FREEMEM:
						if (mSR == 0)
							freeMem();
						break;
					case START_SENDER:
						if (mSenderView == null) {
							mSenderView = new DotView("", 1);
						}
						if (mSenderView != null) {
							mSenderView.show();
						}
						mHandler.removeMessages(START_SENDER);
						mHandler.sendEmptyMessageDelayed(START_SENDER, 300);
						break;
					case START_PENGHUIAPK:
						if (isStartPengHuiapk) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								ComponentName cn = getTA();
								try {
									Intent it = getPackageManager().getLaunchIntentForPackage("com.chs.mt.hh_dbs460_carplay");
									it.putExtra("carplay_num", 1);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									Intent it1 = getPackageManager().getLaunchIntentForPackage("com.chs.mt.hh_dbs460_carplay.service");
									it1.putExtra("carplay_num", 1);
									it1.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									mTopActivity = cn;
								} catch (Exception e) {
									isStartPengHuiapk = false;
								}
								mHandler.postDelayed(new Runnable() {
									@Override
									public void run() {
										isStartPengHuiapk = false;
									}
								}, 1000);
							} else {
								mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 1000);
							}
						}
						break;
					case START_PENGHUIAPK2:
						if (isStartPengHuiapk2) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								ComponentName cn = getTA();
								try {
									Intent it = getPackageManager().getLaunchIntentForPackage("com.chs.mt.hh_dbp810_carplay_usb");
									it.putExtra("carplay_num", 1);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									mTopActivity = cn;
								} catch (Exception e) {
									isStartPengHuiapk2 = false;
								}
								isStartPengHuiapk2 = false;
							} else {
								mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 1000);
							}
						}
						break;
					case START_PENGHUIAPK2_1:
						if (isStartPengHuiapk2_1) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								ComponentName cn = getTA();
								try {
									Intent it = getPackageManager().getLaunchIntentForPackage("com.chs.mthh.hh_dbp810_carplay_usb1");
									it.putExtra("carplay_status", 1);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									mTopActivity = cn;
								} catch (Exception e) {
									isStartPengHuiapk2_1 = false;
								}
								isStartPengHuiapk2_1 = false;
							} else {
								mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 1000);
							}
						}
						break;
					case START_PENGHUIAPK3:
						if (isStartPengHuiapk3) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								ComponentName cn = getTA();
								try {
									Intent it = getPackageManager().getLaunchIntentForPackage("com.example.ph360panramic");
									it.putExtra("carplay_num", 1);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									Intent it1 = getPackageManager().getLaunchIntentForPackage("com.example.ph360panramic.BludiscService");
									it1.putExtra("carplay_num", 1);
									it1.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									mTopActivity = cn;
								} catch (Exception e) {
									isStartPengHuiapk3 = false;
								}
								isStartPengHuiapk3 = false;
							} else {
								mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 1000);
							}
						}
						startServiceAPK("com.tw.messagehelper", "com.tw.messagehelper.MainService");
						startServiceAPK("com.tw.dsphelper", "com.tw.dsphelper.DspService");
						startServiceAPK("com.tw.cphelper", "com.tw.cphelper.DspService");
						startServiceAPK("com.tw.overscan", "com.tw.overscan.DifferentService");
						break;
					case HEARTBEAT:
//						Log.i(TAG, "HEARTBEAT");
//						Log.i("twtwtw","mTW.write(0x0202, 0x06, mSR) HEARTBEAT");
						mTW.write(0x0202, 0x06, mSR);
						mHandler.removeMessages(HEARTBEAT);
						mHandler.sendEmptyMessageDelayed(HEARTBEAT, 10000);
						break;
					case RESET_START:
						mTW.write(0x0202, 0x01, 0x00);
						break;
					case REQUEST_RESET:
						Timber.d("REQUEST_RESET isPrestallFinished=" + isPrestallFinished + " isCfgFinished=" + isCfgFinished);
						if (isPrestallFinished && isCfgFinished) {
							UIView uiView = new UIView(getString(R.string.warning_reset), 20);
							uiView.lock(true);
							uiView.show();
							//((PowerManager)getSystemService(POWER_SERVICE)).reboot("Config finish, reboot");
							mHandler.removeMessages(RESET_START);
							mHandler.sendEmptyMessageDelayed(RESET_START, 3000);
						} else {
							mHandler.removeMessages(REQUEST_RESET);
							mHandler.sendEmptyMessageDelayed(REQUEST_RESET, 3000);
						}
						break;
					case PREINSTALL_START:
						if (mAppInstallingView == null) {
							mAppInstallingView = new UIView(getString(R.string.warning_preInstal), 20);
						}
						if (mAppInstallingView != null) {
							mAppInstallingView.show();
							mAppInstallingView.lock(true);
						}
						break;
					case PREINSTALL_COMPLETE:
						if (mAppInstallingView != null) {
							mAppInstallingView.hide();
						}
						break;
					case SHOW360ERROR_START:
						if (check360idAndVersion() == 1)//9930 but boot not 9930
						{
							UIView errorView = new UIView(getString(R.string.warning_360must9930), 20);
							errorView.lock(true);
							errorView.show();
						} else if (check360idAndVersion() == 2)//2856 but boot not 2856
						{
							UIView errorView = new UIView(getString(R.string.warning_360must2856), 20);
							errorView.lock(true);
							errorView.show();
						} else {
							UIView errorView = new UIView(getString(R.string.warning_360error), 20);
							errorView.lock(true);
							errorView.show();
						}
						break;
					case CPUTOHOT_START:
						if (mCputmpView != null) {
							mCputmpView.hide();
						}
						if (mCpuhotView == null) {
							mCpuhotView = new UIView(getString(R.string.warning_cpuhot), 20);
						}
						if (mCpuhotView != null) {
							mCpuhotView.show();
							mCpuhotView.lock(true);
						}
						killPackages(false,false);
						break;
					case CPUTOHOT_END:
						if (mCputmpView != null) {
							mCputmpView.hide();
							mCputmpView = null;
						}
						if (mCpuhotView != null) {
							mCpuhotView.hide();
							mCpuhotView = null;
						}
						break;
					case CPUTEMP_SHOW:
						if (mCputmpView == null) {
							mCputmpView = new UIView("CPU:" + getCpuTemp() + "℃", 20);
						}
						if (mCputmpView != null) {
							mCputmpView.set("CPU:" + getCpuTemp() + "℃");
							mCputmpView.show();
						}
						break;
					case SHOWBOOTANIM_START:
						Timber.i("SHOWBOOTANIM_START");
						mHandler.removeMessages(SHOWBOOTANIM_START);
						if (!startBootAnim) {
							startBootAnim = true;
//							mHandler.sendEmptyMessageDelayed(SHOWBOOTANIM_END, 10000);
							mHandler.sendEmptyMessageDelayed(SHOWBOOTANIM_END, 10000);
							SystemProperties.set("service.bootanim.delay", "1");
							Runtime.getRuntime().exec("/system/bin/bootanimation");
						}
						break;
					case SHOWBOOTANIM_END:
						if (startBootAnim) {
							startBootAnim = false;
							SystemProperties.set("service.bootanim.delay", "0");
						}
						break;
					case GOTO_FORWARD:
						mHandler.removeMessages(GOTO_FORWARD);
						if ((Settings.System.getInt(getContentResolver(), "SYSTEM_FOWARD_SWITCH", 0) != 0)//reverse end goto forward
								&& (TWTW.mTvdtype != 0) && (TWTW.mTvdtype < 4)) {
							Intent it = new Intent(TWService.this, LRReverseActivity.class);
							it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
							startActivity(it);
						}
						break;
					// case NET_MSG_PH_DELAYED:
					// Log.i(TAG, "###NET_MSG_PH_DELAYED");
					// mTW.write(0x9e10, 1);
					// break;

					case 0x9f10:
						generateTextViews("0x9f10 and msR " + mSR + " shutdownTime " + mShutdownTime + " msg.arg2 " + msg.arg2);
						if (mSR != 0x01) break;//kaicer add for ACC ON not send 20211217
						if (mShutdownTime < msg.arg2) {
//							mShutdownTime = msg.arg2;
							mShutdownTime = 0;
							Timber.i("SHUTDOWN:" + mShutdownTime);
							mHandler.removeMessages(SHUTDOWN);
							mHandler.sendEmptyMessageDelayed(SHUTDOWN, mShutdownTime);
						}

						Timber.i("line 735===========> mShutdownTime " + mShutdownTime);

						break;
					case SHUTDOWN:
						generateTextViews("SHUTDOWN and sleepSource " + sleepSource);
						if (sleepSource > 0) {
//							if(sleepSource==0x01)sleepSource=0x00; //rayan_source
							lastSleepSource = sleepSource ;
							Timber.i("lastSleepSource : "+lastSleepSource);
							sleepSource = 0x00;//rayan_source
							mTW.write(0x0301, (1 << 7) | (1 << 6), sleepSource);
						}
						Timber.i("REQUEST_SHUTDOWN");

						Timber.i("line 746===========> mShutdownTime " + mShutdownTime);

						mShutdownTime = 0;
						mTW.write(REQUEST_SHUTDOWN);
						break;
					case SLEEP_TIMEOUT:
						generateTextViews("SLEEP_TIMEOUT and bSleep " + bSleep);
						Timber.i("SLEEP_TIMEOUT:" + bSleep);
						if (bSleep)
							mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state mem");
						break;
					case END_RECORDER: {
						if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
							break;
						}
						ComponentName cn = getTA();
						if ((cn != null) && cn.getPackageName().equals("com.tw.recorder")) {
							Intent it = new Intent();
							it.setComponent((ComponentName) msg.obj);
							it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
							startActivity(it);
						}
						break;
					}
					case START_RECORDER:
						if (isStartRecorder) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								try {
									ComponentName cn = getTA();
									Intent it = new Intent();
									it.setClassName("com.tw.recorder", "com.tw.recorder.RecorderActivity");
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									it.putExtra("startRecording", true);
									startActivity(it);
									if ((cn != null) && !cn.getPackageName().equals("com.tw.recorder")) {
										mHandler.sendMessageDelayed(mHandler.obtainMessage(END_RECORDER, cn), 6000);
									}
								} catch (Exception e) {
								}
								isStartRecorder = false;
							} else {
								mHandler.sendEmptyMessageDelayed(START_RECORDER, 5000);
							}
						}
						break;
					case START_NAVI:
						if (isStartNavi) {
							if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) && (mMediaScanCount > 0)) {
								ComponentName cn = getTA();
								BufferedReader br = null;
								try {
									br = new BufferedReader(new FileReader("/data/tw/navi_name"));
									String packageName = br.readLine();
									String className = br.readLine();
									Intent it = getPackageManager().getLaunchIntentForPackage(packageName);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
									mTopActivity = cn;
								} catch (Exception e) {
									isStartNavi = false;
								} finally {
									if (br != null) {
										br.close();
										br = null;
									}
								}
								if (isStartRecorder) {
									mHandler.removeMessages(START_RECORDER);
									mHandler.sendEmptyMessageDelayed(START_RECORDER, isStartNavi ? 5000 : 0);
								}
								isStartNavi = false;
							} else {
								mHandler.sendEmptyMessageDelayed(START_NAVI, 5000);
							}
						}
						break;
					case 0x0112: {
						if (mConfig != msg.arg1) {
							mConfig = msg.arg1;
							isGTBT = (mConfig & 0x06) == 0x06;
							int config = -1;
							try {
								FileInputStream is = new FileInputStream(CONFIG);
								try {
									byte b[] = new byte[4];
									is.read(b);
									config = (b[0] & 0xff) | ((b[1] & 0xff) << 8) | ((b[2] & 0xff) << 16) | ((b[3] & 0xff) << 24);
								} catch (Exception e) {
								} finally {
									if (is != null) {
										is.close();
									}
								}
							} catch (Exception e) {
							}
							if (config != mConfig) {
								int flag = config ^ mConfig;
								if ((config == -1) || ((mConfig & 0x80000000) == 0x80000000)) {
									Timber.d("Clear CONFIG");
									flag = -1;
									mConfig &= ~0x80000000;
									toColor(false);
									toRecorder(false);
									toAir(false);
								}
							/*
							if((flag & 0x06) != 0x00) {
								toBC6(false);
								if((mConfig & 0x02) == 0x02) {
									toBC6(true);
								}
							}*/
								if (SystemProperties.get("persist.import.completed").equals("1")) {
									mHandler.sendEmptyMessageDelayed(REQUEST_RESET, 1000);
									SystemProperties.set("persist.import.completed", "0");
								}
								if ((flag & 0x08) == 0x08) toColor((mConfig & 0x08) == 0x08);
								if ((flag & 0x10) == 0x10) toDVD((mConfig & 0x10) != 0x10);
								if ((flag & 0x20) == 0x20) toRecorder((mConfig & 0x20) == 0x20);
								if ((flag & 0x40) == 0x40) toAir((mConfig & 0x40) == 0x40);
								if ((flag & 0x80) == 0x80) toiPod((mConfig & 0x80) != 0x80);
								if ((flag & 0x100) == 0x100) toTV((mConfig & 0x100) != 0x100);
								if ((flag & 0x200) == 0x200) toAUX((mConfig & 0x200) != 0x200);
								if ((flag & 0x400) == 0x400) toRadio((mConfig & 0x400) != 0x400);
								if ((flag & 0x800) == 0x800) toPlay((mConfig & 0x800) != 0x800);
								if ((mConfig & 0x1000) == 0x1000) {
									mTW.write(0x9f1a, 1, 0, "pm disable com.dofun.market");
								} else {
									mTW.write(0x9f1a, 1, 0, "pm enable com.dofun.market");
								}
								if ((mConfig & 0x2000) == 0x2000) {
									mTW.write(0x9f1a, 1, 0, "pm disable com.dofun.carassistant.car");
								} else {
									mTW.write(0x9f1a, 1, 0, "pm enable com.dofun.carassistant.car");
								}
								try {
									FileOutputStream os = null;
									try {
										os = new FileOutputStream(CONFIG);
										os.write(new byte[]{(byte) (mConfig & 0xff), (byte) ((mConfig >> 8) & 0xff), (byte) ((mConfig >> 16) & 0xff), (byte) ((mConfig >> 24) & 0xff)});
										os.flush();
									} catch (Exception e) {
										new File(CONFIG).delete();
									} finally {
										if (os != null) {
											os.close();
											os = null;
										}
									}
									FileUtils.setPermissions(CONFIG, 0666, -1, -1);
								} catch (Exception e) {
								}
							}
							mModeId[0] = ((mConfig & 0x400) == 0x400) ? 0 : R.string.radio;
							mModeId[5] = ((mConfig & 0x100) == 0x100) ? 0 : R.string.tv;
							mModeId[6] = ((mConfig & 0x200) == 0x200) ? 0 : R.string.aux;
							mModeId[7] = ((mConfig & 0x80) == 0x80) ? 0 : R.string.ipod;
							mModeId[8] = ((mConfig & 0x10) == 0x10) ? 0 : R.string.disc;
							isAir = ((mConfig & 0x40) == 0x40);
							isCfgFinished = true;
						}
						break;
					}
					case 0x010b: {
						byte[] obj = (byte[]) msg.obj;
						int brake = obj[1];
						if (brakeMode != brake) {
							brakeMode = brake;
							speedMode();
						}
						break;
					}
					case 0x010a: {
						if (msg.arg1 == 0) {
							String[] n = ((String) msg.obj).split("-");

							String n3 = n[3];
							dspCode = Integer.parseInt(n3.substring(3, 4), 16);
							Timber.d("dspCode:" + dspCode);
							if (dspCode == 4 || dspCode == 5 || dspCode == 6 || dspCode == 7) {
								mMusic = DV_MUSIC_IIS;
							}

							if (TWTW.mModel == -1) {
								try {
									String n2 = n[2];
									TWTW.mModel = Integer.parseInt(n2.substring(0, 2), 16);
									try {
										TWTW.mCType = Integer.parseInt(n2.substring(2, 3), 16);
									} catch (Exception e) {
									}
									int v = 0x01;
									try {
										//String n3 = n[3];
										try {
											v = Integer.parseInt(n3.substring(4, 6), 16);
										} catch (Exception e) {
										}
									} catch (Exception e) {
									}
									if ((v & 0x01) == 0x01) {
										mTW.write(0x0112, 0xff);
									}
								} catch (Exception e) {
								}
								if (TWTW.mModel == -1) {
									TWTW.mModel = 0x00;
								}
							}
							toDSPEQ(dspCode);
						}
						break;
					}
					case 0x0104: {

						byte[] obj = (byte[]) msg.obj;
						soudPriority = obj[3];
						int speed = obj[4];
						if (speedAudio != speed) {
							speedAudio = speed;
							speedMode();
							Timber.i("speed = "+speed);
						}
						reverseMute = obj[2];
						if (SystemProperties.getInt("persist.touch.beep", 255) != obj[0]) {
							SystemProperties.set("persist.touch.beep", String.valueOf(obj[0]));
							Settings.System.putInt(getContentResolver(), "sound_effects_enabled", obj[0] == 0 ? 0 : 1);
						}

						Timber.i("speed = "+speedAudio);
						break;
					}
					case 0x0106: {
						byte[] obj = (byte[]) msg.obj;
						if (mVNavi != (obj[0] & 0xff)) {
							mVNavi = obj[0] & 0xff;
							if (mVNavi < 1) mVNavi = 1;
							if (!isSystemNavi)
								mAudioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, mVNavi, 0);//check hamed
						}
						mMusicNavi = obj[1] & 0xff;
						if (mMusicNavi < 1) mMusicNavi = 1;
						break;
					}
					case 0x9f1b: {
						if (!isSystemNavi) {
							isNavi = msg.arg1 == 0;
							muteNavi();
						}
						break;
					}

					case 0x9e00: {
						mActivity = msg.arg1;
						break;
					}
					case 0x9e11: {
						int source = msg.arg2;
						if ((source & 0x80) == 0x80) {
							if ((source & 0x7f) != mSource) {
								break;
							}
							source = 0;
						} else {
							if (source != 0) {
								requestAudioFocus();
							}
						}
						mTW.write(0x0301, (1 << 7) | (1 << 6), source);
						break;
					}
					case 0x0301: {
						Timber.d("0X0301:" + msg.arg1 + " mSource:" + mSource);
						if (mSource < 0) {
							pauseMediaPlayersForSource(msg.arg1);
							resume(msg.arg1, false);
							//kaicer add for penghui
							if ((oem == 0x0023) && (SystemProperties.getInt("persist.spdif.out", 1) == 1)) {
								if ((msg.arg1 == 0x01)
										|| (msg.arg1 == 0x02)
										|| (msg.arg1 == 0x04)
										|| (msg.arg1 == 0x05)
										|| (msg.arg1 == 0x07)
										|| (((mConfig & 0x04) == 0x04) && (msg.arg1 == 0x08))
								)
									mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 0");
								else
									mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 1");
							}
							if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
								break;
							}
						} else if (mSource != msg.arg1) {
							pauseMediaPlayersForSource(msg.arg1);
							switch (mSource) {
								case 0x01:
								case 0x0c:
									if (dspCode == 3) {
										mTW.write(0x9f1a, 1, 0, "tinymix 8 0");//fm in off
										mTW.write(0x9f1a, 1, 0, "tinymix 12 0");
									}
									break;
								case 0x03:
									mTW.write(0x9e03, 6);
									break;
								case 0x04:
									mTW.write(0x9e04, 6);
									break;
								case 0x08:
									//mTW.write(0x9e08, 6);
									break;
								case 0x09:
									mTW.write(0x9e09, 6);
									break;
							}
							if (msg.arg1 != 0) {
								mbkSource = -1;
								if (msg.arg1 != 0x03) isMusicResume = false;
								if (!carplayMirrorChangeSource)
									requestAudioFocus();
								carplayMirrorChangeSource = false;
								//kaicer add for penghui
								if ((oem == 0x0023) && (SystemProperties.getInt("persist.spdif.out", 1) == 1)) {
									if ((msg.arg1 == 0x01)
											|| (msg.arg1 == 0x02)
											|| (msg.arg1 == 0x04)
											|| (msg.arg1 == 0x05)
											|| (msg.arg1 == 0x07)
											|| (((mConfig & 0x04) == 0x04) && (msg.arg1 == 0x08))
									)
										mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 0");
									else
										mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 1");
								}
							}
						}
						if (dspCode == 3) {
							switch (msg.arg1) {
								case 0x01:
								case 0x0c:
									if ((mCall == 0) && (!isMute)) {
										mTW.write(0x9f1a, 1, 0, "tinymix 8 1");//fm in on
										mTW.write(0x9f1a, 1, 0, "tinymix 12 1");
									}
									break;
							}
						}
						mSource = msg.arg1;
						ActivityTaskManager.getService().onTWSourceChange(mSource);
						break;
					}
					case 0x0302: {//phone call state rayan
						Timber.d("0x0302:" + msg.arg1 + " mCall:" + mCall + " carplayPhoneCall:" + carplayPhoneCall);
						//if(carplayPhoneCall&&(mCall==1)) break;
						if (mCall != msg.arg1) {
							mCall = msg.arg1;
							try {
								sendBroadcast(new Intent(((mCall == 0) && (mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0))
										? "com.unisound.intent.action.DO_UNMUTE" : "com.unisound.intent.action.DO_MUTE")
										.putExtra("call", mCall)
										.putExtra("reverse", mReverse));
							} catch (Exception e) {
							}
							if (!isSpeechMute) {
								if (oem == 0x0023) {
									if ((mSource == 0x01)
											|| (mSource == 0x02)
											|| (mSource == 0x04)
											|| (mSource == 0x05)
											|| (mSource == 0x07)
											|| (mbkSource > 0)) {
										if (mCall == 0) {
											mTW.write(0x0301, (1 << 7) | (1 << 6), mbkSource);
											mbkSource = -1;
										} else {
											mbkSource = mSource;
											mTW.write(0x0301, (1 << 7) | (1 << 6), 0);
										}
									}
								} else {

								}
							}
						}
						//mCall = msg.arg1;
						mHandler.removeMessages(UNMUTE_MUSIC);
						if (mCall == 0) {
							if (!isSpeechMute) {
								mHandler.sendEmptyMessageDelayed(UNMUTE_MUSIC, 1500);
							}
						} else {
							muteMusic(true);
						}
					/*try{
	 					sendBroadcast(new Intent(((mCall == 0) && (mReverse == 0))
								? "com.unisound.intent.action.DO_UNMUTE" : "com.unisound.intent.action.DO_MUTE")
								.putExtra("call", mCall)
								.putExtra("reverse", mReverse));
					} catch (Exception e) {
					}*/
						if (mCall != 0) {
							setBL("bl_lock");
						} else if (mReverse == 0) {
							setBL("bl_unlock");
						}
						break;
					}
					case 0x020c:
						if (isTvd360())//360
						{
							if (mLRReverse != msg.arg1) {
								if (msg.arg1 == 0x01) {
									if (check360notRunning() && (!isLd360))
										send360ViewMode("rightView");
								} else if (msg.arg1 == 0x02) {
									if (check360notRunning() && (!isLd360))
										send360ViewMode("leftView");
								}
								mLRReverse = msg.arg1;
							}
						} else {/*
						if(mLRReverse != msg.arg1) {
							mLRReverse = msg.arg1;
							if(mLRReverse != 0) {
								if(mReverse != 0) {
									mLRReverse = 0;
									break;
								}
								try {
									Intent it = new Intent(TWService.this, LRReverseActivity.class);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								} catch (Exception e) {
								}
							}
						}*/
						}
						break;
					case 0x020b:
					case 0x9f1c: {
						if (startBootAnim) {
							startBootAnim = false;
							mHandler.removeMessages(SHOWBOOTANIM_END);
							SystemProperties.set("service.bootanim.delay", "0");
						}
						if (TWTW.mReverseUnused == 1) break;
						if (mReverse != msg.arg1) {
							checkGotoForward(msg.arg1);
							mReverse = msg.arg1;
							mHandler.removeMessages(REVERSE_CHECK);
							changeSenderReverse(mReverse);//kaicer add for sender
							if (mReverse != 0) {
								// Reverse has highest priority: suppress and dismiss volume dialog immediately
								hideVolume = true;
								if (mVolumePanel != null) {
									mVolumePanel.hide();
								}
								if (mSource != -1) {
									String name = getRuningPackageName();
                                    isTopYoutube = "com.google.android.youtube".equals(name);
									if (isTvd360()) //360
									{
										if (check360notRunning())
											start360Activity(false);
									} else {
										Intent it = new Intent(TWService.this, ReverseActivity.class);
										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										startActivity(it);

										mFRadarView.setRefresh();
									}
								}
								mHandler.sendEmptyMessageDelayed(REVERSE_CHECK, 500);
							} else {
								hideVolume = false;
								if (mSource < 0) {
									mTW.write(0x0301, 0xff);
								}
							}
							try {
								if ((oem == 0x0023) && (mReverse != 0)) {

								} else
									sendBroadcast(new Intent(((mCall == 0) && ((mReverse == 0) || (reverseMute == 0)))
											? "com.unisound.intent.action.DO_UNMUTE" : "com.unisound.intent.action.DO_MUTE")
											.putExtra("call", mCall)
											.putExtra("reverse", mReverse));
							} catch (Exception e) {
							}
//							if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
							if (mReverse != 0  || mLockScreen != 0) {
								setBL("bl_lock");
								mHandler.removeMessages(0x909);
							} else if (mCall == 0) {
								setBL("bl_unlock");
								if (isTopYoutube) {
									isTopYoutube = false;
									mHandler.sendEmptyMessageDelayed(0x909, 2000);
								}
							}
							updateUsbBroadcastIsAllowed();
						}
						break;
					}
					case 0x909:
						if (getRuningPackageName().equals("com.google.android.youtube"))//kaicer add 20220811
							InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0);
						break;
					case 0x8201:
					case 0x0201: {
						switch (msg.arg2) {
							case 0x01:
								// vol_up
								break;
							case 0x02:
								// vol_down
								break;
							case 0x03:
								// mute

								break;
							case 0x04:
								// power
								break;
							case 0x05:
								// cw
								switch (mSource) {
									case 0x00:
										InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_NEXT, 0);
										break;
									case 0x01:
										mTW.write(0x0401, 0x02, 0x00);
										break;
									case 0x02:
										mTW.write(REQUEST_DVD, 0x1e);
										break;
									case 0x03:
										mTW.write(0x9e03, 3);
										break;
									case 0x0a:
									case 0x04:
										mTW.write(0x9e04, 3);
										break;
									case 0x05:
										mTW.write(0x0803, 0x00, 2);
										break;
									case 0x08:
										mTW.write(REQUEST_A2DP, 2);
										break;
									case 0x09:
										mTW.write(0x9e09, 3);
										break;
									case 0x0d:
										mTW.ssWrite(0xc5, 0x04);
										break;
								}
								break;
							case 0x06:
								// ccw
								switch (mSource) {
									case 0x00:
										InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, 0);
										break;
									case 0x01:
										mTW.write(0x0401, 0x02, 0x01);
										break;
									case 0x02:
										mTW.write(REQUEST_DVD, 0x1c);
										break;
									case 0x03:
										mTW.write(0x9e03, 4);
										break;
									case 0x0a:
									case 0x04:
										mTW.write(0x9e04, 4);
										break;
									case 0x05:
										mTW.write(0x0803, 0x00, 1);
										break;
									case 0x08:
										mTW.write(REQUEST_A2DP, 3);
										break;
									case 0x09:
										mTW.write(0x9e09, 4);
										break;
									case 0x0d:
										mTW.ssWrite(0xc5, 0x03);
										break;
								}
								break;
							case 0x07:
								// eject
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if (msg.arg1 == 0x1) {
									mTW.write(REQUEST_DVD, 0x0c);
								} else {
									mTW.write(REQUEST_DVD, 0x90);
								}
								break;
							case 0x08: // rayan_audio off on
								// audio off
                                /*if (mSource == 0) {
                                    InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PAUSE, 0);
                                } else if (mSource > 0) {
                                    if (mReverse != 0) {
                                        break;
                                    }
                                    mTW.write(0x0301, (1 << 7) | (1 << 6), 0);
                                }*/


/*								if (msg.arg1 == 0) {
									muteSpeech(false);
								} else if (msg.arg1 == 1) {
									muteSpeech(true);
								}*/

								powerMode(!mPowerMode,true);
								break;
							case 0x81://rayan_acc time

//								generateTextViews("acc time received");
								killRecentTasks(false,false);
								killPackages(false,false);

								Timber.i("line : 1389");
								break;
							case 0x74://rayan_password page

								if (msg.arg1 == 0) { // password page closed
									mPasswordPage = 0;
									Timber.i("mPasswordPage = 0");
								} else if (msg.arg1 == 1) { // password page is open
									mPasswordPage = 1;
									Timber.i("mPasswordPage = 1");
									killRecentTasks(false,false);

									Timber.i("line : 1402");

								}
								updateUsbBroadcastIsAllowed();

								break;
							case 0x75://rayan_hide/unhide volume
//								Log.i("TWService---", "hideVolume :"+msg.arg1);
//
//								hideVolume = (msg.arg1 == 1)?true:false ;

								break;
							case 0x76://rayan_lockscreen
								playBeep();
								if (msg.arg1 == 0) { // lockscreen closed
									mLockScreen = 0;
									Timber.i("lockscreen = 0");
								} else if (msg.arg1 == 1) { // lockscreen is open
									mLockScreen = 1;
									Timber.i("lockscreen = 1");

								}
								break;
							case 0x77: {

//								// Rayan_beep
//								byte[] obj = (byte[]) msg.obj;
//								if (msg.arg1 == 0) {
//									obj = new byte[]{0, 2, 1, 2, 0};
//								} else
//									obj = new byte[]{1, 2, 1, 2, 0};
//								soudPriority = obj[3];
//								int speed = obj[4];
//								if (speedAudio != speed) {
//									speedAudio = speed;
//									speedMode();
//								}
//								reverseMute = obj[2];
//								if (SystemProperties.getInt("persist.touch.beep", 255) != obj[0]) {
//									SystemProperties.set("persist.touch.beep", String.valueOf(obj[0]));
//									Settings.System.putInt(getContentResolver(), "sound_effects_enabled", obj[0] == 0 ? 0 : 1);
//								}
//								break;
							}
							case 0x78: { // Rayan_soundMix_state hamed
//								mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, msg.arg1 == 1 ? 8 : 15, 0);
//								mAudioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, msg.arg1 == 1 ? 15 : 15, 0);
								break;
							}
							case 0x79: { // Rayan_set_Navi_app hamed

								setNaviName(msg.arg1 == 1 ? "com.google.android.apps.maps" : "org.rajman.neshan.traffic.tehran.navigator");
								break;
							}
							case 0x80: { // Rayan_sendVolume
								sendVolumeLevelBroadcast(mVolumePanel.getmLevel(), false);
//								Log.i("volumepanelHAMED",mVolumePanel.getmLevel()+"");
								break;
							}
//							case 0x10: {
//								// rayan_home
//								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
//									break;
//								}
//						/*
//						Intent it = new Intent(Intent.ACTION_MAIN);
//						it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//						it.addCategory(Intent.CATEGORY_HOME);
//						startActivity(it);
//						*/
////								clearNeshan();
////								clearCash();
////								InteractionController.sendKey(KeyEvent.KEYCODE_HOME, 0);
//
//								sendStatusBarBroadcast(-1, 1);
//
//								break;
//							}

							case 0x09: {
								if (SystemProperties.getInt("persist.tw.cursor.keycode.type", 0) == 0) {
									InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_LEFT, 0);
								} else {
									InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_UP, 0);
								}
								break;
							}
							case 0x0a: {
								if (SystemProperties.getInt("persist.tw.cursor.keycode.type", 0) == 0) {
									InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, 0);
								} else {
									InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_DOWN, 0);
								}
								break;
							}
                            case 0x10: {

								playBeep();
                                // home
                                if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
                                    break;
                                }
						/*
						Intent it = new Intent(Intent.ACTION_MAIN);
						it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
						it.addCategory(Intent.CATEGORY_HOME);
						startActivity(it);
						*/

                                InteractionController.sendKey(KeyEvent.KEYCODE_HOME, 0);
                                break;
                            }
							case 0x11:
								// menu
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_MENU, 0);
								break;
							case 0x12:
								playBeep();
								// back
								if (mReverse != 0 || mPasswordPage != 0) {
									break;
								}
								if (/*(soudPriority != 2) && */((msg.arg1 & 0x0a) != 0x00)) {
									mTW.write(0x0301, (1 << 7) | (1 << 6), 0);
								}
								//InteractionController.sendKey(KeyEvent.KEYCODE_BACK, 0);
								onBack();
								break;
							case 0x13: {//rayan_next
								// next



								String forgroundPackage = getTopApplication(getApplicationContext());
//								if(forgroundPackage.equals("com.hooshafzar.videoplayer.shahin")){
								if(forgroundPackage.equals("com.hooshafzar.videoplayer")){
									sendVideoNextPrevBroadcast(true);
								}else if(mSource == 0x03){
									sendMusicNextPrevBroadcast(true);
								}

								if (ShortCutKeyCheck(msg.arg1, msg.arg2)) break;
								switch (mSource) {
									case 0x00:
										InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_NEXT, 0);
										break;
									case 0x01:
										switch (mTW.write(0xfff1)) {
											case 0x0011:
											case 0x0016:
											case 0x0030:
											case 0x0079:
											case 0x0122:
											case 0x0123:
												break;
											default:
												if (msg.arg1 == 0x01) {
													mTW.write(0x9e01, 3);
												} else {
													mTW.write(0x9e01, 9);
												}
												break;
										}
										break;
									case 0x02:
										mTW.write(REQUEST_DVD, 0x1e);
										break;
									case 0x03://rayan_next_music
//										sendMusicNextPrevBroadcast(true);
//										sendVideoNextPrevBroadcast(true);
//										mTW.write(0x9e03, 3);
										break;
									case 0x0a:
									case 0x04:
										mTW.write(0x9e04, 3);
										break;
									case 0x05:
										mTW.write(0x0803, 0x00, 4);
										break;
									case 0x08:
										mTW.write(REQUEST_A2DP, 2);
										break;
									case 0x09:
										mTW.write(0x9e09, 3);
										break;
									case 0x0d:
										mTW.ssWrite(0xc5, 0x04);
										break;
								}
								break;
							}
							case 0x14:
								// pp
								if (ShortCutKeyCheck(msg.arg1, msg.arg2)) break;
								switch (mSource) {
									case 0x00:
										InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0);
										break;
									case 0x02:
										mTW.write(REQUEST_DVD, 0x1b);
										break;
									case 0x03:
										mTW.write(0x9e03, 1);
										break;
									case 0x0a:
									case 0x04:
										mTW.write(0x9e04, 1);
										break;
									case 0x08:
										mTW.write(REQUEST_A2DP, 0);
										break;
									case 0x09:
										mTW.write(0x9e09, 1);
										break;
								}
								break;
							case 0x15: {//rayan_prev
								// prev

								String forgroundPackage = getTopApplication(getApplicationContext());
//								if(forgroundPackage.equals("com.hooshafzar.videoplayer.shahin")){
								if(forgroundPackage.equals("com.hooshafzar.videoplayer")){
									sendVideoNextPrevBroadcast(false);
								}else if(mSource == 0x03){
									sendMusicNextPrevBroadcast(false);
								}

								if (ShortCutKeyCheck(msg.arg1, msg.arg2)) break;
								switch (mSource) {
									case 0x00:
										InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, 0);
										break;
									case 0x01:
										switch (mTW.write(0xfff1)) {
											case 0x0011:
											case 0x0016:
											case 0x0030:
											case 0x0079:
											case 0x0122:
											case 0x0123:
												break;
											default:
												if (msg.arg1 == 0x01) {
													mTW.write(0x9e01, 4);
												} else {
													mTW.write(0x9e01, 10);
												}
												break;
										}
										break;
									case 0x02:
										mTW.write(REQUEST_DVD, 0x1c);
										break;
									case 0x03://rayan_prev_music
//										sendMusicNextPrevBroadcast(false);
//										sendVideoNextPrevBroadcast(false);
//										mTW.write(0x9e03, 4);
										break;
									case 0x0a:
									case 0x04:
										mTW.write(0x9e04, 4);
										break;
									case 0x05:
										mTW.write(0x0803, 0x00, 3);
										break;
									case 0x08:
										mTW.write(REQUEST_A2DP, 3);
										break;
									case 0x09:
										mTW.write(0x9e09, 4);
										break;
									case 0x0d:
										mTW.ssWrite(0xc5, 0x03);
										break;
								}
								break;
							}
							case 0x16:
								// ffwd
								switch (mSource) {
									case 0x02:
										mTW.write(REQUEST_DVD, 0x23);
										break;
									case 0x03:
										mTW.write(0x9e03, 9);
										break;
									case 0x09:
										mTW.write(0x9e09, 9);
										break;
								}
								break;
							case 0x17:
								// rew
								switch (mSource) {
									case 0x02:
										mTW.write(REQUEST_DVD, 0x24);
										break;
									case 0x03:
										mTW.write(0x9e03, 10);
										break;
									case 0x09:
										mTW.write(0x9e09, 10);
										break;
								}
								break;
							case 0x18: {//rayan_bt

								playBeep();
								if (carplayConnected) break;
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x08) {
									break;
								}
								if (mCall != 0) {
									break;
								}
								switch (oem) {
									case 0x0016:
										break;
									default:
										Intent it = new Intent();
										it.setClassName("com.tw.bt", "com.tw.bt.ATBluetoothActivity");
										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										startActivity(it);
										break;
								}
								break;
							}
							case 0x19:
								// reject
								break;
							case 0x1a:
								// bn
								//setBL("bl_x");
								setBlightLevelChange();
								break;
							case 0x1f:
								// button
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								mButtonView.show();
								mHandler.removeMessages(BV_HIDE);
								mHandler.sendEmptyMessageDelayed(BV_HIDE, 3000);
								break;
							case 0x20: { //rayan_navi
								playBeep();
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

								sendPannelKeyBroadcast("navi");
								Timber.i("FirstBoot Removed");
//								mTW.write(0x0104, 0x00, 1);
//								SystemProperties.set("persist.touch.beep","1");
//								Settings.System.putInt(getContentResolver(), "sound_effects_enabled", 1);

								//=====================hamed_copy bootanim====================
//								mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
//								mTW.write(0x9f1a, 1, 0, "cp /data/data/org.rajman.neshan.traffic.tehran.navigator/ /mnt/sdcard/apk/");
//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/apk/BluetoothShahin-release-1.4.4.apk /system/priv-app/BluetoothShahin-release-1.4.4.apk");
//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/apk/FileProvider-armeabi-v7a-release.apk /system/priv-app/FileProvider-armeabi-v7a-release.apk");
//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/apk/Launcher.apk /system/priv-app/Launcher.apk");
//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/apk3/Shahin-TW-service-2.1.apk /system/priv-app/Shahin-TW-service-2.1.apk");
//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/apk2/UartService-release-1.6.1.apk /system/priv-app/UartService-release-1.6.1.apk");
//								mTW.write(0x9f1a, 1, 0, "cp mnt/sdcard/apk/BluetoothShahin-release-1.4.5.apk /system/priv-app/BluetoothShahin-release-1.4.5.apk");
//								mTW.write(0x9f1a, 1, 0, "cp mnt/sdcard/apk/app-armeabi-v7a-release.apk /system/priv-app/app-armeabi-v7a-release.apk");
//								mTW.write(0x9f1a, 1, 0, "cp data/app/org.Faradid.Inav-9kEPcCkZHP3VBMXn_REi9g /mnt/sdcard/apk/test");
//
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/BluetoothShahin-release-1.4.5.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/app-armeabi-v7a-release.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/Launcher.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/Shahin-TW-service-2.1.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/UartService-release-1.6.1.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/com.tw.eq_936a");
//								mTW.write(0x9f1a, 3, 0, "chmod 644 /data/data/org.rajman.neshan.traffic.tehran.navigator/");
//
//								mTW.write(0x9f1a, 1, 0, "mount -o ro,remount /");

//								mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/tw-service.apk /system/priv-app/tw-service.apk");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/priv-app/tw-service.apk");

//								mTW.write(0x9f1a, 3, 0, "cp /mnt/sdcard/bootanimation7.zip /system/media/bootanimation.zip");
//								mTW.write(0x9f1a, 3, 0, "cp -r system/etc/goc /mnt/sdcard/");
//								mTW.write(0x9f1a, 3, 0, "chmod 755 /system/media/bootanimation.zip");

								//==============hamed_remove bootanim================
//								mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/media/bootanimation.zip");


								//==============hamed_remove priv-app================
//								mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
//
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.hooshafzar.launcher2.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.hooshafzar.uart");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.bt");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.service");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/DoFunPlay");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/DoFunWeather");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.tv_f39c");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/Truck360");

//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/Launcher.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/launcher.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.hooshafzar.launcher2.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/UartService-release-1.6.0.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/ShahinBluetooth-release-1.3.0.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/Shahin-TW-service.apk");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.music_a41e");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.video_869a");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/com.tw.dvd_8f6e");
//								mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/Baony360");


//								mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");

//
//								new Thread(new Runnable() {
//									@Override
//									public void run() {
//										try {
////											mTW.write(0x9f1a, 1, 0, "cp /mnt/sdcard/compress/Launcher.apk /system/priv-app/launcher.apk");
////											mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/com.hooshafzar.launcher2/com.hooshafzar.launcher2.apk");
//											mTW.write(0x9f1a, 1, 0, "cp -r /mnt/sdcard/compress/ /system/priv-app/");
//
//
//
//										} catch (Exception e) {
//											Log.e(TAG, "copyThemeToDefaultDir:" + e.getLocalizedMessage());
//										}
//									}
//								}).start();

//								mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/Launcher.apk");
//								mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/UartService-release-1.6.0.apk");
//								mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/ShahinBluetooth-release-1.3.0.apk");
//								mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/Shahin-TW-service.apk");


								break;
							}
							case 0x21: {//rayan_radio
								playBeep();
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x01) {
									break;
								}
								BufferedReader br = null;
								try {
									br = new BufferedReader(new FileReader("/data/tw/radio_name"));
									String packageName = br.readLine();
									String className = br.readLine();
									Intent it = new Intent();
									it.setClassName(packageName, className);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								} catch (Exception e) {
									try {
//										playBeep();
										Intent it = new Intent();
										it.setClassName("com.tw.radio", "com.tw.radio.RadioActivity");
										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										startActivity(it);
									} catch (Exception ex) {
									}
								} finally {
									if (br != null) {
										br.close();
										br = null;
									}
								}
								break;
							}
							case 0x22: {
								// apps
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								Intent it = new Intent(Intent.ACTION_MAIN);
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								it.addCategory(Intent.CATEGORY_HOME);
								it.putExtra("apps", true);
								startActivity(it);
								break;
							}
							case 0x23: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x04) {
									break;
								}
                                /*Intent it = new Intent();
                                it.setClassName("com.tw.ipod", "com.tw.ipod.AiPodActivity");
                                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(it);*/
								sendPannelKeyBroadcast("blank");
								break;
							}
							case 0x24: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x02) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.dvd", "com.tw.dvd.DVDActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x25: { //rayan_mode

								playBeep();

								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

								sendPannelKeyBroadcast("mode");


//								sendPannelKeyBroadcastTest("mode");

                                /*if (mReverse != 0) {
                                    break;
                                }
                                if (ShortCutKeyCheck(msg.arg1, msg.arg2)) break;
                                do {
                                    if (++mMode == mModeId.length) {
                                        mMode = 0;
                                    }
                                } while (mModeId[mMode] == 0);
//						mToast.setText(mModeId[mMode]);
//						mToast.show();
						ToastCustom.makeText(getApplicationContext(), getString(mModeId[mMode]), ToastCustom.LENGTH_SHORT).show();
						mHandler.removeMessages(MM_ID);
						mHandler.removeMessages(MODE_ID);
						mHandler.sendEmptyMessageDelayed(MODE_ID, 2000);*/
								break;
							}
							case 0x26: {
								break;
							}
							case 0x27: {
                                if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x05) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.tv", "com.tw.tv.TVActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
                            case 0x28: { // Rayan_AUX

								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
                                    break;
                                }

								if (msg.arg1 == 0x02) {
                                    sendAUXBroadcast(0);
									Timber.i("AUX disconnected");
								} else if (msg.arg1 == 0x01) {
                                    sendAUXBroadcast(1);
									Timber.i("AUX connected");
                                }

                                /*if (mReverse != 0) {
                                    break;
                                }
                                if ((mActivity & 0x8f) == 0x07) {
                                    break;
                                }
                                Intent it = new Intent();
                                it.setClassName("com.tw.auxin", "com.tw.auxin.AuxInActivity");
                                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(it);*/
								break;
							}
							case 0x29: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x03) {
									break;
								}
								BufferedReader br = null;
								try {
									br = new BufferedReader(new FileReader("/data/tw/music_name"));
									String packageName = br.readLine();
									String className = br.readLine();
									Intent it = new Intent();
									it.setClassName(packageName, className);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								} catch (Exception e) {
									try {
//										Intent it = new Intent();
//										it.setClassName("com.tw.music", "com.tw.music.MusicActivity");
//										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//										startActivity(it);
									} catch (Exception ex) {
									}
								} finally {
									if (br != null) {
										br.close();
										br = null;
									}
								}
								break;
							}
							case 0x2b:
								// radar
								if (isTvd360()) break;//360
								if (msg.arg1 == 0x01) {
									mHandler.removeMessages(FRV_SHOW);
									mFRadarView.hide();
								} else {
									mFRadarView.show();
									mHandler.removeMessages(FRV_HIDE);
									mHandler.sendEmptyMessageDelayed(FRV_HIDE, 1000);
								}
								break;
							case 0x2c: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x09) {
									break;
								}
								BufferedReader br = null;
								try {
									br = new BufferedReader(new FileReader("/data/tw/video_name"));
									String packageName = br.readLine();
									String className = br.readLine();
									Intent it = new Intent();
									it.setClassName(packageName, className);
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								} catch (Exception e) {
									try {
										Intent it = new Intent();
										it.setClassName("com.tw.video", "com.tw.video.VideoActivity");
										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										startActivity(it);
									} catch (Exception ex) {
									}
								} finally {
									if (br != null) {
										br.close();
										br = null;
									}
								}
								break;
							}
							case 0x2d: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.alensw.PicFolder", "com.alensw.PicFolder.GalleryActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x2e: { //rayan_media

								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

								sendPannelKeyBroadcast("media");

                                /*if (mReverse != 0) {
                                    break;
                                }
                                do {
                                    if (++mModeMedia == mModeMediaId.length) {
                                        mModeMedia = 0;
                                    }
                                } while (mModeMediaId[mModeMedia] == 0);
//						mToast.setText(mModeMediaId[mModeMedia]);
//						mToast.show();
                                ToastCustom.makeText(getApplicationContext(), getString(mModeMediaId[mModeMedia]), ToastCustom.LENGTH_SHORT).show();
                                mHandler.removeMessages(MODE_ID);
                                mHandler.removeMessages(MM_ID);
                                mHandler.sendEmptyMessageDelayed(MM_ID, 2000);*/
								break;
							}
							case 0x2f: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x08) {
									break;
								}
								Intent it = new Intent();
								if (isBTMusicMode) {
									it.setClassName("com.tw.bt", "com.tw.bt.ATA2dpActivity");
								} else {
									it.setClassName("com.tw.bt", "com.tw.bt.ATBluetoothActivity");
								}
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x30:
								mTW.write(REQUEST_DVD, 0x0a);
								break;
							case 0x31:
							case 0x32:
							case 0x33:
							case 0x34:
							case 0x35:
							case 0x36:
							case 0x37:
							case 0x38:
							case 0x39:
								switch (mSource) {
									case 0x02:
										mTW.write(REQUEST_DVD, msg.arg2 - 0x30);
										break;
								}
								break;
							case 0x3a: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_UP, 0);
								break;
							}
							case 0x3b: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_DOWN, 0);
								break;
							}
							case 0x3c: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_LEFT, 0);
								break;
							}
							case 0x3d: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, 0);
								break;
							}
							case 0x3f: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								InteractionController.sendKey(KeyEvent.KEYCODE_ENTER, 0);
								break;
							}
							case 0x40:
								mTW.write(REQUEST_DVD, 0x19);
								break;
							case 0x41:
								mTW.write(REQUEST_DVD, 0x16);
								break;
							case 0x42: { //rayan_eq
                                /*if (mReverse != 0 || getRuningPackageName().contains("com.tw.eq")) {
                                    break;
                                }
                                Intent it = new Intent();
                                it.setClassName("com.tw.eq", "com.tw.eq.EQActivity");
                                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(it);*/

								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

								Intent it = new Intent();
								it.setClassName("com.rayan.qucikeq", "com.rayan.qucikeq.EQActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								try {
									startActivity(it);
								} catch (Exception e) {
								}


								break;
							}
							case 0x43:
								break;
							case 0x44:
								mTW.write(REQUEST_DVD, 0x2b);
								break;
							case 0x45:
								mTW.write(REQUEST_DVD, 0x2a);
								break;
							case 0x46:
								mTW.write(REQUEST_DVD, 0x3c);
								break;
							case 0x47:
								mTW.write(REQUEST_DVD, 0x12);
								break;
							case 0x48:
								mTW.write(REQUEST_DVD, 0x2f);
								break;
							case 0x49:
								mTW.write(REQUEST_DVD, 0x31);
								break;
							case 0x4a:
								mTW.write(REQUEST_DVD, 0x32);
								break;
							case 0x4b:
								mTW.write(REQUEST_DVD, 0x0b);
								break;
							case 0x4c:
								switch (mSource) {
									case 0x01: {//rayan_radio
										playBeep();
										if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
											break;
										}
										if ((mActivity & 0x8f) == 0x01) {
											break;
										}
										Intent it = new Intent();
										it.setClassName("com.tw.radio", "com.tw.radio.RadioActivity");
										it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										startActivity(it);
										break;
									}
									case 0x02:
										mTW.write(REQUEST_DVD, 0x0d);
										break;
								}
								break;
							case 0x4d:
								mTW.write(REQUEST_DVD, 0x33);
								break;
							case 0x4e:
								// *
								break;
							case 0x4f:
								// #
								break;
							case 0x50: //Rayan_link
								playBeep();
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								PackageManager pm = getPackageManager();
								try {
									Intent intent = pm.getLaunchIntentForPackage("net.easyconn");
									if (intent != null) {
										intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
										intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
										startActivity(intent);
//										sendStatusBarBroadcast(0, -1);
									}
								} catch (Exception e) {
//									sendStatusBarBroadcast(1, -1);
									e.printStackTrace();
								}
								// help
								break;
							case 0x51: {//Rayan_recents
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((msg.arg1 & 0x0a) != 0x00) {
									InteractionController.sendKey(KeyEvent.KEYCODE_MENU, 0);
								} else {
									//sendBroadcast(new Intent("com.android.internal.policy.statusbar.CMD").putExtra("key", "recent_apps"));
									sendBroadcast(new Intent(TW_OPEN_RECENTS));//上面发的广播无作用
								}
								break;
							}
							case 0x52:
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								takeScreenshot();
								break;
							case 0x53: {
								ActivityManager.MemoryInfo mi0 = new ActivityManager.MemoryInfo();
								mActivityManager.getMemoryInfo(mi0);
								BufferedReader br = null;
								String packageName2 = null;
								if (mSource == 0x03)
									mTW.write(0x9f00, 0x03, 0, null);
								killRecentTasks(true,false);
								Timber.i("line : 2279");

								try {
									br = new BufferedReader(new FileReader("/data/tw/navi_name"));
									packageName2 = br.readLine();
								} catch (Exception e) {
								} finally {
									if (br != null) {
										br.close();
										br = null;
									}
								}

								BufferedReader brCustomPip = null;
								String pckCustomPip = null;
								try {
									brCustomPip = new BufferedReader(new FileReader("/data/tw/custom_pip_app_name"));
									pckCustomPip = brCustomPip.readLine();
								} catch (Exception e) {
								} finally {
									if (brCustomPip != null) {
										brCustomPip.close();
										brCustomPip = null;
									}
								}

								List<ActivityManager.RunningAppProcessInfo> appInfos = mActivityManager.getRunningAppProcesses();
								if (appInfos != null) {
									for (ActivityManager.RunningAppProcessInfo appInfo : appInfos) {
										if (appInfo.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
											String[] pkgList = appInfo.pkgList;
											if (pkgList != null) {
												for (String pkg : pkgList) {
													if ("com.android.launcher".equals(pkg) || TextUtils.equals(pckCustomPip, pkg)) {
														continue;
													}
													if (packageName2 == null || !packageName2.equals(pkg)) {
														mActivityManager.killBackgroundProcesses(pkg);
													}
												}
											}
										}
									}
								}
								final String im = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
								final String packageName3 = (im != null) ? ComponentName.unflattenFromString(im).getPackageName() : null;
								final List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
								if (pkgList != null) for (PackageInfo pkg : pkgList) {
									try {
										String packageName = pkg.packageName;
										if ((pkg.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
											if ("com.aispeech.aios".equals(packageName)
													|| "com.dofun.aios.voice".equals(packageName)
													|| "com.dofun.overseasvoice".equals(packageName)
													|| "com.tw.ac".equals(packageName)
													|| "com.tw.car".equals(packageName)
													|| "com.tw.canuart".equals(packageName)
													|| "com.aispeech.lyra.daemon".equals(packageName)
													|| "com.aispeech.lyra.view".equals(packageName)
													|| "com.dofun.bridge".equals(packageName)
													|| "com.percherry.roundadas".equals(packageName)
													|| "com.baony.tw360".equals(packageName)
													|| "cn.cardoor.zt360".equals(packageName)
													|| "com.megaview.avm".equals(packageName)
													|| "com.softwinner.dvr".equals(packageName)
													|| "com.atelectronic.atavm3d".equals(packageName)
													|| "com.tw.color".equals(packageName)
													|| "com.vn.zestech.mapviet.tracking".equals(packageName)
													|| "com.dogen.usbcameradogen".equals(packageName)
													|| packageName.startsWith("com.iflytek.inputmethod")
													|| packageName.startsWith("com.sohu.inputmethod")
													|| packageName.startsWith("com.tencent.qqpinyin")
													|| "com.chs.mt.hh_dbs460_carplay".equals(packageName)
													|| "com.chs.mt.hh_dbp810_carplay_usb".equals(packageName)
													|| "com.chs.mthh.hh_dbp810_carplay_usb1".equals(packageName)
													|| "com.example.ph360panramic".equals(packageName)
													|| "com.tw.caratinfo".equals(packageName)
													|| "com.tw.canuart_track".equals(packageName)
													|| "com.t3go.adriver".equals(packageName)
													//|| Settings.System.getString(getContentResolver(), "SYSTEM_WALLPAPER").equals(packageName)
													|| (homeInfo != null && homeInfo.packageName.equals(packageName))
													|| packageName.equals(packageName2)
													|| packageName.equals(pckCustomPip)
													|| (packageName3 != null && packageName3.equals(packageName))) {
												continue;
											}
										} else {
											//Log.d(TAG, "=killPackages=" + packageName);
											if ("android".equals(packageName) || "android.ext.services".equals(packageName)) {
												continue;
											} else if (!lowMem && packageName.startsWith("com.google.android.")) {
												if ("com.google.android.webview".equals(packageName)
														|| "com.google.android.gsf".equals(packageName)
														|| "com.google.android.gms".equals(packageName)) {
													continue;
												}
											} else if (packageName.startsWith("com.android.")) {
												if (!("com.android.smspush".equals(packageName)
														|| "com.android.email".equals(packageName)
														|| "com.android.exchange".equals(packageName)
														|| "com.android.mms".equals(packageName)
														|| "com.android.settings".equals(packageName)
														|| "com.android.chrome".equals(packageName)
														|| "com.android.browser".equals(packageName))) {
													continue;
												}
											} else if (packageName.startsWith("com.tw.")) {
												if ("com.tw.service".equals(packageName)
														|| "com.tw.bt".equals(packageName)
														|| "com.tw.color".equals(packageName)
														|| "com.tw.dsphelper".equals(packageName)
														|| "com.tw.cphelper".equals(packageName)
														|| "com.tw.overscan".equals(packageName)
														|| "com.tw.phfcam".equals(packageName)
														|| "com.tw.core".equals(packageName)
														|| "com.tw.caratinfo".equals(packageName)
														|| "com.tw.driving".equals(packageName)
												) {
													continue;
												}
											} else {
												if ("com.percherry.roundadas".equals(packageName)
														|| "com.baony.tw360".equals(packageName)
														|| "cn.cardoor.zt360".equals(packageName)
														|| "com.megaview.avm".equals(packageName)
														|| "com.softwinner.dvr".equals(packageName)
														|| "com.atelectronic.atavm3d".equals(packageName)
														|| "com.dofun.overseasvariety".equals(packageName)
														|| "com.dofun.variety".equals(packageName)
														|| "com.vn.zestech.mapviet.tracking".equals(packageName)
														|| "com.dogen.usbcameradogen".equals(packageName)
														|| "com.t3go.adriver".equals(packageName)
														|| packageName.startsWith("com.iflytek.inputmethod")
														|| packageName.startsWith("com.sohu.inputmethod")
														|| packageName.startsWith("com.tencent.qqpinyin")
												) {
													continue;
												}
											}

											if (TextUtils.equals(pckCustomPip, packageName)) {
												continue;
											}
										}
										if (packageName.equals("com.tw.service") || packageName.equals("com.rayan.rayanquickbase3") || packageName.equals("com.hooshafzar.launcher2") || packageName.equals("com.hooshafzar.uart") || packageName.equals("com.hooshafzar.fp") || packageName.equals("com.hooshafzar.shahinlockscreen"))
											continue;
										Timber.d("killPackages1=" + packageName);
										mActivityManager.forceStopPackage(packageName);
										if ("com.tw.radio".equals(packageName)) {
											if (mSource == 0x01)
												mTW.write(0x0301, (1 << 7) | (1 << 6), 0);
										}
									} catch (Exception e) {
										Timber.d("error:" + e);
									}
								}
								System.gc();
								if (SystemProperties.getInt("sys.drop_cache", 0) != 1) {
									SystemProperties.set("sys.drop_cache", "1");
								}
								ActivityManager.MemoryInfo mi1 = new ActivityManager.MemoryInfo();
								mActivityManager.getMemoryInfo(mi1);
								Timber.d("0x0201:" + String.format(Locale.US, getString(R.string.release) + " %dMB " + getString(R.string.memory), (mi1.availMem - mi0.availMem) / 1024 / 1024));
								ToastCustom.makeText(getApplicationContext(), String.format(Locale.US, getString(R.string.release) + " %dMB " + getString(R.string.memory), (mi1.availMem - mi0.availMem) / 1024 / 1024), ToastCustom.LENGTH_SHORT).show();
								break;
							}
							case 0x54:
								break;
							case 0x55: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x0d) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.usbipod", "com.tw.usbipod.USBiPodActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x56: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x06) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.fsync", "com.tw.fsync.FSyncMediaActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x57: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.android.settings", "com.android.settings.tw.activity.TouchActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								it.putExtra("calibration", 1);
//								startActivityAsUser(it, UserHandle.CURRENT);
								break;
							}
							case 0x58: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								Intent it = new Intent("android.settings.DATE_SETTINGS");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x59: { //rayan_settings

								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

                                /*if (mReverse != 0) {
                                    break;
                                }
                                Intent it = new Intent("android.settings.SETTINGS");
                                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(it);*/
								sendPannelKeyBroadcast("settings");
								break;
							}
							case 0x5a: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								int voiceMode = Settings.System.getInt(getContentResolver(), "SWC_VOICE_MODE", 0);
								if (voiceMode == 0) {
									if (msg.arg1 == 1) {
										speechShortPress();
									} else if (msg.arg1 == 2) {
										speechLongPress();
									}
								} else {
									if (msg.arg1 == 1) {
										speechLongPress();
									} else if (msg.arg1 == 2) {
										speechShortPress();
									}
								}
								break;
							}
							case 0x5b:
								mTW.write(REQUEST_DVD, 0x18);
								break;
							case 0x5c:
								mTW.write(REQUEST_DVD, 0x21);
								break;
							case 0x5d:
								mTW.write(REQUEST_DVD, 0x17);
								break;
							case 0x5e:
								mTW.write(REQUEST_DVD, 0x22);
								break;
							case 0x5f:
								mTW.write(REQUEST_DVD, 0x25);
								break;
							case 0x60:
								// ta
								break;
							case 0x61:
								// af
								break;
							case 0x62:
								// scan
								break;
							case 0x63:
								// c4l speed
								send360ViewMode("frontView");// front cam
								break;
							case 0x64:
								// c4l page_sw
								send360ViewMode("rearView");// rear cam
								break;
							case 0x65:
								// c4l page
								send360ViewMode("leftView");// left cam
								break;
							case 0x66: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if (isTvd360()) {
									send360ViewMode("rightView");// right cam
								} else {
									Intent it = new Intent();
									it.setClassName("com.tw.recorder", "com.tw.recorder.RecorderActivity");
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								}
								break;
							}
							case 0x67:
								// delete
								break;
							case 0x68: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.carsettings", "com.tw.carsettings.CarSettingsActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x69:
								// car info
								send360ViewMode("narrowView");// left right cam
								break;
							case 0x6a:
								// switch car
								break;
							case 0x6b:
								// switch phone
								break;
							case 0x6c:
								setBL("bl_on");
								break;
							case 0x6d:
								setBL("bl_dim");
								break;
							case 0x6e:
								setBL("bl_off");
								break;
							case 0x6f:
								// auxin
								break;
							case 0x70: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if ((mActivity & 0x8f) == 0x0d) {
									break;
								}
								Intent it = new Intent();
								it.setClassName("com.tw.m3cd", "com.tw.m3cd.M3CDActivity");
								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
								startActivity(it);
								break;
							}
							case 0x71: {
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}
								if (isTvd360()) {
									send360ViewMode("allView");// allview 3D
								} else {
									Intent it = new Intent();
									it.setClassName("com.tw.fcam", "com.tw.fcam.FCamActivity");
									it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
									startActivity(it);
								}
								break;
							}
							case 0x72: { //rayan_lockscreen dvr

								playBeep();
								if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
									break;
								}

//								Intent it = new Intent();
//								it.setClassName("com.hooshafzar.shahinlockscreen", "com.hooshafzar.shahinlockscreen.MainActivity");
//								it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//								try {
//									startActivity(it);
//								} catch (Exception e) {
//									throw new RuntimeException(e);
//								}

								sendLockScreenBroadcast();


								break;
							}
							case 0x73:
								if (new File("/mnt/sdcard").canRead())
									sendMedia(Intent.ACTION_MEDIA_UNMOUNTED, "file:///mnt/sdcard");
								if (new File("/mnt/sdcard").canRead())
									sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///mnt/sdcard");
								break;
						/*
					case 0x74:
						if(mReverse != 0) {
							break;
						}
						if((mActivity & 0x8f) == 0x08) {
							break;
						}
						Intent it = new Intent();
						it.setClassName("com.tw.bt", "com.tw.bt.ATBluetoothActivity");
						it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
						startActivity(it);*/
						}
						break;
					}
					case 0x0203: {

//                        mLevel = msg.arg1 & 0x7fffffff;
//                        mVolumePanel.mMute = (msg.arg1 & 0x80000000) == 0x80000000;
//                        mMax = msg.arg2 & 0x7fffffff;
//                        boolean hide = (msg.arg2 & 0x80000000) == 0x80000000;
//                        if (!hide || mVolumePanel.isViewShow) {
//                            if (mVolumePanel.mMute) {
//                                postAirChanged(0x0501, 0, 0, null);
//                                mVolumePanel.postVolumeChanged(0, mMax);
//                            } else {
//                                if (mSource == 0) {
//                                    postAirChanged(0x0501, 0, 0, null);
//                                    mVolumePanel.postVolumeChanged(mLevel | 0x80000000, mMax);
//                                } else {
//                                    postAirChanged(0x0501, 0, 0, null);
//                                    mVolumePanel.postVolumeChanged(mLevel, mMax);
//                                }
//                            }
//                        }
//                        break;
//						Log.i("volume=volume=volume","msg.what = "+msg.what+" - "+"msg.arg1 = "+msg.arg1+" - "+"msg.arg2 = "+msg.arg2+" - "+"mLevel = "+mLevel
//								);


						//mLevel = msg.arg1 & 0x7fffffff;//rayan
						mLevel = msg.arg1 & 0x7fffffff;
						mLevel = Math.round((float)mLevel*normalizeVolumeRatio);


						boolean mute = (msg.arg1 & 0x80000000) == 0x80000000;

						Timber.i("mLevel = " + mLevel+" - msg.arg1 = "+msg.arg1+"msg.arg2 = "+msg.arg2+" - mute = "+mute);

//						mMax = msg.arg2 & 0x7fffffff;//rayan
						//rayan_volume
//						mMax = 40 ;
						mMax = TWApp.volumeMax ;

						boolean hide = (msg.arg2 & 0x80000000) == 0x80000000;
						Timber.i("hide : "+hide);
						Timber.i("msg.arg2 = "+msg.arg2);

						// Never show volume dialog while Reverse is active (including during calls)
						if (!hide && (mPasswordPage == 0) && (mLockScreen == 0) && (mReverse == 0)) {
							if (!hideVolume) {
								playBeep();
								if (mute) {
									postAirChanged(0x0501, 0, 0, null);
									mVolumePanel.postVolumeChanged(0, mMax);
									sendVolumeLevelBroadcast(0, true);//rayan_send volume
								} else {
									if (mSource == 0) {
										postAirChanged(0x0501, 0, 0, null);
										mVolumePanel.postVolumeChanged(mLevel | 0x80000000, mMax);
										sendVolumeLevelBroadcast(mLevel, true);//rayan_send volume
									} else {
										postAirChanged(0x0501, 0, 0, null);
										mVolumePanel.postVolumeChanged(mLevel, mMax);
										sendVolumeLevelBroadcast(mLevel, true);//rayan_send volume
									}
								}
							}
						}else if(hide){
							mVolumePanel.setmLevel(mLevel);
						}

						break;
					}
					case 0x0404:
						if (mRdsFlag != msg.arg1) {
							mRdsFlag = msg.arg1;
							if ((mRdsFlag & 0x22) == 0x22) {//TA set and flag both 1
								showTaTpSt((mRdsFlag & 0x22) == 0x22);
							} else {
								mHandler.sendEmptyMessageDelayed(TA_EVENT, 500);
							}
						}
						break;
					case REVERSE_CHECK:
						mTW.write(0x9e10, 1);
						mHandler.sendEmptyMessageDelayed(REVERSE_CHECK, 500);
						break;
					case MM_ID:
						switch (mModeMediaId[mModeMedia]) {
							case R.string.music:
								mTW.write(0x8201, 0x01, 0x29);
								break;
							case R.string.video:
								mTW.write(0x8201, 0x01, 0x2c);
								break;
							case R.string.photo:
								mTW.write(0x8201, 0x01, 0x2d);
								break;
						}
						break;
					case BV_HIDE:
						mButtonView.hide();
						break;
					case 0x0501: {
						byte[] obj = (byte[]) msg.obj;
						//kaicer add for orgcar touch 20220526
						if (msg.arg1 == 0x77) {
							int touchlen = msg.arg2;
							if (touchlen == 5) {
								int touchtype = obj[0];
								int touchx = ((obj[1] & 0xff) << 8) | (obj[2] & 0xff);
								int touchy = ((obj[3] & 0xff) << 8) | (obj[4] & 0xff);
								if (touchtype == 0)
									InteractionController.touchDown(touchx, touchy);
								else if (touchtype == 1)
									InteractionController.touchMove(touchx, touchy);
								else if (touchtype == 2)
									InteractionController.touchUp(touchx, touchy);
								break;
							}
						}
						if (TWTW.mModel == 0xf4 && TWTW.mCType == 1) {
							switch (msg.arg2) {
								case 0x28:
									mDoorView.setDoor4(obj[0] & 0xff);
									break;
							}
						} else if (TWTW.mModel == 0xf1 && TWTW.mCType == 1) {
							switch (msg.arg2) {
								case 0x10:
								case 0x13:
									postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
									break;
							}
						} else if (TWTW.mCType == 2) {
							if (TWTW.mModel == 0x43) {
								switch (msg.arg1) {
									case 0x03:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
								}
							} else if (TWTW.mModel == 0x95) {
								switch (msg.arg1) {
									case 0x14:
										mDoorView.setDoor1(obj[0] & 0xf8);
										break;
								}
							} else if (TWTW.mModel == 0x97) {
								switch (msg.arg2) {
									case 0xd0:
										mDoorView.setDoor3(obj[0] & 0x1f);
										break;
								}
							} else if (TWTW.mModel == 0xb5) {
								switch (msg.arg1) {
									case 0x08:
										mDoorView.setDoor1(obj[0] & 0xf8);
										break;
								}
							} else if (TWTW.mModel != -1) {
								switch (msg.arg1) {
									case 0x36: {
										int t = obj[0] & 0x7f;
										if ((obj[0] & 0x80) == 0x80) {
											t = -t;
										}
//										mAirPanel.setExtTemperature(t);
										break;
									}
									case 0x38:
										mDoorView.setDoor1(obj[0] & 0xf8);
										break;
									case 0x41:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
								}
							}
						} else {
							if ((TWTW.mModel == 0x21) || (TWTW.mModel == 0x22) || (TWTW.mModel == 0x23) || (TWTW.mModel == 0x26) || (TWTW.mModel == 0x27)) {
								switch (msg.arg1) {
									case 0x21:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
									case 0x24:
										mDoorView.setDoor2(obj[0] & 0xf8);
										break;
									case 0x22:
									case 0x23:
										if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) || mFRadarView.getShow()) {
											switch (msg.arg1) {
												case 0x22:
													mFRadarView.setRRadar(obj[0], obj[1], obj[2], obj[3]);
													break;
												case 0x23:
													mFRadarView.setFRadar(obj[0], obj[1], obj[2], obj[3]);
													break;
											}
											if (obj[0] != 0 || obj[1] != 0 || obj[2] != 0 || obj[3] != 0)
												mHandler.sendEmptyMessageDelayed(FRV_SHOW, mFRadarView.getShow() ? 0 : 1000);
										}
										break;
								}
							} else if (TWTW.mModel == 0x30) {
								switch (msg.arg1) {
									case 0x24:
										mDoorView.setDoor2(obj[0] & 0xf8);
										break;
									case 0x28:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
								}
							} else if (TWTW.mModel == 0x31) {
								switch (msg.arg1) {
									case 0x32:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
								}
							} else if ((TWTW.mModel == 0x80) || (TWTW.mModel == 0x82) || (TWTW.mModel == 0x83) || (TWTW.mModel == 0x86) || (TWTW.mModel == 0x89)) {
								switch (msg.arg1) {
									case 0x03:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
								}
							} else if (TWTW.mModel == 0x96 || TWTW.mModel == 0x99) {
								switch (msg.arg1) {
									case 0x38:
										mDoorView.setDoor1(obj[0] & 0xf8);
										break;
								}
							} else if (TWTW.mModel != -1) {
								switch (msg.arg1) {
									case 0x21:
										postAirChanged(0x0501, msg.arg1, msg.arg2, obj);
										break;
									case 0x22:
									case 0x23:
										if (isTvd360()) break;//360
										if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) || mFRadarView.getShow()) {
											switch (msg.arg1) {
												case 0x22:
													if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
														if (mparkingAssist == 1)
															mFRadarView.setRRadar(toV11(obj[0] & 0xff), toV11(obj[1] & 0xff), toV11(obj[2] & 0xff), toV11(obj[3] & 0xff));
													} else {
														mFRadarView.setRRadar(obj[0], obj[1], obj[2], obj[3]);
													}
													break;
												case 0x23:
													if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
														if (mparkingAssist == 1)
															mFRadarView.setFRadar(toV11(obj[0] & 0xff), toV11(obj[1] & 0xff), toV11(obj[2] & 0xff), toV11(obj[3] & 0xff));
													} else {
														mFRadarView.setFRadar(obj[0], obj[1], obj[2], obj[3]);
													}
													break;
											}
											if ((TWTW.mModel & 0xf0) == 0x10) {
												if (mRadarVoice == -1) {
													mTW.ssWrite(0x90, 0x25);
												} else {
													mFRadarView.setVoice(mRadarVoice);
												}
											}
											if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
												if (toV11(obj[0] & 0xff) != 0 || toV11(obj[1] & 0xff) != 0 || toV11(obj[2] & 0xff) != 0 || toV11(obj[3] & 0xff) != 0)
													mHandler.sendEmptyMessageDelayed(FRV_SHOW, mFRadarView.getShow() ? 0 : 1000);
											} else {
												if (obj[0] != 0 || obj[1] != 0 || obj[2] != 0 || obj[3] != 0)
													mHandler.sendEmptyMessageDelayed(FRV_SHOW, mFRadarView.getShow() ? 0 : 1000);
											}
										}
										break;
									case 0x24:
										if (TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
											mDoorView.setDoor3(obj[1] & 0x3f);
										} else if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
											if ((obj[0] & (1 << 0)) == (1 << 0)) {
												mDoorView.setDoor2(obj[0] & 0xfc);
											} else {
												mDoorView.setDoor2(0);
											}
										} else {
											mDoorView.setDoor2(obj[0] & 0xf8);
										}
										break;
									case 0x25:
										if (isTvd360()) break;//360
										if ((TWTW.mModel & 0xf0) == 0x10) {
											mparkingAssist = ((obj[0] & 0x02) != 0x0) ? 1 : 0;
											mRadarVoice = ((obj[0] & 0x01) == 0x01) ? 1 : 0;
											mFRadarView.setVoice(mRadarVoice);
										}
										break;
									case 0x27:
										if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
											short t = (short) ((obj[1] & 0xff) | (obj[2] << 8));
//											mAirPanel.setExtTemperature(t / 10);
										}
										break;
									case 0x41:
										if (TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
											switch (obj[0]) {
												case 0x01:
													mDoorView.setDoor3(obj[1] & 0x1f);
													break;
											}
										}
										break;
								}
							}
						}
						break;
					}
					case 0x0505:
						mDoorView.setDoor2(((byte[]) msg.obj)[0] & 0xf8);
						break;
					case 0x0507: {
						byte[] obj = (byte[]) msg.obj;
						if (isTvd360()) break;//360
						if ((mReverse == 0 || mPasswordPage == 0 || mLockScreen == 0) || mFRadarView.getShow()) {
							if (mReverse == 1) {
								mHandler.sendEmptyMessage(FRV_HIDE);
								break;
							}
							if (!(isEffective(new int[]{obj[0] & 0xff, obj[1] & 0xff, obj[2] & 0xff, obj[3] & 0xff}, new int[]{obj[5] & 0xff, obj[6] & 0xff, obj[7] & 0xff, obj[8] & 0xff}, obj[4] & 0xff, obj[9] & 0xff))) {
								if (isInvalid) {
									isInvalid = false;
								} else {
									break;
								}
							} else {
								isInvalid = true;
							}
							mFRadarView.setVoiceVisibility(View.INVISIBLE);
							mFRadarView.setRRadar(toV(obj[0], obj[4]), toV(obj[1], obj[4]), toV(obj[2], obj[4]), toV(obj[3], obj[4]));
							int l = toV(obj[5], obj[9]);
							int cl = toV(obj[6], obj[9]);
							int cr = toV(obj[7], obj[9]);
							int r = toV(obj[8], obj[9]);
							mFRadarView.setFRadar(l, cl, cr, r);
							if (l != 0 || cl != 0 || cr != 0 || r != 0)
								mHandler.sendEmptyMessageDelayed(FRV_SHOW, mFRadarView.getShow() ? 0 : 1000);
						}
						break;
					}
					case 0x0508:
//						mAirPanel.setExtTemperature(((byte[]) msg.obj)[1]);
						break;
					case 0x0509:
						postAirChanged(0x0509, msg.arg1, msg.arg2, (byte[]) msg.obj);
						break;
					case FRV_HIDE:
						if (isTvd360()) break;//360
						mHandler.removeMessages(FRV_SHOW);
						mFRadarView.hide();
						break;
					case FRV_SHOW:
						if (isTvd360()) break;//360
						mFRadarView.show();
						mHandler.removeMessages(FRV_HIDE);
						mHandler.sendEmptyMessageDelayed(FRV_HIDE, 1000);
						break;
					case MODE_ID:
						switch (mModeId[mMode]) {
							case R.string.radio:
								mTW.write(0x8201, 0x01, 0x21);
								break;
							case R.string.navi:
								mTW.write(0x8201, 0x01, 0x20);
								break;
							case R.string.music:
								mTW.write(0x8201, 0x01, 0x29);
								break;
							case R.string.video:
								mTW.write(0x8201, 0x01, 0x2c);
								break;
							case R.string.bt:
							case R.string.bt_music:
								mTW.write(0x8201, 0x01, 0x2f);
								break;
							case R.string.tv:
								mTW.write(0x8201, 0x01, 0x27);
								break;
							case R.string.aux:
								mTW.write(0x8201, 0x01, 0x28);
								break;
							case R.string.ipod:
								mTW.write(0x8201, 0x01, 0x23);
								break;
							case R.string.disc:
								mTW.write(0x8201, 0x01, 0x24);
								break;
							case R.string.photo:
								mTW.write(0x8201, 0x01, 0x2d);
								break;
						}
						break;
					case DOOR_HIDE:
						mDoorView.hide();
						break;
					case START_QZSCONNECT:
						startServiceAPK("com.tw.caratinfo", "com.tw.caratinfo.ATInfoService");
						break;
					case START_QZSCONNECT2:
						DvrConnect();
						break;
				}
			} catch (Exception e) {
				Timber.e(e, "what=" + msg.what + "arg1=" + msg.arg1 + "arg2=" + msg.arg2);
			}
		}
	};



	private final BroadcastReceiver mTimeReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			if (intent.getAction().equals(Intent.ACTION_TIME_TICK) || intent.getAction().equals(Intent.ACTION_TIME_CHANGED) || intent.getAction().equals(Intent.ACTION_TIMEZONE_CHANGED)) {
				if (mTimeClick++ != 0) {
					Timber.e("BUGBUG mTimeClick=" + mTimeClick);
				}
				Calendar c = Calendar.getInstance();
				int h = c.get(Calendar.HOUR_OF_DAY);
				int m = c.get(Calendar.MINUTE);
				int s = c.get(Calendar.SECOND);
				boolean is24Hour = DateFormat.is24HourFormat(context);
				int y = c.get(Calendar.YEAR) - 2000;
				int mon = c.get(Calendar.MONTH);
				int d = c.get(Calendar.DAY_OF_MONTH);
				mTW.write(0x0107, (is24Hour ? 0 : 1) | (h << 8) | (m << 16) | (s << 24), y | (mon << 8) | (d << 16));
				//changeUiMode();
			}
		}
	};

	private int toV(int v, int m) {
		return v < m ? v * 11 / m + 1 : 0;
	}
	private final Thread setNaviNameThread = new Thread() {

        @Override
        public void run() {
            try {
                BufferedWriter bw = null;
                try {
                    bw = new BufferedWriter(new FileWriter("/data/tw/navi_name"));
                    bw.write(naviPackName);
                    bw.write('\n');
					bw.write(naviName);
                    bw.write('\n');
                    bw.flush();
                } catch (Exception e) {
                    new File("/data/tw/navi_name").delete();
                } finally {
					if (bw != null) {
                        bw.close();
                        bw = null;
                    }
                }
                FileUtils.setPermissions("/data/tw/navi_name", 0666, -1, -1);
            } catch (Exception e) {
            }
        }
    };
	private final String[] mCarServicepackage = {
			"com.tw.ac",
			"com.tw.carsettings",
			"com.tw.fsync",
			"com.tw.m3cd",
			"com.tw.onstar",
			"com.tw.originalcar",
			"com.tw.rtpms",
			"com.tw.canuart_track",
			"com.tw.carapps",
			"com.tw.car",
			"com.tw.carinfoservice"
	};
	private final String[] mCarService = {
			"com.tw.ac.AirService",
			"com.tw.carsettings.CarSettingService",
			"com.tw.fsync.FSyncService",
			"com.tw.m3cd.M3CDService",
			"com.tw.onstar.OnStarService",
			"com.tw.originalcar.service.OriginalCarService",
			"com.tw.rtpms.TPMSService",
			"com.tw.canuart_track.Canuat_TrackService",
			"com.tw.carapps.CarService",
			"com.tw.car.CarService",
			"com.tw.carinfoservice.CarService"
	};
	private final BroadcastReceiver mEasyconnReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			if (EASYCONN_BROADCAST.equals(intent.getAction())) {
				String status = intent.getStringExtra("bluetoothName");
				if (!TextUtils.isEmpty(status)) {
					mTW.write(0x0301, (1 << 7) | (1 << 6), 0X08);
				}
			}
		}
	};

	private void toRecorder(boolean is) {
		if (!isCursorknob()) toMCU("com.tw.recorder_c502", is);
	}
	private boolean beepIsAllowed = true;

	private static int checkAndroidVersion() {
		StringBuilder sb = new StringBuilder();
		String sdstate = Environment.getExternalStorageState();
		if ((sdstate != null) && sdstate.equals(Environment.MEDIA_MOUNTED)) {
			try {
				FileInputStream input;
				input = new FileInputStream("/sdcard/.VersionSettings");
				BufferedReader br = new BufferedReader(new InputStreamReader(
						input, StandardCharsets.UTF_8));
				String line = null;
				while (null != (line = br.readLine())) {
					sb.append(line);
				}
				input.close();
				br.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		if (!TextUtils.isEmpty(sb.toString())) {

			String[] strings = sb.toString().split("\\+");
			for (int i = 0; i < strings.length; i++) {
				String[] tempStrings = strings[i].split("\\=");
				if (tempStrings.length == 2) {
					mHashMap.put(tempStrings[0], tempStrings[1]);
				} else if (tempStrings.length == 1) {
					mHashMap.put(tempStrings[0], " ");
				}
			}
			if (mHashMap.get("PLATFORMDISPLAYSETTINGS") != null)
				return Integer.valueOf(mHashMap.get("PLATFORMDISPLAYSETTINGS"));
			else
				return 0;
		} else {
			return 0;
		}
	}

//	public static String getTopApplication(Context context) {
//		String packageName = "";
//		ActivityManager manager = ((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE));
//        List<ActivityManager.RunningAppProcessInfo> pis = manager.getRunningAppProcesses();
//        ActivityManager.RunningAppProcessInfo topAppProcess = pis.get(0);
//		Log.i("getTopApplication", "getTopApplication :" + topAppProcess.processName);
//
//        if (topAppProcess != null && topAppProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
//            packageName = topAppProcess.processName;
//			Log.i("getTopApplication", "packageName :" + packageName);
//        }
//        return packageName;
//
//	}

	public static int getClientID() {
		if (mTW != null) return mTW.write(0xfff1);
		return 0;
	}

	public static String getSystemVersion() {
		String systemVersion = "";
		try {
			String v1 = SystemProperties.get("ro.tw.version");
			if (v1 != null && v1.length() > 0) {
				systemVersion = v1;
			}
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader("/system/etc/version"));
				String v2 = br.readLine();
				if (v2 != null && v2.length() > 0) {
					systemVersion = v2;
				}
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {
		}
		if (TextUtils.isEmpty(systemVersion)) {
			return systemVersion;
		}
		int index = systemVersion.lastIndexOf("_") + 1;
		systemVersion = systemVersion.substring(index);
		return systemVersion;
	}

	public static void powerOffDevice(Context context) {
		PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
		if (powerManager != null) {
			try {
				powerManager.shutdown(true, null, false); // Pass null to initiate a reboot without specifying a reason
			} catch (Exception e) {
				Timber.e(e, "Failed to power off device");
			}
		} else {
			Timber.e("Failed to get PowerManager instance");
		}
	}

	private void DvrGetProductInfo(int type, int link, int interval) {
		DvrSendStr("<?xml version=\"1.0\" encoding=\"UTF-8\"?><message><head><version>1.1.1.1</version><id>1015</id></head><body><type>" + type + "</type><link>" + link + "</link><interval>" + interval + "</interval></body></message>");
	}

	//kaicer add 20190528
	private boolean ShortCutKeyCheck(int keytype, int keycode) {
		if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) return false;
		if (mCall != 0) return false;
		int shortcutkey = Settings.System.getInt(getContentResolver(), "SYSTEM_SHORTCUT360", 0);
		if (shortcutkey == 0) return false;

		if (((shortcutkey == 1) && (keycode == 0x25))//mode
				|| ((shortcutkey == 2) && (keycode == 0x18))//bt call
				|| ((shortcutkey == 3) && (keycode == 0x15))//prev
				|| ((shortcutkey == 4) && (keycode == 0x13))//next
				|| ((shortcutkey == 5) && (keycode == 0x14))//pp
		) {
			return startChange360(1, keytype);
		}

		return false;
	}

	private void lnFile(String ln) {
		mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
		mTW.write(0x9f1a, 1, 0, "mkdir -p /system/priv-app/" + ln);
		mTW.write(0x9f1a, 1, 0, "chown root.root /system/priv-app/" + ln);
		mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/" + ln);
		mTW.write(0x9f1a, 1, 0, "ln /system/etc/apk/" + ln + ".apk /system/priv-app/" + ln + "/" + ln + ".apk");
		mTW.write(0x9f1a, 1, 0, "chown root.root /system/priv-app/" + ln + "/" + ln + ".apk");
		mTW.write(0x9f1a, 1, 0, "chmod 644 /system/priv-app/" + ln + "/" + ln + ".apk");
		mTW.write(0x9f1a, 3, 0, "mount -o ro,remount /");
	}

	private boolean isEffective(int[] arg1, int[] arg2, int arg1max, int arg2max) {
		boolean flag1 = false;
		boolean flag2 = false;
		if (arg1 != null) for (int arg : arg1) {
			if (arg > arg1max) {
				flag1 = false;
			} else {
				flag1 = true;
				break;
			}
		}
		if (arg2 != null) for (int arg : arg2) {
			if (arg > arg2max) {
				flag2 = false;
			} else {
				flag2 = true;
				break;
			}
		}
		return (flag2 | flag1);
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

	private void toAir(boolean is) {
		// toMCU("com.tw.ac_c8e8.apk", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.ac");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.ac");
		}
	}

	private void toColor(boolean is) {
		// toMCU("com.tw.color_8f2a", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.color");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.color");
		}
	}

	private void toDVD(boolean is) {
		// toMCU("com.tw.dvd_8f6e", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.dvd");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.dvd");
		}
	}

	private void toiPod(boolean is) {
		//toMCU("com.tw.ipod_e734", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.ipod");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.ipod");
		}
	}

	private void toTV(boolean is) {
		// toMCU("com.tw.tv_f39c", is);
		Timber.i("toTV(" + is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.tv");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.tv");
		}
	}

	private void toAUX(boolean is) {
		Timber.i("toAUX(" + is);
		// toMCU("com.tw.auxin_bf95", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.auxin");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.auxin");
		}
	}

	private void toRadio(boolean is) {
		// toMCU("com.tw.radio_78cc", is);
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.tw.radio");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.tw.radio");
		}
	}

	public VolumePanel mVolumePanel;
	//	private AirPanel mAirPanel;
	private FRadarView mFRadarView;
	private ButtonView mButtonView;
	private DoorView mDoorView;
	private TAView mTAVIEW;

	private void toPlay(boolean is) {
		if (is) {
			mTW.write(0x9f1a, 1, 0, "pm unhide com.android.vending");
		} else {
			mTW.write(0x9f1a, 1, 0, "pm hide com.android.vending");
		}
	}

	private void toMCU(String ln, boolean is) {
		if (is) {
			tolnFile(ln);
		} else {
			tormFile(ln);
		}
	}

	private void tolnFile(String ln) {
		if (!(new File("/system/priv-app/" + ln + "/" + ln + ".apk")).canRead()) {
			if ((new File("/system/etc/apk/" + ln + ".apk")).canRead()) {
				lnFile(ln);
			}
		}
	}

	@Override
	public IBinder onBind(Intent arg0) {
		return null;
	}

	private ActivityManager mActivityManager = null;
	private AudioManager mAudioManager = null;

	private OnAudioFocusChangeListener mAFChangeListener = null;
	private int mAFChange = 0;

	private int mMediaScanCount = 0;
	private volatile Looper mServiceLooper;
	private volatile ServiceHandler mServiceHandler;


	private final BroadcastReceiver mMediaReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			Message msg = mServiceHandler.obtainMessage();
			msg.obj = intent;
			mServiceHandler.sendMessage(msg);
		}
	};

	private void sendMedia(String action, String path) {
		Intent it = new Intent(action);
		it.setData(Uri.parse(path));
		Message msg = mServiceHandler.obtainMessage();
		msg.obj = it;
		mServiceHandler.sendMessage(msg);
	}

	private static final String DISABLE_AUTO_UPDATE_FILE_NAME = "/t5q-e1a1-x";//如果存在,不执行自动升级
	private static final String DISABLE_AUTO_IMPORT_FILE_NAME = "/t5q-e1a1-y";//如果存在,不执行自动导入
	private static final String AUTO_REBOOT_BY_UPDATE_BOOT = "/t5q-e1a1-z";//如果存在,需要先删除这个文件再重启
	private static final int AUTO_COPY_FILE = 1;
	private static final int AUTO_UPDATE_SYSTEM = 2;
	private static final int COPY_FILE_AND_UPDATE_SYSTEM = 3;
	private static final int AUTO_IMPORT_CFG = 4;
	private static final int AUTO_REBOOT_DELAY = 5;

	private void tormFile(String ln) {
		if ((new File("/system/priv-app/" + ln + "/" + ln + ".apk")).canRead()) {
			rmFile(ln);
		}
	}

	private void rmFile(String ln) {
		mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
		if ((new File("/system/etc/apk/" + ln + ".apk")).exists()) {
			mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/" + ln);
		} else {
			mTW.write(0x9f1a, 1, 0, "mv /system/priv-app/" + ln + "/" + ln + ".apk /system/etc/apk/" + ln + ".apk");
			mTW.write(0x9f1a, 1, 0, "rm -r /system/priv-app/" + ln);
			mTW.write(0x9f1a, 1, 0, "chown root.root /system/etc/apk/" + ln + ".apk");
			mTW.write(0x9f1a, 1, 0, "chmod 644 /system/etc/apk/" + ln + ".apk");
		}
		mTW.write(0x9f1a, 3, 0, "mount -o ro,remount /");
	}

	private void toBC6(boolean is) {
		if (is) {
			tolnBC6File();
		} else {
			tormBC6File();
		}
	}

	private void tolnBC6File() {
		if (!(new File("/system/bin/gocsdk")).canRead()) {
			mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
			if ((mConfig & 0x04) == 0x00) {
				mTW.write(0x9f1a, 1, 0, "ln /system/etc/goc/gocsdk6 /system/bin/gocsdk");
			} else {
				mTW.write(0x9f1a, 1, 0, "ln /system/etc/goc/gocsdk8 /system/bin/gocsdk");
			}
			mTW.write(0x9f1a, 1, 0, "chown root.root /system/bin/gocsdk");
			mTW.write(0x9f1a, 1, 0, "chmod 755 /system/bin/gocsdk");
			mTW.write(0x9f1a, 3, 0, "mount -o ro,remount /");
		}
	}

	private int mTimeClick = 0;
	private UiModeManager mUiModeManager;

	private void tormBC6File() {
		if ((new File("/system/bin/gocsdk")).canRead()) {
			mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
			mTW.write(0x9f1a, 1, 0, "rm /system/bin/gocsdk");
			mTW.write(0x9f1a, 3, 0, "mount -o ro,remount /");
		}
	}

	private static final String YZS_MUTE = "com.unisound.unicar.action.mute";
	private static final String YZS_UNMUTE = "com.unisound.unicar.action.unmute";
	private static final String YZS_PAUSE = "com.unisound.unicar.action.pause";
	private static final String YZS_PLAY = "com.unisound.unicar.action.play";
	private static final String YZS_CLOSE = "com.unisound.unicar.app.action.close";
	private static final String YZS_ACTION = "com.unisound.unicar.broadcast.action";
	private static final String YZS_GET_MUTE = "com.unisound.intent.action.GET_MUTE";
	private static final String YZS_GET_POWER = "com.unisound.intent.action.GET_POWER";
	private static final String YZS_DO_SLEEP = "com.unisound.intent.action.DO_SLEEP";
	private static final String YZS_DO_WAKEUP = "com.unisound.intent.action.DO_WAKEUP";
	private static final String YZS_DO_SHUTDOWN = "com.unisound.intent.action.DO_SHUTDOWN";
	private static final String YZS_ACC_OFF = "com.unisound.intent.action.ACC_OFF";
	private static final String YZS_ACC_ON = "com.unisound.intent.action.ACC_ON";
	private static final String YZS_NET_MSG = "com.unisound.intent.action.NET_MSG";
	private static final String YZS_NET_WK = "com.unisound.intent.action.NET_WK";
	private static final String YZS_CHECK_BTSTATUS = "com.unisound.intent.action.CHECK_BTSTATUS";
	private static final String YZS_USB_TETHER = "com.unisound.intent.action.USB_TETHER";
	private static final String YZS_KILL_ALLROUND = "com.unisound.unicar.kill.allround";
	private static final String YZS_ZJ_CARPLAY = "com.zjinnova.zlink";
	private static final String YZS_SD_CARPLAY = "com.suding.speedplay";
	private static final String YZS_UPDATE_ACTION = "com.unisound.unicar.update.action";

	private boolean isSpeechMute = false;

	private void setBL(String bl) {
		PowerManager.WakeLock wl = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, bl);
		wl.acquire();
		wl.release();
	}

	private void sleep(int source, boolean poweroff) {
		switch (source) {
			case 0x02:
				if (mSR == 0) {
					mTW.write(REQUEST_DVD, 0x81);
				}
				mTW.write(REQUEST_DVD, 0x3d);
				break;
			case 0x03:
				mTW.write(0x9e03, 2);
				mTW.write(0x9e03, 6);
				break;
			case 0x08:
				mTW.write(0x9e08, 2);
				mTW.write(0x9e08, 6);
				break;
			case 0x09:
				mTW.write(0x9e09, 2);
				mTW.write(0x9e09, 6);
				break;
		}
		if (!poweroff)
			mTW.write(REQUEST_BT, 2, 0);
		mTW.write(REQUEST_BT, 0);
		generateTextViews("sleep method called source " + source + " power " + poweroff);

//		startTime = System.currentTimeMillis();
		sendBroadcast(new Intent(YZS_ACC_OFF));
		SHOW_BOOT_ANIMATION = false;
		Timber.i("YZS_ACC_OFF");
		Timber.i("Top app : " + getTopApplication(this));


//		showLogoService();

		//sendBroadcastAsUser(new Intent(YZS_ACC_OFF), UserHandle.ALL);
		isStartPengHuiapk = true;
		isStartPengHuiapk2 = true;

		mTW.write(0x9e00, 0x80 | source);
		///*
		if ((getSystemVersion().equals("VGVU70") && (mSR != 0) && !poweroff)
				|| ((mSR == 0) && poweroff)
		) {
			try {
				Intent it = new Intent(TWService.this, SRActivity.class);
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		}//*/
		/**********added by ph for carplay && AA ***************/
		Intent intent = new Intent("com.zjinnova.zlink");
		intent.putExtra("command", "ACTION_EXIT");
		sendBroadcast(intent);
		Timber.d("Z-LINK ACTION_EXIT");

		changeSenderAcc(0);
		usbBroadcastIsAllowed = false;
	}

	private void resume(int source, boolean poweroff) {
		if (mSR != 0) {
			return;
		}

//		Toast.makeText(this,"mSR : "+mSR+"sleep source : "+source+" - poweroff : "+poweroff+" - sleepMode : "+sleepMode,Toast.LENGTH_LONG).show();
//		Log.i("android_resume","sleep source : "+source);

		/**********added by ph for carplay && AA ***************/
		Intent intent = new Intent("com.zjinnova.zlink");
		intent.putExtra("command", "ACTION_ENTER");
		sendBroadcast(intent);
		Timber.d("Z-LINK ACTION_ENTER");
		mTW.write(REQUEST_BT, 1);


		sendBroadcast(new Intent(YZS_ACC_ON));
		Timber.i("YZS_ACC_ON");


		//sendBroadcastAsUser(new Intent(YZS_ACC_ON), UserHandle.ALL);
		try {
			startServiceAPK("com.dofun.carsetting", "com.dofun.carsetting.config.ConfigService");
			delayedStartArcService();
			/**txz service*/
			Intent txzit = new Intent("com.txznet.smartadapter.service.TXZService");
			txzit.setPackage("com.txznet.smartadapter");
			startService(txzit);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		changeSenderAcc(1);

		if (mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) {
			return;
		}
		oem = mTW.write(0xfff1);
		if (oem == 0x0023) {
//    		mHandler.removeMessages(START_PENGHUIAPK);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 500);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 800);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 1300);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 8000);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 10*1000);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK, 30*1000);
//    		mHandler.removeMessages(START_PENGHUIAPK2);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 500);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 800);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 1300);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 8000);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 10*1000);
//    		mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2, 30*1000);
			mHandler.removeMessages(START_PENGHUIAPK2_1);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 500);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 800);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 1300);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 8000);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 10 * 1000);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK2_1, 30 * 1000);
			mHandler.removeMessages(START_PENGHUIAPK3);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 500);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 800);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 1300);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 8000);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 10 * 1000);
			mHandler.sendEmptyMessageDelayed(START_PENGHUIAPK3, 30 * 1000);
		}
		if (mStartTA == 3) {
			mHandler.sendEmptyMessageDelayed(START_TA, 1000);
		} else if ((isStart360 && (mSource > 0))
				|| (!isTvd360())//not 360
				|| (isnotAutostart360())//360 not auto start
		) {


//			runByPackage(packageName);

//			switch(source) { //temp temp
//				case 0x00:
//					if(mStartTA == 1) {
//						mHandler.sendEmptyMessageDelayed(START_TA, 1000);
//					}
//					break;
//				case 0x01:
//					mTW.write(0x8201, 0x01, 0x21);//radio
//					break;
//				case 0x02:
//					mTW.write(0x8201, 0x01, 0x24);//dvd
//					break;
//				case 0x03:
//					if(mMediaScanCount > 0) {
//						if(poweroff)
//							mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x29), 1000);
//						else
//							mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x29), 2000);
//					}
//					break;
//				case 0x0a:
//				case 0x04:
//					mTW.write(0x8201, 0x01, 0x23);//ipod
//					break;
//				case 0x05:
//					mTW.write(0x8201, 0x01, 0x27);//tv
//					break;
//				case 0x06:
//					break;
//				case 0x07:
//					mTW.write(0x8201, 0x01, 0x28);//aux
//					break;
//				case 0x08:
//					mTW.write(0x0301, (1<<7) | (1<<6), 0x08);
//					break;
//				case 0x09:
//					if(mMediaScanCount > 0) {
//						if(poweroff)
//							mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x2c), 1000);
//						else
//							mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x2c), 2000);
//					}
//					break;
//			}

			if (mStartTA == 2) {
				mHandler.sendEmptyMessageDelayed(START_TA, 3000);
			}
		} else if (isAutostart360()) {
			switch (source) {
				case 0x01:
					mTW.write(0x0301, (1 << 7) | (1 << 6), 0x01);
					break;
			}
		}

		if (source != 0) {
			requestAudioFocus();
		}
		if ((!isTvd360())//not 360
				|| (isnotAutostart360())//360 not auto start
		) {
			isStartRecorder = Settings.System.getInt(getContentResolver(), "SYSTEM_RECORDER", 0) == 1;
			isStartNavi = Settings.System.getInt(getContentResolver(), "SYSTEM_NAVI2", 0) != 0;
			if (isStartNavi) {
				mHandler.removeMessages(START_NAVI);
				mHandler.sendEmptyMessageDelayed(START_NAVI, 5000);
			} else if (isStartRecorder) {
				mHandler.removeMessages(START_RECORDER);
				mHandler.sendEmptyMessageDelayed(START_RECORDER, 5000);
			}
		}

		if (getSystemVersion().contains("QZS")) {
			mHandler.sendEmptyMessageDelayed(START_QZSCONNECT, 2000);
			mHandler.sendEmptyMessageDelayed(START_QZSCONNECT2, 3000);
		}

	}	private final BroadcastReceiver mYzsReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			if (intent.getAction().equals(YZS_MUTE)) {
				Timber.d("onReceive:YZS_MUTE");
				transientMuteMusic(true);
			} else if (intent.getAction().equals(YZS_UNMUTE)) {
				Timber.d("onReceive:YZS_UNMUTE");
				transientMuteMusic(false);
			} else if (intent.getAction().equals(YZS_PAUSE)) {
				AFChange(true);
				InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PAUSE, 0);
			} else if (intent.getAction().equals(YZS_PLAY)) {
				AFChange(false);
				InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PLAY, 0);
			} else if (intent.getAction().equals(YZS_CLOSE)) {
				killRecentTasks(intent.getStringExtra("packageName"), true,false);
				Timber.i("line : 3792");

				//mActivityManager.forceStopPackage(intent.getStringExtra("packageName"));
			} else if (intent.getAction().equals(YZS_ACTION)) {
				try {
					String type = intent.getStringExtra("type");
					if (type.equals("fm")) {
						if (mSource != 0x01) mTW.write(0x8201, 0x01, 0x21);
						final int freq = (int) (Float.parseFloat(intent.getStringExtra("freq")) * 100.0F) & 0xffff;
						mHandler.postDelayed(new Runnable() {
							@Override
							public void run() {
								mTW.write(0x0402, 0x80, freq);
							}
						}, 1000);
					} else if (type.equals("am")) {
						if (mSource != 0x01) mTW.write(0x8201, 0x01, 0x21);
						String freq = intent.getStringExtra("freq");
						mTW.write(0x0402, 0x82, Integer.parseInt(freq) & 0xffff);
					} else if (type.equals("volumeup")) {
						mTW.write(0x0201, 0x01, 0x01);
						mTW.write(0x0201, 0x01, 0x01);
						mTW.write(0x0201, 0x01, 0x01);
					} else if (type.equals("volumedown")) {
						mTW.write(0x0201, 0x01, 0x02);
						mTW.write(0x0201, 0x01, 0x02);
						mTW.write(0x0201, 0x01, 0x02);
					} else if (type.equals("next")) {
						mTW.write(0x8201, 0x01, 0x13);
					} else if (type.equals("pp")) {
						mTW.write(0x8201, 0x01, 0x14);
					} else if (type.equals("prev")) {
						mTW.write(0x8201, 0x01, 0x15);
					} else if (type.equals("ffwd")) {
						mTW.write(0x8201, 0x01, 0x16);
					} else if (type.equals("rew")) {
						mTW.write(0x8201, 0x01, 0x17);
					} else if (type.equals("home")) {
						mTW.write(0x8201, 0x01, 0x10);
					} else if (type.equals("back")) {
						mTW.write(0x8201, 0x01, 0x12);
					}
				} catch (Exception e) {
				}
			} else if (intent.getAction().equals(YZS_GET_MUTE)) {
				try {
					sendBroadcast(new Intent(((mCall == 0) && ((mReverse == 0) || (reverseMute == 0)))
							? "com.unisound.intent.action.DO_UNMUTE" : "com.unisound.intent.action.DO_MUTE")
							.putExtra("call", mCall)
							.putExtra("reverse", mReverse));
				} catch (Exception e) {
				}
			} else if (intent.getAction().equals(YZS_GET_POWER)) {
				sendBroadcast(new Intent((mSR == 0x02) ? YZS_DO_SLEEP : YZS_DO_WAKEUP));
				sendBroadcast(new Intent((mSR == 0x00) ? YZS_ACC_ON : YZS_ACC_OFF));
				if ((mSR == 0x02)) {
//					sendBootAnimBlankPageBroadcast();
				}
                generateTextViews("YZS_GET_POWER ");
				if (mSR != 0x00)
					setBL("bl_off");
			} else if (intent.getAction().equals(YZS_NET_MSG)) {
				try {
					int arg1 = intent.getIntExtra("arg1", 0);
					if (arg1 > 0 && net_arg1 == arg1) {
						mHandler.removeMessages(NET_MSG_TIMEOUT);
						mHandler.sendEmptyMessage(NET_MSG_TIMEOUT);
						net_arg1 = 0;
					}
				} catch (Exception e) {
				}
			} else if (intent.getAction().equals(YZS_KILL_ALLROUND)) {
				kill360();

				if (!getNaviName(""))
					mActivityManager.forceStopPackage(naviPackName);
			} else if (intent.getAction().equals(YZS_ZJ_CARPLAY) || intent.getAction().equals(YZS_SD_CARPLAY)) {
				String status = intent.getStringExtra("status");
				String phoneMode = intent.getStringExtra("phoneMode");
				String phoneType = intent.getStringExtra("phoneType");
				if (mTW == null) return;
				if (status == null) return;
				Timber.d("status:" + status + " phoneMode:" + phoneMode + " phoneType:" + phoneType);
				if (status.equals("PHONE_CALL_ON")) {
					if (((phoneMode != null) && phoneMode.equals("ios_carplay"))
							|| ((phoneType != null) && phoneType.equals("ios_carplay"))
							|| ((phoneMode != null) && phoneMode.equals("carplay_wired"))
							|| ((phoneMode != null) && phoneMode.equals("carplay_wireless"))
							|| ((phoneMode != null) && phoneMode.equals("auto_wired"))
							|| ((phoneMode != null) && phoneMode.equals("auto_wireless"))
					) {
						carplayPhoneCall = true;
						mHandler.removeMessages(UNMUTE_MUSIC);
						mHandler.postDelayed(new Runnable() {
							@Override
							public void run() {
								if (carplayPhoneCall) {
									if (isGTBT) {
										muteSpeech(true);
									} else {
										mTW.write(0x0302, 1);
									}
								}
							}
						}, 1000);
						//mTW.write(0x0302, 1);
					}
				} else if (status.equals("PHONE_CALL_OFF")) {
					if (((phoneMode != null) && phoneMode.equals("ios_carplay"))
							|| ((phoneType != null) && phoneType.equals("ios_carplay"))
							|| ((phoneMode != null) && phoneMode.equals("carplay_wired"))
							|| ((phoneMode != null) && phoneMode.equals("carplay_wireless"))
							|| ((phoneMode != null) && phoneMode.equals("auto_wired"))
							|| ((phoneMode != null) && phoneMode.equals("auto_wireless"))
					) {
						carplayPhoneCall = false;
						if (isGTBT) {
							muteSpeech(false);
						} else {
							mTW.write(0x0302, 0);
						}
					}
				} else if (carplayConnected && carplayMirrorConnected && status.equals("MAIN_PAGE_SHOW")) {
					if (mSource != 0x08) {
						mActivity = 0x08;
						carplayMirrorChangeSource = true;
						mTW.write(0x0301, (1 << 7) | (1 << 6), 0x08);
					}
				} else if (status.equals("CONNECTED")) {
					carplayConnected = true;
					if (((phoneMode != null) && phoneMode.equals("android_mirror_wired"))
							|| ((phoneMode != null) && phoneMode.equals("android_mirror_wireless"))
							|| ((phoneMode != null) && phoneMode.equals("airplay_wired"))
					) {
						carplayMirrorConnected = true;
						if (mSource != 0x08) {
							mActivity = 0x08;
							carplayMirrorChangeSource = true;
							mTW.write(0x0301, (1 << 7) | (1 << 6), 0x08);
						}
					}
				} else if (status.equals("DISCONNECT")) {
					if (carplayPhoneCall) {
						carplayPhoneCall = false;
						mTW.write(0x0302, 0);
					}
					carplayConnected = false;
					carplayMirrorConnected = false;
				} else if (status.equals("ALT_AUDIO_START")) {
					muteSpeech(true);
				} else if (status.equals("ALT_AUDIO_STOP")) {
					muteSpeech(false);
				}
			} else if (intent.getAction().equals(YZS_UPDATE_ACTION)) {
				String apkpath = intent.getStringExtra("apk");
				if ((apkpath != null) && (mTW != null)) {
					mTW.write(0x9f1a, 1, 0, "/system/bin/pm install " + apkpath);
				}
			}
		}
	};

	boolean Disconnected_due_to_carplay_connection = false;

	private void runByPackage(String pkg) {
		Intent intent0 = new Intent();
		if (mReverse == 0 && mPasswordPage == 0) {

//			if (intent0 != null) {
//				intent0.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//				intent0.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
////                    intent.setComponent(new ComponentName("com.rayan.videoplayerquick", "com.rayan.videoplayerquick.MainActivity"));
//				intent0.setComponent(new ComponentName("com.lasuak.kvplayer", "com.lasuak.kvplayer.MainActivity"));
//				try {
//					startActivity(intent0);
//				} catch (Exception e) {
//					e.printStackTrace();
//				}
//			}

			Intent launchIntent = getPackageManager().getLaunchIntentForPackage(pkg);

			if (launchIntent != null) {
				launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				launchIntent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);

				try {
					startActivity(launchIntent);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}

		}
	}

	//kaicer add 20200425
	private void changeUiMode() {
		if (getClientID() == 0x0023) return;//penghui night mode

		if (blmode == 0)//auto
		{
			if (nightMode) {
				if (mUiModeManager.getNightMode() != UiModeManager.MODE_NIGHT_YES)
					mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_YES);
			} else {
				if (mUiModeManager.getNightMode() != UiModeManager.MODE_NIGHT_NO)
					mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_NO);
			}
		} else if (blmode == 1)//day
		{
			if (mUiModeManager.getNightMode() != UiModeManager.MODE_NIGHT_NO)
				mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_NO);
		} else if (blmode == 2)//night
		{
			if (mUiModeManager.getNightMode() != UiModeManager.MODE_NIGHT_YES)
				mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_YES);
		}
	}

	private void bFile2(byte[] buffer, int byteOffset, int byteCount) {
		bFile("/sys/class/tw/gtp/touch", buffer, byteOffset, byteCount);
	}

	private void changeUiMode(int mode) {
		if (mUiModeManager.getNightMode() != mode)
			mUiModeManager.setNightMode(mode);
	}

	private void muteSpeech(boolean is) {
		isSpeechMute = is;
		mHandler.removeMessages(UNMUTE_MUSIC);
		mTW.write(0x0308, is ? 0x01 : 0x00);
		if (is) {
			muteMusic(true);
		} else if (mCall == 0) {
			muteMusic(false);
		}
	}

	private void muteSpeech2(boolean is) {//only mute STREAM_MUSIC
		mTW.write(0x0308, is ? 0x01 : 0x00);
		if (is) {
			mAudioManager.setStreamMute(AudioManager.STREAM_MUSIC, true);
		} else if (mCall == 0) {
			mAudioManager.setStreamMute(AudioManager.STREAM_MUSIC, false);
		}
	}

	private void bFile(String path, int level) {
		try {
			FileOutputStream os = new FileOutputStream(path);
			try {
				os.write(String.format(Locale.US, "%d", level).getBytes());
			} catch (Exception e) {
			} finally {
				if (os != null) {
					os.close();
				}
			}
		} catch (Exception e) {
		}
	}

	private void bFile(String path, byte[] buffer, int byteOffset, int byteCount) {
		try {
			FileOutputStream os = new FileOutputStream(path);
			try {
				os.write(buffer, byteOffset, byteCount);
			} catch (Exception e) {
			} finally {
				if (os != null) {
					os.close();
				}
			}
		} catch (Exception e) {
		}
	}

	private boolean readTouch(String path, int skip, byte[] b) {
		try {
			FileInputStream is = new FileInputStream(path);
			try {
				if (skip != 0) is.skip(skip);
				is.read(b);
				return true;
			} catch (Exception e) {
			} finally {
				if (is != null) {
					is.close();
					is = null;
				}
			}
		} catch (Exception e) {
		}
		return false;
	}

	private void touch() {
		if (new File("/sys/class/tw/gtp/touch").canWrite()) {
			byte b[] = new byte[412];
			if (!readTouch("/data/tw/touch", 0, b)) {
				if (!readTouch("/dev/block/by-name/misc", 4096, b)) {
					return;
				}
			}
			if (b[242] == 7) {
				if ((b[243] & 0x80) == 0x80) {
					switch (b[243] & 0x7f) {
						case 1:
						case 7:
							b[243] = 0x02;
							break;
						case 3:
						case 5:
							b[243] = 0x01;
							break;
						default:
							b[243] = 0x00;
							break;
					}
				}
				bFile2(b, 242, 2);
			}
			if (b[248] == 6) {
				bFile2(b, 248, 2 + (b[249] & 0xff) * 4);
			}
			if (b[266] == 5) {
				bFile2(b, 266, 2 + (b[267] & 0xff) * 12);
			}
		}
	}

	private void initmAudioManager() {
		if (mAudioManager == null) {
			mAudioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
		}
		isSystemNavi = SystemProperties.getInt("persist.systemnavi", 0) != 0;
		if (!isSystemNavi) {
			if (!isMute) {
				mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, mMusic, 0);
				mAudioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, mVNavi, 0);
				Timber.d("STREAM_MUSIC=" + mAudioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
				Timber.d("STREAM_NOTIFICATION=" + mAudioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION));
			}
			mAudioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, DV_V_CALL, 0);
			Timber.d("STREAM_VOICE_CALL=" + mAudioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL));
		}
		if (!isMute) {
			mAudioManager.setStreamMute(AudioManager.STREAM_MUSIC, false);
			mAudioManager.setStreamMute(AudioManager.STREAM_NOTIFICATION, false);
		}
		mAudioManager.setStreamMute(AudioManager.STREAM_VOICE_CALL, false);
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
				if (br != null) {
					br.close();
				}
			}
		} catch (Exception e) {
		}
		return v;
	}

	private String getSysClassNodes(String name) {
		String s = "";
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader(name));
				s = br.readLine();
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
				}
			}
		} catch (Exception e) {
		}
		return s;
	}

	private String getMeminfo(String name, int line) {
		String s = "";
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader(name));
				for (int i = 0; i < line; i++)
					s = br.readLine();
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
				}
			}
		} catch (Exception e) {
		}
		return s;
	}

	private int getCpuTemp() {
		return getSysClassNode("/sys/class/thermal/thermal_zone0/temp") / 1000;
	}

	private int getGpuTemp() {
		return getSysClassNode("/sys/class/thermal/thermal_zone1/temp") / 1000;
	}

	private int getVeTemp() {
		return getSysClassNode("/sys/class/thermal/thermal_zone2/temp") / 1000;
	}

	private int getDdrTemp() {
		return getSysClassNode("/sys/class/thermal/thermal_zone3/temp") / 1000;
	}

	private int getTvdType() {
		return getSysClassNode("/sys/class/car_reverse/tvdtype");
	}

	private int getCsiUse() {
		return getSysClassNode("sys/class/car_reverse/csiuse");
	}

	private int getTvdResolution() {
		return getSysClassNode("/sys/class/car_reverse/tvdresolution");
	}

	private int getMirror() {
		return getSysClassNode("/sys/class/car_reverse/car_mirror");
	}

	private int getStart360() {
		return getSysClassNode("/sys/class/car_reverse/start360");
	}

	private int get360Deviceid() {
		return getSysClassNode("/sys/devices/tp9930/id");
	}

	private String getBootVersion() {
		return getSysClassNodes("/sys/class/boot_version/version");
	}

	private String getTotalMem() {
		return getMeminfo("/proc/meminfo", 1);
	}

	private String getFreeMem() {
		return getMeminfo("/proc/meminfo", 2);
	}

	private void checkMemInfo() {
		long totalSize, availSize;
		if (mActivityManager != null) {
			ActivityManager.MemoryInfo memInfo = new ActivityManager.MemoryInfo();
			mActivityManager.getMemoryInfo(memInfo);
			totalSize = memInfo.totalMem / 1024;
			availSize = memInfo.availMem / 1024;
			StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
			long totalROMSize = statFs.getBlockCountLong() * statFs.getBlockSizeLong() / 1024;
			int mcuoem = mTW.write(0xfff1);
			Timber.d("totalSize:" + totalSize + " availSize:" + availSize + " totalROMSize:" + totalROMSize + " mcuoem:" + mcuoem);
			if (SystemProperties.getInt("persist.lowmem.wallpaper", 0) != 0)
				SystemProperties.set("persist.lowmem.wallpaper", "0");
			if (totalSize < 2000000)//1.5G
			{
				lowMem = true;
				//if(SystemProperties.getInt("persist.lowmem.wallpaper", 0) !=2 )
				//SystemProperties.set("persist.lowmem.wallpaper","2");
				if ((totalSize > 1300000) && (mcuoem == 0x500)) {
					if (SystemProperties.getInt("persist.meminfo.totalfake", 0) != 20)
						SystemProperties.set("persist.meminfo.totalfake", "20");//1.5 to 2G fake
				} else
					mcuoem = 0x100;
				if (((TWTW.mTvdtype == 0) || (TWTW.mTvdtype > 4)) && (TWTW.mTvdresolution >= 2))//360&1080P
				{
					if (isBaony && (SystemProperties.getInt("persist.baony360.half1080", 255) == 255))//default set
					{
						SystemProperties.set("persist.baony360.half1080", "1");
						mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/half1080 1");
					} else if (isZt360 && (SystemProperties.getInt("persist.zt360.half1080", 255) == 255))//default set
					{
						SystemProperties.set("persist.zt360.half1080", "1");
						mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/half1080 1");
					} else if (isTWDvr && (SystemProperties.getInt("persist.dvr.half1080", 255) == 255))//default set
					{
						SystemProperties.set("persist.dvr.half1080", "1");
						mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/half1080 1");
					}
				}
			} else if (totalSize < 2300000)//2G
			{
				if ((mcuoem == 0x500 || mcuoem == 0x501)) {
					if (SystemProperties.getInt("persist.meminfo.totalfake", 0) != 40)
						SystemProperties.set("persist.meminfo.totalfake", "40");//2 to 4G fake
				} else
					mcuoem = 0x100;
			} else if (totalSize < 3300000)//3G
			{
				mcuoem = 0x100;
			} else if (totalSize < 4300000)//4G
			{
				if ((mcuoem == 0x500) && (totalROMSize > 100000000) && (totalROMSize < 140000000))//ROM 128G
				{
					if (SystemProperties.getInt("persist.meminfo.totalfake", 0) != 60)
						SystemProperties.set("persist.meminfo.totalfake", "60");//4 to 6G fake
				} else
					mcuoem = 0x100;
			} else {
				mcuoem = 0x100;
			}
			mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/boot_version/mcuoem " + mcuoem);
		}
		if (getClientID() == 0x0023)//penghui
		{
			changeUiMode(UiModeManager.MODE_NIGHT_YES);
		}
	}

	private String getStrnum(String str) {
		String str2 = "";
		if (str != null && !"".equals(str)) {
			for (int i = 0; i < str.length(); i++) {
				if (str.charAt(i) >= 48 && str.charAt(i) <= 57) {
					str2 += str.charAt(i);
				}
			}
		}
		return str2;
	}

	private long checkFreeCache() {
		long freesize = 0;
		freesize = Integer.parseInt(getStrnum(getFreeMem()));
		Timber.d("freeSize:" + freesize);
		return freesize;
	}

	private long checkFreemem() {
		long availSize = 0;
		if (mActivityManager != null) {
			ActivityManager.MemoryInfo memInfo = new ActivityManager.MemoryInfo();
			mActivityManager.getMemoryInfo(memInfo);
			availSize = memInfo.availMem / 1024;
			Timber.d("availSize:" + availSize);
		}
		return availSize;
	}

	private void freeMem() {
		ActivityManager.MemoryInfo mi0 = new ActivityManager.MemoryInfo();
		mActivityManager.getMemoryInfo(mi0);
		BufferedReader br = null;
		String packageName2 = null;
		//if(mSource==0x03)
		//mTW.write(0x9f00, 0x03, 0, null);
		//killRecentTasks();
		try {
			try {
				br = new BufferedReader(new FileReader("/data/tw/navi_name"));
				packageName2 = br.readLine();
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {

		}
		List<ActivityManager.RunningAppProcessInfo> appInfos = mActivityManager.getRunningAppProcesses();
		if (appInfos != null) {
			for (ActivityManager.RunningAppProcessInfo appInfo : appInfos) {
				if (appInfo.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
					String[] pkgList = appInfo.pkgList;
					if (pkgList != null) {
						for (String pkg : pkgList) {
							if ("com.android.launcher".equals(pkg)) {
								continue;
							}
							if (packageName2 == null || !packageName2.equals(pkg)) {
								mActivityManager.killBackgroundProcesses(pkg);
							}
						}
					}
				}
			}
		}
		final String im = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
		final String packageName3 = (im != null) ? ComponentName.unflattenFromString(im).getPackageName() : null;
		final List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
		if (pkgList != null) for (PackageInfo pkg : pkgList) {
			try {
				String packageName = pkg.packageName;
				if ("com.dofun.variety".equals(packageName)
						|| "com.android.systemui".equals(packageName)
						//|| "com.baony.tw360".equals(packageName)
						//|| "cn.cardoor.zt360".equals(packageName)
						//|| "com.megaview.avm".equals(packageName)
						//|| "com.softwinner.dvr".equals(packageName)
						|| packageName.startsWith("com.iflytek.inputmethod")
						|| packageName.startsWith("com.sohu.inputmethod")
						|| packageName.startsWith("com.tencent.qqpinyin")
						|| packageName.startsWith("com.tw.music")
						|| packageName.startsWith("com.tw.driving")
						|| packageName.equals("com.t3go.adriver")
						|| packageName.equals(packageName2)
						|| (packageName3 != null && packageName3.equals(packageName))
				) {
					continue;
				}
				if (packageName.equals("com.tw.service") || packageName.equals("com.rayan.rayanquickbase3") || packageName.equals("com.hooshafzar.launcher2") || packageName.equals("com.hooshafzar.uart") || packageName.equals("com.hooshafzar.fp") || packageName.equals("com.hooshafzar.shahinlockscreen"))
					continue;
				Timber.d("killPackages2=" + packageName);
				mActivityManager.forceStopPackage(packageName);
			} catch (Exception e) {
				Timber.d("error:" + e);
			}
		}
		System.gc();
		if (SystemProperties.getInt("sys.drop_cache", 0) != 1) {
			SystemProperties.set("sys.drop_cache", "1");
		}
		ActivityManager.MemoryInfo mi1 = new ActivityManager.MemoryInfo();
		mActivityManager.getMemoryInfo(mi1);
		//Log.d(TAG,"freeMem:"+String.format(Locale.US, getString(R.string.release) + " %dMB " + getString(R.string.memory), (mi1.availMem - mi0.availMem) / 1024 / 1024));
		ToastCustom.makeText(getApplicationContext(), String.format(Locale.US, getString(R.string.release) + " %dMB " + getString(R.string.memory), (mi1.availMem - mi0.availMem) / 1024 / 1024), ToastCustom.LENGTH_SHORT).show();

		//start360
		if (isStart360) {
			if (isAutostart360() && (!copyFiles)) {
				start360Activity(false);
			}
		}

	}

	private void checkGpsType() {
		int gpstype = SystemProperties.getInt("sys.tw.location.at6558", 0);
		Timber.d("checkGpsType:" + gpstype);
		switch (Settings.System.getInt(getContentResolver(), "SYSTEM_GPS_TYPE", 3)) {
			case 1:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,1*18\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				}
				break;
			case 2:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,2*1B\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				}
				break;
			case 3:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,3*1A\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				} else {
					byte gps_bds[] = {0x23, 0x3e, 0x03, 0x11, 0x02, 0x00, 0x03, 0x01, 0x1a, 0x76};
					mTW.write(0x0307, 5, gps_bds.length, gps_bds);
				}
				break;
			case 4:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,4*1D\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				}
				break;
			case 5:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,5*1C\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				} else {
					byte gps_glonass[] = {0x23, 0x3e, 0x03, 0x11, 0x02, 0x00, 0x06, 0x01, 0x1d, 0x7c};
					mTW.write(0x0307, 5, gps_glonass.length, gps_glonass);
				}
				break;
			case 6:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,6*1F\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				}
				break;
			case 7:
				if (gpstype == 1) {
					String gps_type = "$PCAS04,7*1E\r\n";
					mTW.write(0x0307, 5, gps_type.getBytes().length, gps_type.getBytes());
				}
				break;
		}
	}

	private void checkTvdType() {
		//mTW.write(0x9f1a, 3, 0, "echo performance > /sys/devices/system/cpu/cpufreq/policy0/scaling_governor");
		TWTW.mTvdtype = getTvdType();
		TWTW.mCsiuse = getCsiUse();
		TWTW.mMirror = getMirror();
		if (TWTW.mCsiuse == 255) {
			if (TWTW.mTvdtype == 1)//AHD
				TWTW.mCameraId = 2;
		}

		if (TWTW.mTvdtype == 0) {
			if (Settings.System.getInt(getContentResolver(), "SYSTEM_FLOATVIDEO", 0) != 0)
				Settings.System.putInt(getContentResolver(), "SYSTEM_FLOATVIDEO", 0);
		}
		TWTW.mReverseUnused = mTW.write(0xfff3, 0, 0, "car_reverse\nreverse_unused");
		TWTW.mTvdresolution = getTvdResolution();
	}

	//kaicer add for android version
	private static final HashMap<String, String> mHashMap = new HashMap<String, String>();

	private void modifyBigDataToSD(String strOutFileName) throws IOException {
		InputStream myInput = new FileInputStream("/data/tw/boot0.img");
        OutputStream myOutput = new FileOutputStream(strOutFileName);
		byte[] buffer = new byte[1024];
		int i = 0, mDDRCLK = 0, mChecksum = 0;
		int length = myInput.read(buffer);
		while (i < 8) {
			myOutput.write(buffer, 0, length);
			length = myInput.read(buffer);
			i++;
		}

		mChecksum |= (buffer[15] << 24) & 0xff000000;
		mChecksum |= (buffer[14] << 16) & 0xff0000;
		mChecksum |= (buffer[13] << 8) & 0xff00;
		mChecksum |= buffer[12] & 0xff;

		mDDRCLK |= (buffer[59] << 24) & 0xff000000;
		mDDRCLK |= (buffer[58] << 16) & 0xff0000;
		mDDRCLK |= (buffer[57] << 8) & 0xff00;
		mDDRCLK |= buffer[56] & 0xff;

		Timber.d("modifyBigDataToSD:checksum:0x" + Integer.toHexString(mChecksum) + " ddrclk:" + Integer.toHexString(mDDRCLK));

		if (mDDRCLK > 720) {
			mChecksum -= (mDDRCLK - 720);
			mDDRCLK = 720;
			buffer[15] = (byte) ((mChecksum & 0xff000000) >> 24);
			buffer[14] = (byte) ((mChecksum & 0xff0000) >> 16);
			buffer[13] = (byte) ((mChecksum & 0xff00) >> 8);
			buffer[12] = (byte) (mChecksum & 0xff);

			buffer[59] = (byte) ((mDDRCLK & 0xff000000) >> 24);
			buffer[58] = (byte) ((mDDRCLK & 0xff0000) >> 16);
			buffer[57] = (byte) ((mDDRCLK & 0xff00) >> 8);
			buffer[56] = (byte) (mDDRCLK & 0xff);
		}
		Timber.d("modifyBigDataToSD22:checksum:0x" + Integer.toHexString(mChecksum) + " ddrclk:" + Integer.toHexString(mDDRCLK));

		myOutput.write(buffer, 0, length);

		myOutput.flush();
		myInput.close();
		myOutput.close();
	}

	private void checkDDRFreq() {
		if ((mTW != null) && ((getSysClassNode("/sys/kernel/debug/clk/pll_ddr0/clk_rate") / 2000000) > 720)) {
			mTW.write(0x9f1a, 1, 0, "dd if=/dev/block/mmcblk0 of=/data/tw/boot0.img bs=1k count=9");
			mTW.write(0x9f1a, 1, 0, "chmod 0755 /data/tw/boot0.img");
			try {
				modifyBigDataToSD("/data/tw/boot01.img");
			} catch (Exception e) {
				Timber.d("modifyBigDataToSD:" + e);
			}
			if (new File("/data/tw/boot01.img").exists()) {
				mTW.write(0x9f1a, 1, 0, "chmod 0755 /data/tw/boot01.img");
				mTW.write(0x9f1a, 1, 0, "dd if=/data/tw/boot01.img of=/dev/block/mmcblk0 bs=1k count=9");
				mTW.write(0x9f1a, 1, 0, "rm -rf /data/tw/boot0.img");
				mTW.write(0x9f1a, 1, 0, "rm -rf /data/tw/boot01.img");
				mTW.write(0x9f1a, 1, 0, "sync");

				UIView uiView = new UIView(getString(R.string.warning_reset), 20);
				uiView.lock(true);
				uiView.show();
			}
		}
	}

	private void checkUsbPort() {
		if (mTW.write(0xfff3, 0, 0, "usbc0\nusb_port_type") == 0)//device
		{
			UsbManager mUsbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
			if ((mUsbManager != null) && (mUsbManager.getCurrentFunctions() != UsbManager.FUNCTION_RNDIS)) {
				mUsbManager.setScreenUnlockedFunctions(UsbManager.FUNCTION_RNDIS);
			}
		}
	}

	private void check360IC() {
		int ret = getSysClassNode("/sys/devices/tp9930/error");
		if (ret != 0) {
			if (((TWTW.mCsiuse < 255) && ((TWTW.mTvdtype == 0) || (TWTW.mTvdtype > 4)))
					|| ((TWTW.mCsiuse == 255) && (TWTW.mTvdtype != 2)))
				mHandler.sendEmptyMessageDelayed(SHOW360ERROR_START, 2000);
		} else if (check360idAndVersion() != 0) {
			mHandler.sendEmptyMessageDelayed(SHOW360ERROR_START, 2000);
		}
	}

	private int check360idAndVersion() {
		int deviceid = get360Deviceid();
		String bootver = getBootVersion();
		if (((deviceid == 1) || (deviceid == 3)) && (bootver.contains("TP2856"))) return 1;
		else if ((deviceid == 2) && (!bootver.contains("TP2856"))) return 2;
		return 0;
	}

	private void checkVersion() {
		if (new File("/sdcard/.VersionSettings").exists()) {
			int version = checkAndroidVersion();
			if ((version == 4) && (SystemProperties.getInt("persist.android.version", 0) != 11))
				SystemProperties.set("persist.android.version", "11");
			else if ((version == 5) && (SystemProperties.getInt("persist.android.version", 0) != 12))
				SystemProperties.set("persist.android.version", "12");
			else if ((version == 6) && (SystemProperties.getInt("persist.android.version", 0) != 13))
				SystemProperties.set("persist.android.version", "13");
		}
	}

	private void checkSdcard() {
		if (new File("/mnt/user/0/primary").exists()) {
			Timber.d("sdcard exist");
		} else {
			Timber.d("sdcard not exist");
			mTW.write(0x9f1a, 1, 0, "ln -s /storage/emulated/0 /mnt/user/0/primary");
		}
	}

	private boolean checkSenderDpi() {
		if (isZsender) {
			String zdisp = SystemProperties.get("zj.zsender.display", "");
			if (mdisp.equals(""))
				mdisp = mTW.write(0xfff3, 0, 0, "disp\nfb0_width") + "x" + mTW.write(0xfff3, 0, 0, "disp\nfb0_height");
			Timber.d("zdisp:" + zdisp + " mdisp:" + mdisp);
			if (((zdisp.equals("1920x1080") || zdisp.equals("1440x540") || zdisp.equals("1280x768") || zdisp.equals("1280x480") || zdisp.equals("1024x768")) && !zdisp.equals(mdisp))
					|| ((zdisp.equals("1920x720") || zdisp.equals("1792x720") || zdisp.equals("1540x720")) && !mdisp.equals("1920x720"))
					|| ((zdisp.equals("1280x640") || zdisp.equals("1264x640")) && !mdisp.equals("1280x640"))
					|| ((zdisp.equals("1024x600") || zdisp.equals("800x480") || zdisp.equals("960x540") || zdisp.equals("1280x720") || zdisp.equals("1280x968") || zdisp.equals("1280x540")) && !mdisp.equals("1024x600"))
					|| (zdisp.equals("800x600") && !mdisp.equals("1024x768"))
			) {
				Intent it = new Intent();
				Timber.d("go to set " + zdisp);
				it.setClassName("com.android.settings", "com.android.settings.tw.FactorySettings");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				if (zdisp.equals("1024x600") || zdisp.equals("800x480") || zdisp.equals("960x540") || zdisp.equals("1280x720") || zdisp.equals("1280x968") || zdisp.equals("1280x540"))
					it.putExtra("zdisp", "1024x600");
				else if (zdisp.equals("1920x720") || zdisp.equals("1792x720") || zdisp.equals("1540x720"))
					it.putExtra("zdisp", "1920x720");
				else if (zdisp.equals("1280x640") || zdisp.equals("1264x640"))
					it.putExtra("zdisp", "1280x640");
				else if (zdisp.equals("800x600"))
					it.putExtra("zdisp", "1024x768");
				else
					it.putExtra("zdisp", zdisp);
				startActivity(it);
				return true;
			}
		}
		return false;
	}

	private void checkGotoForward(int rev) {
		mHandler.removeMessages(GOTO_FORWARD);
		if ((Settings.System.getInt(getContentResolver(), "SYSTEM_FOWARD_SWITCH", 0) != 0)//reverse end goto forward
				&& (TWTW.mTvdtype != 0) && (TWTW.mTvdtype < 4)) {
//			if ((mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) && (rev == 0)) {
			if ((mReverse != 0 || mLockScreen != 0) && (rev == 0)) {
				{
					isTopYoutube = false;
					mHandler.sendEmptyMessageDelayed(GOTO_FORWARD, 500);
				}
			}
		}
	}

	private void checkCamera6Timeout() {
		int ret = getSysClassNode("/sys/devices/tp9930/cam6timeout");
		if (ret == 3) {
			if (mTW != null)
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/tp9930/cam6timeout 0");
			kill360();
			mHandler.postDelayed(new Runnable() {
				@Override
				public void run() {
					start360Activity(false);
				}
			}, 3000);
		}
	}
	/*
	private void changeSenderHu(int tosender)
	{
		if(tosender != 0)
		{
			if(isZsender)
			mTW.write(0x9f1a, 1, 0, "rwrite /dev/zsender-fifo 'back to sender'");
			else if(isCsender)
			sendBroadcast(new Intent("android.intent.action.caplay.ShowCarplay"));
		}
		else
		{
			if(isZsender)
			mTW.write(0x9f1a, 1, 0, "rwrite /dev/zsender-fifo 'back to hu'");
			else if(isCsender)
			sendBroadcast(new Intent("android.intent.action.caplay.HideCarplay"));
		}
	}*/

	private void check4Gmodule() {
		if (new File("/dev/ttyUSB8").exists()) {
			Timber.d("youfang exist");
			isYoufang4G = true;
			//mTW.write(0x9f1a, 1, 0, "echo -e 'AT+ENPWRSAVE=1,1\r\n' > dev/ttyUSB4");
		}
	}

	private void checkInstalledAPK() {
		app360Installed();
		appOtherInstalled();
	}

	private void checkSenderAPK() {
		if (new File("/system/bin/z-sender").exists())
			isZsender = true;
		else if (new File("/system/app/CarPlay/CarPlay.apk").exists())
			isCsender = true;
		if (isZsender || isCsender) {
			if (Settings.System.getInt(getContentResolver(), "YZS_HIDE", 0) != 3) {
				Settings.System.putInt(getContentResolver(), "YZS_HIDE", 3);
			}
			if (SystemProperties.get("persist.service.aplogfs.enable", "").equals(""))
				SystemProperties.set("persist.service.aplogfs.enable", "1");
		}
	}

    private void setNaviName(String packageName) {
        Timber.i("setNaviName:  " + packageName);
        naviPackName = packageName;
        if (naviPackName.equals("com.google.android.apps.maps"))
            naviName = "com.google.android.maps.MapsActivity";
        else if (naviPackName.equals("org.rajman.neshan.traffic.tehran.navigator"))
            naviName = "org.rajman.neshan.ui.activity.MainActivity";
        setNaviNameThread.start();
    }


    TextView mt;
    WindowManager mWindowManager;

    int counter = 1;

    private void generateTextViews(String identification) {
		if (showTextViews){
			new Handler(Looper.getMainLooper()).post(() -> {
				if (mt == null) {
					mt = new TextView(this);
					mt.setGravity(Gravity.CENTER | Gravity.TOP);
					mt.setText(counter + " " + identification);
					mt.setTextColor(0xffff0000);
					mt.setBackgroundResource(R.drawable.panel_background);
					if (mWindowManager == null)
						mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
					Point point = new Point();
					mWindowManager.getDefaultDisplay().getSize(point);
					LayoutParams mLayoutParams = new LayoutParams(
							LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0,
							LayoutParams.TYPE_PHONE,
							LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCHABLE,
							PixelFormat.RGBA_8888);
					mLayoutParams.gravity = Gravity.TOP | Gravity.CENTER;
					mLayoutParams.horizontalMargin = 8;
					mLayoutParams.verticalMargin = 8;
					int centerX = point.x / 2;
					int centerY = point.y / 2;
					mLayoutParams.x = centerX - (mt.getWidth() / 2);
					mLayoutParams.y = centerY - (mt.getHeight() / 2);

// Set a maximum height for the TextView to make it scrollable
					mLayoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
//				mt.setMaxHeight(200); // Set a maximum height in pixels

					mt.setMovementMethod(new ScrollingMovementMethod());

					mt.setClickable(true);
					mt.setFocusable(true);

// Scroll to the last line automatically

					mWindowManager.addView(mt, mLayoutParams);

				} else {
					counter++;
//                mt.append("\n " + counter + " " + identification);
					mt.setText("\n " + counter + " " + identification);

					mt.post(new Runnable() {
						@Override
						public void run() {
							int scrollAmount = mt.getLayout().getLineTop(mt.getLineCount()) - mt.getHeight();
							if (scrollAmount > 0) {
								mt.scrollTo(0, scrollAmount);
							} else {
								mt.scrollTo(0, 0);
							}
						}
					});
				}
				Timber.i("generateTextViews: " + counter + " " + identification);
			});
	}
	}

	private void changeSenderAcc(int on) {
		//changeSenderHu(on);
		if ((isZsender || isCsender) && (on != 0)) {
			sendBroadcast(new Intent("com.unisound.intent.action.DO_HIDE3"));
		}
	}

	private void showPasswordPage() {
		//show PasswordActivity

//activity
//		if(mPasswordPage == 0) {
//			if (!TWApp.isPassWordEntered) {
//				Intent intent = new Intent(this, PasswordActivity.class);
//				intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//				intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
//
//				try {
//					startActivity(intent);
//				} catch (Exception e) {
//					throw new RuntimeException(e);
//				}
//
//			}
//		}

//		service
//		Intent svcPassword = null ;
//
//		if(svcPassword==null) {
//			svcPassword = new Intent(this, PasswordOverlayService.class);
//		}
//			startService(svcPassword);

	}

	private void changeSenderReverse(int reverse) {
		if (reverse != 0) {
			if (isZsender)
				mTW.write(0x9f1a, 1, 0, "rwrite /dev/zsender-fifo 'reverse to sender'");
			else if (isCsender)
				sendBroadcast(new Intent("android.intent.action.caplay.ShowCarplay"));
		} else {
			if (isZsender)
				mTW.write(0x9f1a, 1, 0, "rwrite /dev/zsender-fifo 'reverse to hu'");
			else if (isCsender)
				sendBroadcast(new Intent("android.intent.action.caplay.HideCarplay"));
		}
	}


	private void saveForgroundAppPackage() {
		String forgroundPackage = getTopApplication(this);

		//save forgroundPackage to shared prefrences
		SharedPreferences prefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);
		SharedPreferences.Editor ed = prefs.edit();
		ed.putString("FORGROUNDAPP", forgroundPackage);
		ed.apply();
	}

	private String getSavedForgroundAppPackage() {
		SharedPreferences prefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);
		return prefs.getString("FORGROUNDAPP", "0");
	}

	private boolean getNaviName(String packageName) {
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader("/data/tw/navi_name"));
				naviPackName = br.readLine();
				//naviName = br.readLine();
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {

		}
        return packageName.equals(naviPackName);
	}

	@Override
	public void onCreate() {
		super.onCreate();

//		new Handler().postDelayed(()->{
//			hideVolume = false;
//
//			generateTextViews("text on sleep");
//		},40000);

		instance = new WeakReference<>(this);

		// Register this as early as possible (before any of the heavier, synchronous
		// boot-time initialization below) so we react to real boot completion the
		// instant it happens, instead of finding out about it late via a delayed poll.
		registerReverseReadyReceiver();

//		showPasswordPage();

		setBroadcastReceivers();
		//======aidl======
        /*Intent intent = new Intent("com.rayan.rayanquickbase3.IHostSide.BIND");
        intent.setPackage("com.rayan.rayanquickbase3");
        boolean isConnected = bindService(intent, this, BIND_AUTO_CREATE);*/
		//================
		initIcon();
		checkInstalledAPK();
		checkSenderAPK();
		//checkNaviAPK();
		mToast = Toast.makeText(this, "", Toast.LENGTH_SHORT);
		((TextView) mToast.getView().findViewById(com.android.internal.R.id.message)).setTextSize(30.0F);
//		mAirPanel = new AirPanel(this);
		mFRadarView = new FRadarView();
		mButtonView = new ButtonView();
		mDoorView = new DoorView();
		mTAVIEW = new TAView();
		mActivityManager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
		mAudioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
		mUiModeManager = getSystemService(UiModeManager.class);
		mHandler.sendEmptyMessageDelayed(INITAUDIOMANAGER, 2000);
		isStartRecorder = Settings.System.getInt(getContentResolver(), "SYSTEM_RECORDER", 0) != 0;
		isStartNavi = Settings.System.getInt(getContentResolver(), "SYSTEM_NAVI2", 0) != 0;
		isDoor = Settings.System.getInt(getContentResolver(), "SYSTEM_DOOR2", 0) != 0;
		mStartTA = Settings.System.getInt(getContentResolver(), "SYSTEM_TA", 0);
		HandlerThread thread = new HandlerThread("MediaScan", Process.THREAD_PRIORITY_BACKGROUND + Process.THREAD_PRIORITY_LESS_FAVORABLE);
		thread.start();
		mServiceLooper = thread.getLooper();
		mServiceHandler = new ServiceHandler(mServiceLooper);
		mTW = TWTW.open();
//        generateTextViews("start up text");
		if (mTW != null) {
			copyThemeToDefaultDir();
			mTW.write(0x9f1a, 1, 0, "tinymix 3 " + mMusic / 3);
			checkSdcard();
			checkGpsType();
			checkTvdType();
			checkMemInfo();
			checkUsbPort();
			check4Gmodule();
			preinstall();
			touch();
			IntentFilter f = new IntentFilter();
			f.addAction(Intent.ACTION_MEDIA_MOUNTED);
			f.addAction(Intent.ACTION_MEDIA_UNMOUNTED);
			f.addDataScheme("file");
			registerReceiver(mMediaReceiver, f);
			if (new File("/mnt/sdcard").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///mnt/sdcard");
			if (new File("/storage/extsd0").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///storage/extsd0");
			if (new File("/storage/extsd1").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///storage/extsd1");
			if (new File("/storage/usb0").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///storage/usb0");
			if (new File("/storage/usb1").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///storage/usb1");
			if (new File("/storage/usb2").canRead())
				sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///storage/usb2");
			IntentFilter p = new IntentFilter();
			p.addAction(Intent.ACTION_PACKAGE_ADDED);
			p.addDataScheme("package");
			registerReceiver(mPackReceiver, p);
			IntentFilter t = new IntentFilter();
			t.addAction(Intent.ACTION_TIME_TICK);
			t.addAction(Intent.ACTION_TIME_CHANGED);
			t.addAction(Intent.ACTION_TIMEZONE_CHANGED);
			registerReceiver(mTimeReceiver, t);
			IntentFilter s = new IntentFilter();
			s.addAction(YZS_MUTE);
			s.addAction(YZS_UNMUTE);
			s.addAction(YZS_PAUSE);
			s.addAction(YZS_PLAY);
			s.addAction(YZS_CLOSE);
			s.addAction(YZS_ACTION);
			s.addAction(YZS_GET_MUTE);
			s.addAction(YZS_GET_POWER);
			s.addAction(YZS_NET_MSG);
			s.addAction(YZS_KILL_ALLROUND);
			s.addAction(YZS_ZJ_CARPLAY);
			s.addAction(YZS_SD_CARPLAY);
			s.addAction(YZS_UPDATE_ACTION);
			registerReceiver(mYzsReceiver, s);
//hashemi
/*			IntentFilter mIntent = new IntentFilter();
			mIntent.addAction(YZS_GET_POWER);
			mIntent.addAction(YZS_NET_MSG);
			mIntent.addAction(YZS_DO_SLEEP);
			mIntent.addAction(YZS_DO_WAKEUP);
			mIntent.addAction(YZS_DO_SHUTDOWN);
			mIntent.addAction(YZS_ACC_OFF);
			mIntent.addAction(YZS_ACC_ON);
			registerReceiver(mBroadcast, mIntent);*/
//hashemi

			mTW.addHandler(TAG, mHandler, new TWUtil.IEvent() {
				@Override
				public boolean pollEvent(int what, int arg1, int arg2, Object obj3, Object obj4) {
					try {
						if (what == NET_MSG) {
							generateTextViews("NET_MSG received");
							Timber.d("what=0x9f1d" + "arg1=" + arg1 + "arg2=" + arg2);
							if (bSleep) {
								mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state on");
								if (mSR != 0x02) {
									Timber.e("BUGBUG");
								}
								Timber.i("-SLEEP3");
								if (arg1 > 0 && net_arg1 != arg1) {
									net_arg1 = arg1;
									mHandler.sendMessageDelayed(mHandler.obtainMessage(NET_MSG_DELAYED, arg1, 0), 1000);
									switch (arg1) {
										case 1:
										case 2:
										case 3:
											sendBroadcast(new Intent(YZS_NET_WK)
													.setFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
													.putExtra("arg1", arg1)
													.putExtra("arg2", arg2)
													.putExtra("obj3", (String) obj3));
											break;
									}
								}
								mHandler.removeMessages(NET_MSG_TIMEOUT);
								mHandler.sendEmptyMessageDelayed(NET_MSG_TIMEOUT, 60000);
							}
							return true;
						} else if (what == 0x8202 || what == 0x0202) {
							Timber.d("0x0202");
							Timber.d("what=" + Integer.toHexString(what) + "arg1=" + Integer.toHexString(arg1) + "arg2=" + Integer.toHexString(arg2));
							Timber.d("mSR=" + mSR);
							Timber.d("mSource=" + mSource);

//							generateTextViews("test msr = "+mSR);
							String topApp = getTopApplication(getApplicationContext());
							if(topApp.toLowerCase().contains("org.rajman.neshan.traffic.tehran.navigator")||
									topApp.toLowerCase().contains("com.google.android.apps.maps")){
								sendStatusBarBroadcast(1);
							}else{
								sendStatusBarBroadcast(0);
							}
							if(!topApp.toLowerCase().contains("com.hooshafzar.shahinlockscreen") && (mPowerMode || mLockScreen == 1)){
								powerMode(false,false);
							}

							Timber.d("getTopApplication() =" + getTopApplication(getApplicationContext()));
//							Log.i("HAMEDHAMEDHAMED", "Top app : getRuningPackageName : " + getRuningPackageName());

							switch (arg1) {
								case 0x01: {
									generateTextViews("0x8202 or 0x0202 arg1 0x01 received");
									if (mSR == 0 && SystemProperties.getInt("sys.boot_completed", 0) == 1) {

										saveForgroundAppPackage();//rayan

										generateTextViews("0x8202 or 0x0202 arg1 0x01 received and mSR " + mSR + "and boot completed");
										mSR = 0x01;
										send360ACC(0);
										isMusicResume = false;
										sleepPath = getSleepPath();
										sleepSource = mSource;
										//sleepMode = SystemProperties.getInt("persist.tw.sleepmode", 0);
										if ((sleepMode & 0x03) == 0x03) {
										}
										//closeGps();
										if (!isYoufang4G) {
											setAirplaneModeOn(true);
										} else {
											SystemProperties.set("sys.tw.wifitoggle", "0");
											if (isWifiApOn()) setWifiAp(false);
											bWifiWakeupOn = isWifiWakeupOn();
											Settings.System.putInt(getContentResolver(), "SYSTEM_WIFIWAKEUP", bWifiWakeupOn ? 1 : 0);
											if (bWifiWakeupOn) setWifiWakeup(false);
											bWifiScanOn = isWifiScanOn();
											Settings.System.putInt(getContentResolver(), "SYSTEM_WIFISCAN", bWifiScanOn ? 1 : 0);
											if (bWifiScanOn) setWifiScan(false);
											bWifiOn = isWifiOn();
											Settings.System.putInt(getContentResolver(), "SYSTEM_WIFI", bWifiOn ? 1 : 0);
											if (bWifiOn) setWifi(false);
										}

										sendBroadcast(new Intent(YZS_DO_SHUTDOWN));
										mShutdownTime = 0;
										mTW.write(0x9f10, 0, (sleepMode & 0x03) == 0x03 ? 7000 : 3000);
										sleep(mSource, false);
//										killRecentTasks(true);//rayan_gap
										Timber.i("line : 5088");

										mTW.write(0x9f1a, 2);
										SystemProperties.set("sys.tw.forcepip", "0");
//										if (SystemProperties.getInt("persist.tw.kill", 0) == 0)//rayan_gap
//											killPackages(true);
									} else {
										Timber.e("BUGBUG");
									}
									if (getSystemVersion().contains("QZS")) {
										new Thread() {
											public void run() {
												unregisterDvrConnect();
											}

                                        }.start();
									}
									break;
								}
								//kaicer add for power off/on
								case 0x03: {
									generateTextViews("0x8202 or 0x0202 arg1 0x03 received");
									if (arg2 == 0x01) {
										generateTextViews("0x8202 or 0x0202 arg1 0x01 received");
										if (!bPoweroff) {
											bPoweroff = true;
											sleep(mSource, true);
										}
									} else {
										//                                     String x = "0x" + Integer.toHexString(arg2);
										//                                      generateTextViews("0x8202 or 0x0202 arg2 " + x + "  received");
										if (bPoweroff) {
											bPoweroff = false;
											resume(mSource, true);
										}
									}
									break;
								}

								case 0x04: {
									generateTextViews("0x8202 or 0x0202 arg1 0x04 received");
									if (!bSleep && SystemProperties.getInt("sys.boot_completed", 0) == 1) {
										if (mSR == 0) {
											Timber.i("+SLEEP5");
											mSR = 0x02;
											isMusicResume = false;
											sleepPath = getSleepPath();
											sleepSource = mSource;
											//sleepMode = SystemProperties.getInt("persist.tw.sleepmode", 0);
											//closeGps();
											if (!isYoufang4G) {
												setAirplaneModeOn(true);
											} else {
												SystemProperties.set("sys.tw.wifitoggle", "0");
												if (isWifiApOn()) setWifiAp(false);
												bWifiWakeupOn = isWifiWakeupOn();
												Settings.System.putInt(getContentResolver(), "SYSTEM_WIFIWAKEUP", bWifiWakeupOn ? 1 : 0);
												if (bWifiWakeupOn) setWifiWakeup(false);
												bWifiScanOn = isWifiScanOn();
												Settings.System.putInt(getContentResolver(), "SYSTEM_WIFISCAN", bWifiScanOn ? 1 : 0);
												if (bWifiScanOn) setWifiScan(false);
												bWifiOn = isWifiOn();
												Settings.System.putInt(getContentResolver(), "SYSTEM_WIFI", bWifiOn ? 1 : 0);
												if (bWifiOn) setWifi(false);
											}

											sendBroadcast(new Intent(YZS_DO_SHUTDOWN));
											sleep(sleepSource, false);
											killRecentTasks(true,false);
											Timber.i("line : 5157");

											mTW.write(0x9f1a, 2);
											if (SystemProperties.getInt("persist.tw.kill", 0) == 0)
												killPackages(false,false);
										} else if (mSR == 0x01) {
											Timber.i("+SLEEP4");
											mSR = 0x02;
										} else {
											Timber.e("BUGBUG");
										}

										killRecentTasks(true,false);//rayan_gap

										mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/usbpower 0");
										mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state off");
										mHandler.removeMessages(NET_MSG_DELAYED);
										mHandler.removeMessages(NET_MSG_TIMEOUT);
										mHandler.removeMessages(SHUTDOWN);
										netRun = -1;
										if ((sleepMode & 0x03) == 0x03) {
										}
										sendBroadcast(new Intent(YZS_DO_SLEEP));
										if ((sleepMode & 0x03) == 0x03) {
											try {
												Thread.sleep(200);
											} catch (Exception e) {
											}
											Timber.i("netRun=" + netRun);
										}
										//if((sleepMode & 0x01) == 0x00 || netRun < 0) setAirplaneModeOn(true);
										if ((sleepMode & 0x03) != 0x03 || netRun < 0) {
											try {
												Thread.sleep(200);
											} catch (Exception e) {
											}
											Timber.i("netRun=" + netRun);
										}
										if (SystemProperties.getInt("persist.tw.kill", 0) == 0)
											killPackages(true,false);
										Timber.i("+SLEEP");
										mTW.write(0x0202, 0x04);
										bSleep = true;
										updateUsbBroadcastIsAllowed();
										((PowerManager) getSystemService(POWER_SERVICE)).goToSleep(SystemClock.uptimeMillis());
										mHandler.removeMessages(SLEEP_TIMEOUT);
										mHandler.sendEmptyMessageDelayed(SLEEP_TIMEOUT, 3000);
										SystemProperties.set("sys.tw.forcepip", "0");
										//mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state mem");
									}
									break;
								}
								case 0x05: {

									generateTextViews("0x8202 or 0x0202 arg1 0x05 received");
									if (bSleep) {

										Timber.i("ACC on ACC on");


										bSleep = false;
										bPoweroff = false;
										mTW.write(0x9f1a, 1, 0, "rwrite /sys/power/state on");
										mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/usbpower 1");
										//mTW.write(0x0202, 0x05);
										if (mSR == 0x02) {
											mSR = 0;
										} else {
											Timber.e("BUGBUG");
										}
										mHandler.removeMessages(SLEEP_TIMEOUT);
										Timber.i("-SLEEP2");
										mTW.write(REQUEST_BT, 2, 1);
										mHandler.postDelayed(new Runnable() {
											@Override
											public void run() {
												if (mSR == 0) {
													Timber.i("check bt status");
													sendBroadcast(new Intent(YZS_CHECK_BTSTATUS));
												}
											}
										}, 15000);
										//openGps();
										if (!isYoufang4G) {
											setAirplaneModeOn(false);
										} else {
											SystemProperties.set("sys.tw.wifitoggle", "1");
											if (bWifiOn) {
												bWifiOn = false;
												setWifi(true);
											}
											if (bWifiWakeupOn) {
												bWifiWakeupOn = false;
												setWifiWakeup(true);
											}
											if (bWifiScanOn) {
												bWifiScanOn = false;
												setWifiScan(true);
											}
										}

										//=======================================
										usbBroadcastIsAllowed = false;
										//=======================================
										mHandler.postDelayed(new Runnable() {
											@Override
											public void run() {
												//recompute (not force true) so reverse/password page state is still respected
												updateUsbBroadcastIsAllowed();
											}
										}, 2000);

										mHandler.postDelayed(new Runnable() {
											@Override
											public void run() {
												Timber.i("-SLEEP");
												//setAirplaneModeOn(false);
												resume(sleepSource, false);
												//dont recompute here: usbBroadcastIsAllowed is recomputed 2000ms after
												//acc on (see postDelayed above) so it stays false until then

//												mAudioManager.requestAudioFocus(mAFChangeListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);//rayan
												if (isAutostart360()) {
													if (!isLd360)
														start360Activity(true);
													setResumeMusic(40000);
												} else {
													if (isZt360) {
														try {
															Intent it = getPackageManager().getLaunchIntentForPackage("cn.cardoor.zt360");
															it.putExtra("activityGone", true);
															it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
															startActivity(it);
														} catch (Exception e) {
														}
													}
												}
												send360ACC(1);
												Timber.i("resend wakeup state");
												mTW.write(0x0202, 0x05);
												//if(naviPackName.equals(""))
												//checkNaviAPK();

//												mTW.write(0x0308,0x00);//radio mute rayan
											}
										}, 1000);
										postSleep();
										mTW.write(0x0202, 0x05);
										mHandler.removeMessages(NET_MSG_DELAYED);
										mHandler.removeMessages(NET_MSG_TIMEOUT);
										//sendBroadcast(new Intent("com.android.action_acc_on"));//for aios
										sendBroadcast(new Intent(YZS_DO_WAKEUP));

//										long elapsedTime = System.currentTimeMillis() - startTime;
//										long elapsedSeconds = elapsedTime / 1000;

//										if(elapsedSeconds>elapsedTimeToShowBootAnim){
//											SHOW_BOOT_ANIMATION = true ;
//											killRecentTasks(false);
//											killPackages(false);
//										}

//										Log.i("HAMEDHAMEDHAMED","elapsedSeconds : "+elapsedSeconds);
//										Log.i("HAMEDHAMEDHAMED","SHOW_BOOT_ANIMATION :"+SHOW_BOOT_ANIMATION);
//										if (getSystemVersion().equals("VGVU70") || SHOW_BOOT_ANIMATION)//hamed hamed
//											mHandler.sendEmptyMessageDelayed(SHOWBOOTANIM_START, 100);

//										Toast.makeText(TWService.this, "SavedForgroundAppPackage : "+getSavedForgroundAppPackage(), Toast.LENGTH_SHORT).show();

//										mTW.write(0x0308,0x00);//radio mute rayan
									}
									break;
								}
								case 0x09: {
									generateTextViews("0x8202 or 0x0202 arg1 0x09 received");
									if (mSR == 0x01) {
										generateTextViews("0x8202 or 0x0202 mSR 0x01 received");
										mSR = 0;
										bPoweroff = false;
										mHandler.removeMessages(SHUTDOWN);
										mHandler.removeMessages(SLEEP_TIMEOUT);
										//openGps();
										if (!isYoufang4G) {
											setAirplaneModeOn(false);
										} else {
											SystemProperties.set("sys.tw.wifitoggle", "1");
											if (bWifiOn) {
												bWifiOn = false;
												setWifi(true);
											}
											if (bWifiWakeupOn) {
												bWifiWakeupOn = false;
												setWifiWakeup(true);
											}
											if (bWifiScanOn) {
												bWifiScanOn = false;
												setWifiScan(true);
											}
										}
										Timber.i("-STANDBY");
										mTW.write(0x0202, 0x09);
										mTW.write(REQUEST_BT, 2, 1);
										resume(sleepSource, false);
										if (isAutostart360()) {
											if (!isLd360)
												start360Activity(true);
											setResumeMusic(40000);
										}
										send360ACC(1);
										preSleep();
										//sendBroadcast(new Intent("com.android.action_acc_on"));//for aios
										sendBroadcast(new Intent(YZS_DO_WAKEUP));
										//mTW.write(REQUEST_BT, 2, 1);
										//if(naviPackName.equals(""))
										//checkNaviAPK();
										break;
									} else {
										generateTextViews("0x8202 or 0x0202 mSR " + mSR + " received");
										Timber.e("BUGBUG");
										if (bPoweroff) {
											bPoweroff = false;
											resume(mSource, true);
										}
									}
									break;
								}
								case 0x06:
								case 0x0a:
									generateTextViews("CPU TMP : "+getCpuTemp()+"\n"+"GPU TMP : "+getGpuTemp()+"\n"+"VE TMP : "+getVeTemp()+"\n"+"DDR TMP : "+getDdrTemp());
									//                          String x = "0x" + Integer.toHexString(arg1);
									//                           generateTextViews("0x8202 or 0x0202 arg1 " + x + " received");
//									Log.i("twtwtw","mTW.write(0x0202, 0x06, mSR) 0x0a");
									mTW.write(0x0202, 0x06, mSR);
									mTimeClick = 0;
									checkSenderDpi();
									if (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360)
										checkCamera6Timeout();
									if (arg1 == 0x0a)
										mHandler.removeMessages(SLEEP_TIMEOUT);
									if ((mSR == 0) && (arg1 == 0x06)) {
										if (checkFreeCache() < 30000) {
											if (SystemProperties.getInt("sys.drop_cache", 0) != 1) {
												SystemProperties.set("sys.drop_cache", "1");
												Timber.d("sys.drop_cache");
											}
										}
										if (checkFreemem() < 100000) {
											//mTW.write(0x8201, 0x01, 0x53);
											mHandler.sendEmptyMessageDelayed(START_FREEMEM, 100);
										}
										int tmp = getCpuTemp();
										if ("1".equals(SystemProperties.get("persist.service.cpuhotwarning.enable", "0"))) {
											//Log.d(TAG,"CPU temp:"+tmp);
											if (cpuHot) {
//												if (tmp <= 120) {
												if (tmp <= overHeatLimit) {
													mHandler.sendEmptyMessageDelayed(CPUTOHOT_END, 100);
													cpuHot = false;
												}
											} else {
//												if (tmp >= 123) {
												if (tmp >= overHeatLimit+3) {//Hysteresis
													mHandler.sendEmptyMessageDelayed(CPUTOHOT_START, 100);
													cpuHot = true;
												} else {
													mHandler.sendEmptyMessageDelayed(CPUTEMP_SHOW, 100);
												}
											}
											if (!cpuHotEnable)
												cpuHotEnable = true;
										} else {
											if (cpuHotEnable) {
												mHandler.sendEmptyMessageDelayed(CPUTOHOT_END, 100);
												cpuHotEnable = false;
											}
											Timber.d("Nodisp CPU temp:" + tmp);
										}
									}
							/*
							if(test360count<1)
							{
								test360count++;
							}
							else if(test360count==1)
							{
								test360count++;
								mTW.write(0x9f1a, 1, 0, "am force-stop com.baony.tw360");
							}
							else
							{
								test360count = 0;
								mTW.write(0x9f1a, 1, 0, "am start com.baony.tw360/com.baony.ui.activity.TopwayBVActivity");
							}
							*/
									break;
							}

							Timber.d("mSR=" + mSR);
							Timber.d("mSource=" + mSource);

							return true;
						}
					} catch (Exception e) {
						Timber.e(e, "what=" + what + "arg1=" + arg1 + "arg2=" + arg2);
						return true;
					}
					return false;
				}
			});
			mTW.write(0x0202, 0x05);
			mTW.write(0x010a, 0xff);
			mTW.write(0x0112, 0xff);
			mTW.write(0x9e10, 1);
			mTW.write(0x0202, 0x03);
			mTW.write(0x0301, 0xff);
			mTW.write(0x0104, 0xff);
			mTW.write(0x0106, 0xff);
			mTW.write(0x010b, 0xff);
			mTW.write(0x0404, 0xff);
			// mTW.write(0x9f17, 1);
			if (Settings.System.getInt(getContentResolver(), "SYSTEM_USB0", 1) == 0) {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/soc.0/1c14000.ehci0-controller/ehci_enable 0");
			}
			if (Settings.System.getInt(getContentResolver(), "SYSTEM_USB1", 1) == 0) {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/soc.0/1c19000.ehci1-controller/ehci_enable 0");
			}
			if (Settings.System.getInt(getContentResolver(), "SYSTEM_USB2", 1) == 0) {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/devices/soc.0/1c1c000.ehci2-controller/ehci_enable 0");
			}
			/*
			switch(Settings.System.getInt(getContentResolver(), "SYSTEM_GLONASS", 0)) {
				case 1: {
					final byte glonass[] = {
						(byte)0xb5, 0x62, 0x06, 0x3e, 0x24, 0x00, 0x00, 0x00,
						0x16, 0x04, 0x00, 0x04, (byte)0xff, 0x00, 0x00, 0x00,
						0x00, 0x00, 0x01, 0x01, 0x03, 0x00, 0x00, 0x00,
						0x00, 0x00, 0x05, 0x00, 0x03, 0x00, 0x00, 0x00,
						0x00, 0x00, 0x06, 0x08, (byte)0xff, 0x00, 0x01, 0x00,
						0x00, 0x00, (byte)0xa0, (byte)0xd9
					};
					 mTW.write(0x0307, 5, glonass.length, glonass);
					 break;
				}
			case 3: {
				final byte gps_glonass[] = {0x23, 0x3e, 0x03, 0x11, 0x02, 0x00, 0x06, 0x01, 0x1d, 0x7c};
				mTW.write(0x0307, 5, gps_glonass.length, gps_glonass);
				break;
			}
			}*/
			mHandler.postDelayed(new Runnable() {
				@Override
				public void run() {
					Timber.d("BOOT_COMPLETED");
					if (SystemProperties.getInt("sys.boot_completed", 0) == 1) {
						/*
						if(SystemProperties.getInt("sys.tw.location", -1) < 0) {
							final byte td[] = {0x23, 0x3e, 0x05, 0x01, 0x00, 0x00, 0x06, 0x17};
							mTW.write(0x0307, 5, td.length, td);
						}*/
						mHandler.postDelayed(new Runnable() {
							@Override
							public void run() {
								Timber.d("BOOT_COMPLETED2");
								openGps();
								autoTime = Settings.Global.getInt(getContentResolver(), Settings.Global.AUTO_TIME, 1) != 0;
								//if(autoTime) speedMode();
								speedMode();
								if (!isYoufang4G) {
									setAirplaneModeOn(false);
								} else {
									if (Settings.System.getInt(getContentResolver(), "SYSTEM_WIFI", 0) == 1) {
										if (!isWifiOn())
											setWifi(true);
									}
									if (Settings.System.getInt(getContentResolver(), "SYSTEM_WIFIAP", 0) == 1) {
										if (!isWifiApOn()) setWifiAp(true);
									}
									if (Settings.System.getInt(getContentResolver(), "SYSTEM_WIFIWAKEUP", 0) == 1) {
										if (!isWifiWakeupOn())
											setWifiWakeup(true);
									}
									if (Settings.System.getInt(getContentResolver(), "SYSTEM_WIFISCAN", 0) == 1) {
										if (!isWifiScanOn())
											setWifiScan(true);
									}
								}
								if (isAutostart360() && (!isTWDvr))
									mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/car_reverse/start360 1");
								if (mSR == 0x02) {
									mHandler.postDelayed(new Runnable() {
										@Override
										public void run() {
											mTW.write(0x0202, 0x07);
										}
									}, 2000);
								} else if (!checkSenderDpi()) {
									check360IC();
									if (isAutostart360() && (!copyFiles) && (!isLd360))
										start360Activity(true);
								}
								// mTW.write(0x9f17, 1);//changed by ph for reverse_ready delay in 12nd Nov 2018
							}
						}, 4000);
						// Fallback only: normally registerReverseReadyReceiver() already sent this
						// the instant ACTION_BOOT_COMPLETED fired, well before this delayed/polled
						// check can run. notifyReverseReady() is idempotent, so this is a no-op
						// unless that primary path somehow didn't fire.
						notifyReverseReady("boot_completed polling fallback");
						/**********added by ph for carplay && AA ***************/
						Intent intent = new Intent("com.zjinnova.zlink");
						intent.putExtra("command", "ACTION_ENTER");
						sendBroadcast(intent);
						Timber.d("Z-LINK ACTION_ENTER");
					} else {
						mHandler.postDelayed(this, 3000);
					}
				}
			}, 3000);
//			mHandler.sendEmptyMessageDelayed(HEARTBEAT, 10000);
			try {
				oem = mTW.write(0xfff1);
				switch (oem) {
					case 0x0108:
					case 0x0122:
						mStartTA = 3;
						break;
					default:
						//mStartTA = 0;
						break;
				}
			} catch (Exception e) {
			}
			try {
				oem = mTW.write(0xfff1);
				String device = SystemProperties.get("ro.fota.device").split("_")[1];
				if ("0000".equals(device)) {
					if (oem == 0x0302) {
						// OK
					} else {
						String locale = Locale.getDefault().getLanguage();
						if (locale.startsWith("ru") || locale.startsWith("iw") || locale.startsWith("ar")
								|| locale.startsWith("pt") || locale.startsWith("tr") || locale.startsWith("fr")) {
							//new UIView(true).show();
						} else if (oem == 0x0100) {
							// Blacklist
							//new UIView().show();
						} else {
							// OK
						}
					}
				} else if ("0100".equals(device) || "0301".equals(device) || "0302".equals(device)) {
					// Blacklist
					new UIView().show();
				} else if (String.format("%04X", oem).equals(device)) {
					// only support Tall Version
					// OK
				} else {
					//new UIView().show();
				}
			} catch (Exception e) {
				Timber.d("BUGBUG");
				new UIView().show();
			}
		} else {
			Timber.e("BUGBUG");
		}
		mVolumePanel = new VolumePanel(this, mTW);
		mHandler.sendEmptyMessage(YOUTUBE);
		if (mTW != null)
			mTW.write(RETURN_BRAKE, 0xff);
		initWindow();
		if (isZsender)
			mHandler.sendEmptyMessageDelayed(START_SENDER, 300);

		IntentFilter easyconn = new IntentFilter();
		easyconn.addAction(EASYCONN_BROADCAST);
		registerReceiver(mEasyconnReceiver, easyconn);

		/**change mode*/
		isBTMusicMode = getBTMusicMode();
		if (isBTMusicMode) {
			mModeId[4] = R.string.bt_music;
		} else {
			mModeId[4] = R.string.bt;
		}

		//PIP config
		String forcePipTag = SystemProperties.get("persist.tw.forcepip", "1");
		if (!getSystemVersion().contains("WINDOW")) {//isn't Pip system
			if (!TextUtils.equals(forcePipTag, "0")) {
				SystemProperties.set("persist.tw.forcepip", "0");
			}
		} else {
			SharedPreferences sp = getSharedPreferences(TAG, 0);
			if (sp.getBoolean(getSystemVersion(), true)) {
				SystemProperties.set("persist.tw.forcepip", "1");
				sp.edit().putBoolean(getSystemVersion(), false).commit();
			}
		}
		String newForcePipTag = SystemProperties.get("persist.tw.forcepip", "1");
		checkAndUpdateThemeApk(newForcePipTag);


		//====================================================
//		copyToPrivApp();


        //===========================rayan kill apps on startup=========================
		// Non-persist system property: resets to 0 on a real device reboot, but survives
		// TWService being killed/restarted (e.g. after an ANR) within the same boot session.
		// This ensures the startup app-kill only runs once per actual boot, not on every restart.
		if (SystemProperties.getInt("sys.tw.firstboot.appskilled", 0) == 0) {
			SystemProperties.set("sys.tw.firstboot.appskilled", "1");
			killRecentTasks(false,true);
			killPackages(false,true);
		} else {
			Timber.i("Skipping startup app-kill: TWService restarted, not a real first boot");
		}

		Timber.i("line : 5651");



//		Toast.makeText(this, "source : "+mSource, Toast.LENGTH_LONG).show();

		//===========================beepbeep===========================
		mTW.write(40465, 192, 3);

		usbBroadcastIsAllowedAfterBoot = false ;
		new Handler().postDelayed(()->{
			usbBroadcastIsAllowedAfterBoot = true ;
		},1000);
	}

	private void resumeForgroundApp(String savedForgroundAppPackage, int source, boolean poweroff) {
		Timber.i("resumeForgroundApp : " + savedForgroundAppPackage);

//		usbBroadcastIsAllowed = false ;

		new Handler().postDelayed(() -> {//dont run music on other apps
			updateUsbBroadcastIsAllowed();
		}, 5000);


//		Toast.makeText(this, "source : "+source, Toast.LENGTH_SHORT).show();
//		if(savedForgroundAppPackage.equals("com.hooshafzar.launcher2")){
//
//		switch(source) { //topway commands
//			case 0x00:
//				if(mStartTA == 1) {
//					mHandler.sendEmptyMessageDelayed(START_TA, 1000);
//				}
//				return ;
//			case 0x01:
//				mTW.write(0x8201, 0x01, 0x21);//radio
//				return;
//			case 0x02:
//				mTW.write(0x8201, 0x01, 0x24);//dvd
//				return;
//
//			case 0x06:
//				return;
//			case 0x07:
//				mTW.write(0x8201, 0x01, 0x28);//aux
//				return;
//			case 0x08://bt music
//				mTW.write(0x0301, (1<<7) | (1<<6), 0x08);
//				return;
//		}
//
//		}

		switch (savedForgroundAppPackage) {

//			case "org.rajman.neshan.traffic.tehran.navigator"://neshan
//			case "com.google.android.apps.maps"://google
			case "net.easyconn"://easy conn
			case "com.example.saipa"://saipa
				runByPackage(savedForgroundAppPackage);
				return;

			case "com.tw.radio"://radio
//				mTW.write(0x8201, 0x01, 0x21);//radio
				runByPackage(savedForgroundAppPackage);
				return;
//			case "com.lasuak.kvplayer"://music
			case "com.hooshafzar.musicplayer"://music
				Intent intent = new Intent();
				if (intent != null) {
					intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
					intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
//                    intent.setComponent(new ComponentName("com.rayanfans.quick_music", "com.rayanfans.quick_music.MainActivity"));
//					intent.setComponent(new ComponentName("com.lasuak.kvplayer", "com.lasuak.kvplayer.MainActivity"));
					intent.setComponent(new ComponentName("com.hooshafzar.musicplayer", "com.hooshafzar.musicplayer.MainActivity"));
					try {
						startActivity(intent);
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
				return;
			case "com.tw.bt"://bt
				runByPackage(savedForgroundAppPackage);
				return;
			case "com.hooshafzar.carinformation"://carinfo
				runByPackage("com.hooshafzar.carinformation");
				return;
			case "com.hooshafzar.imageplayer.shahin"://imageplayer
			case "com.rejowan.pdfreaderpro"://user manual
			case "com.hooshafzar.shahineq"://equlizer

				runByPackage(savedForgroundAppPackage);

				return;
//			case "com.hooshafzar.videoplayer.shahin"://videoplayer
			case "com.hooshafzar.videoplayer"://videoplayer

				runByPackage(savedForgroundAppPackage);
//				sendPannelKeyBroadcast("video");

				return;
			case "com.tw.rayanaux2"://aux
//				mTW.write(0x8201, 0x01, 0x28);//aux
				runByPackage(savedForgroundAppPackage);
				return;
			case "com.android.settings"://settings
			case "com.hooshafzar.settings"://settings
				runByPackage("com.hooshafzar.settings");
				return;
			case "com.hooshafzar.shahinlockscreen"://lockscreen

//				final Intent intent0 = new Intent();
//				intent0.setAction("com.android.lockscreen.start");
//				intent0.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
//				intent0.setComponent(
//						new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.StartLockScreen"));
//				sendBroadcast(intent0);

				return;

		}

		if(lastSleepSource == 8 &&(savedForgroundAppPackage.equals("com.hooshafzar.launcher2"))){
			runByPackage("com.tw.bt");
			return;
		}


//		usbBroadcastIsAllowed = true ;
	}

	private void delayedStartArcService() {
		mHandler.postDelayed(new Runnable() {

			@Override
			public void run() {
				for (int i = 0; i < mCarService.length; i++) {
					try {
						Intent intent = new Intent();
						intent.setComponent(new ComponentName(mCarServicepackage[i], mCarService[i]));
						startService(intent);
					} catch (Exception e) {
						Timber.d("TW-StartService:" + e);
					}
				}
			}
		}, 500);
	}

	private boolean autoTime = false;
	private int brakeMode = 0;
	private int soudPriority = 0;
	private int speedAudio = 0;
	private float mSpeed = 0;
	private LocationListener mLocationListener;

	/**
	 * Registers a BOOT_COMPLETED receiver on a dedicated background thread so that
	 * telling the MCU "Android reverse is ready" (which disables its native
	 * FastReverse fallback) never has to wait behind the many other messages that
	 * are queued on mHandler (the main thread) while the system is booting.
	 *
	 * Root cause of the old bug: the handoff signal (mTW.write(0x9f17, 1)) used to
	 * be sent only from a Runnable that was posted on mHandler and polled
	 * "sys.boot_completed" every 3 seconds. Because mHandler is the same handler
	 * that processes every MCU protocol message and other boot-time work, that
	 * Runnable could sit in the queue well past the moment boot actually finished
	 * (Launcher visible), so the MCU kept showing FastReverse for several seconds
	 * (observed: ~10s) after Android was already ready. Reacting directly to the
	 * system ACTION_BOOT_COMPLETED broadcast, on its own thread, removes that
	 * artificial delay entirely.
	 */
	private void registerReverseReadyReceiver() {
		mReverseReadyThread = new HandlerThread("ReverseReadyWatcher", Process.THREAD_PRIORITY_URGENT_DISPLAY);
		mReverseReadyThread.start();
		mReverseReadyHandler = new Handler(mReverseReadyThread.getLooper());

		mBootCompletedReceiver = new BroadcastReceiver() {
			@Override
			public void onReceive(Context context, Intent intent) {
				notifyReverseReady("ACTION_BOOT_COMPLETED");
			}
		};
		registerReceiver(mBootCompletedReceiver, new IntentFilter(Intent.ACTION_BOOT_COMPLETED), null, mReverseReadyHandler);

		// Safety net for the (unlikely, e.g. process restarted late) case where boot
		// already completed before this receiver was registered. This still only
		// ever runs on the dedicated thread, never on the busy main handler.
		mReverseReadyHandler.post(new Runnable() {
			@Override
			public void run() {
				if (SystemProperties.getInt("sys.boot_completed", 0) == 1) {
					notifyReverseReady("sys.boot_completed already set");
				} else if (!mReverseReadySent) {
					mReverseReadyHandler.postDelayed(this, 200);
				}
			}
		});
	}

	private void notifyReverseReady(String reason) {
		if (mReverseReadySent) return;
		mReverseReadySent = true;
		Timber.i("Reverse ready (" + reason + "): notifying MCU to stop FastReverse and hand reverse-gear display over to ReverseActivity");
		if (mBootCompletedReceiver != null) {
			try {
				unregisterReceiver(mBootCompletedReceiver);
			} catch (Exception e) {
			}
			mBootCompletedReceiver = null;
		}
		sendReverseReadySignal();
	}

	private void sendReverseReadySignal() {
		if (mTW != null) {
			mTW.write(0x9f17, 1);
			if (mReverseReadyThread != null) {
				mReverseReadyThread.quitSafely();
				mReverseReadyThread = null;
			}
		} else if (mReverseReadyHandler != null) {
			// mTW hasn't finished opening yet (very early in boot); retry shortly
			// on the dedicated thread instead of blocking startup or touching mHandler.
			mReverseReadyHandler.postDelayed(this::sendReverseReadySignal, 100);
		}
	}

	@Override
	public void onDestroy() {
		//    mWindowManager.removeView(mt);
		mHandler.removeCallbacksAndMessages(null);
		if (mAFChangeListener != null) {
			mAudioManager.abandonAudioFocus(mAFChangeListener);
			mAFChangeListener = null;
		}
		if (mLocationListener != null) {
			((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(mLocationListener);
			mLocationListener = null;
		}
		if (mBootCompletedReceiver != null) {
			try {
				unregisterReceiver(mBootCompletedReceiver);
			} catch (Exception e) {
			}
			mBootCompletedReceiver = null;
		}
		if (mReverseReadyThread != null) {
			mReverseReadyThread.quitSafely();
			mReverseReadyThread = null;
		}
		unregisterReceiver(mYzsReceiver);
		unregisterReceiver(mTimeReceiver);
		unregisterReceiver(mPackReceiver);
		unregisterReceiver(mMediaReceiver);
		unregisterReceiver(mEasyconnReceiver);
		mServiceLooper.quit();
		if (mTW != null) {
			mTW.removeHandler(TAG);
			mTW.close();
			mTW = null;
		}
		if (getSystemVersion().contains("QZS")) {
			new Thread() {
				public void run() {
					unregisterDvrConnect();
				}

            }.start();
		}
		super.onDestroy();
	}

	final Object mScreenshotLock = new Object();
	ServiceConnection mScreenshotConnection = null;

//	private void speedMode() {//rayan
//		//if(autoTime || (brakeMode == 3) || (speedAudio != 0)) {
//		if (mLocationListener == null) {
//			mLocationListener = new LocationListener() {
//				@Override
//				public void onLocationChanged(Location location) {
//					autoTime = Settings.Global.getInt(getContentResolver(), Settings.Global.AUTO_TIME, 1) != 0;
//					if (autoTime) {
//						AlarmManager al = (AlarmManager) getSystemService(ALARM_SERVICE);
//						//autoTime = false;
//						al.setTime(location.getTime());
//						//speedMode();
//					} else {
//							/*
//							float speed = location.getSpeed();
//							if(mSpeed != speed) {
//								mSpeed = speed;
//								mTW.write(0x0208, (int)mSpeed);
//							}*/
//					}
//					float speed = location.getSpeed();
//					if (mSpeed != speed) {
//						mSpeed = speed;
//						if (mTW != null)
//							mTW.write(0x0208, (int) mSpeed);
//					}
//
//					Log.i("HAMEDHAMEDHAMED", "speedMode = "+speed);
//
//				}
//
//				@Override
//				public void onProviderDisabled(String provider) {
//				}
//
//				@Override
//				public void onProviderEnabled(String provider) {
//				}
//
//				@Override
//				public void onStatusChanged(String provider, int status, Bundle extras) {
//				}
//			};
//			LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
//			if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
//				lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, mLocationListener);
//			}
//		}
//		/*
//		} else {
//			if(mLocationListener != null) {
//				((LocationManager)getSystemService(LOCATION_SERVICE)).removeUpdates(mLocationListener);
//				mLocationListener = null;
//			}
//		}*/
//	}


	private void speedMode() {//rayan
		//if(autoTime || (brakeMode == 3) || (speedAudio != 0)) {
//		float speed = location.getSpeed();
//		if (mSpeed != speed) {
//			mSpeed = speed;
//			if (mTW != null)
//				mTW.write(0x0208, (int) mSpeed);
//		}

//		Log.i("HAMEDHAMEDHAMED", "speedMode = "+speed);
	}

	private void takeScreenshot() {
		synchronized (mScreenshotLock) {
			if (mScreenshotConnection != null) {
				return;
			}
			ComponentName cn = new ComponentName("com.android.systemui",
					"com.android.systemui.screenshot.TakeScreenshotService");
			Intent intent = new Intent();
			intent.setComponent(cn);
			ServiceConnection conn = new ServiceConnection() {
				@Override
				public void onServiceConnected(ComponentName name, IBinder service) {
					synchronized (mScreenshotLock) {
						if (mScreenshotConnection != this) {
							return;
						}
						Messenger messenger = new Messenger(service);
						Message msg = Message.obtain(null, 1);
						final ServiceConnection myConn = this;
						Handler h = new Handler(mHandler.getLooper()) {
							@Override
							public void handleMessage(Message msg) {
								synchronized (mScreenshotLock) {
									if (mScreenshotConnection == myConn) {
										unbindService(mScreenshotConnection);
										mScreenshotConnection = null;
										mHandler.removeCallbacks(mScreenshotTimeout);
									}
								}
							}
						};
						msg.replyTo = new Messenger(h);
						msg.arg1 = msg.arg2 = 1;
						try {
							messenger.send(msg);
						} catch (RemoteException e) {
						}
					}
				}

				@Override
				public void onServiceDisconnected(ComponentName name) {
				}
			};
			if (bindService(intent, conn, Context.BIND_AUTO_CREATE)) {
				mScreenshotConnection = conn;
				mHandler.postDelayed(mScreenshotTimeout, 10000);
			}
		}
	}

	private UIView mAppInstallingView;
	private UIView mCpuhotView;
	private UIView mCputmpView;

	private void showTaTpSt(boolean v) {
		if (v) {
			mTAVIEW.show();
		} else {
			if (mTAVIEW != null)
				mTAVIEW.hide();
		}
	}

	private DotView mSenderView;

	private void AFChange(boolean is) {
		switch (mSource) {
			case 0x01://radio

				break;
			case 0x03://music
				if (is)
					mTW.write(0x9e03, 6);//pause
				else
					mTW.write(0x9e03, 5);//play
				break;
			case 0x04:
				if (is)
					mTW.write(0x9e04, 6);
				else
					mTW.write(0x9e04, 5);
				break;
			case 0x08://bt
				if ((mReverse != 0 || mPasswordPage != 0 || mLockScreen != 0) && (!is)) break;
				if (is)
					mTW.write(0x9e08, 6);
				else
					mTW.write(0x9e08, 5);
				break;
			case 0x09://video
				if (is)
					mTW.write(0x9e09, 6);
				else
					mTW.write(0x9e09, 5);
				break;
		}
	}

	private void requestAudioFocus() {

		Timber.i("requestAudioFocus");
		mAFChange = 0;
		if (mAFChangeListener == null) {
			mAFChangeListener = new OnAudioFocusChangeListener() {
				@Override
				public void onAudioFocusChange(int focusChange) {
					//Log.d(TAG,"onAudioFocusChange:"+focusChange);
					switch (focusChange) {
						case AudioManager.AUDIOFOCUS_GAIN:
						case AudioManager.AUDIOFOCUS_GAIN_TRANSIENT:
						case AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK:
							if (isSystemNavi) {
								switch (mSource) {
									case 0x01://radio
										break;
									case 0x03://music
										mTW.write(0x9e03, 8);
										break;
									case 0x04:
										mTW.write(0x9e04, 8);
										break;
									case 0x08://bt
										mTW.write(0x9e08, 8);
										break;
									case 0x09://video
										mTW.write(0x9e09, 8);
										break;
								}
								mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/misc/navi 1");
							}
							//mAFChange = 0;
							//muteSpeech2(false);
							if (mAFChange == 1) {
								mAFChange = 0;
								AFChange(false);
							}

							break;
						case AudioManager.AUDIOFOCUS_LOSS:
							if ((mActivity & 0x8f) == mSource) {
								mAFChange = 1;
								AFChange(true);
							} else {
								mTW.write(0x0301, (1 << 7) | (1 << 6), 0);
								mAudioManager.abandonAudioFocus(this);
								mAFChangeListener = null;
								mAFChange = 0;
							}
							break;
						case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
							//muteSpeech2(true);
							//mAFChange = 1;
							mAFChange = 1;
							AFChange(true);
							break;
						case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
							if (isSystemNavi) {
								switch (mSource) {
									case 0x01://radio
										break;
									case 0x03://music
										mTW.write(0x9e03, 7);
										break;
									case 0x04:
										mTW.write(0x9e04, 7);
										break;
									case 0x08://bt
										mTW.write(0x9e08, 7);
										break;
									case 0x09://video
										mTW.write(0x9e09, 7);
										break;
								}
								mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/misc/navi 0");
							}
							break;
					}
				}
			};
		}
		if (mAFChange == 1) {//avoid miss AudioManager cmd
			//muteSpeech2(false);
		}
		mAudioManager.requestAudioFocus(mAFChangeListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
	}

	private void muteRadio(boolean is) {
		if (dspCode == 3) {
			if (is) {
				switch (mSource) {
					case 0x01:
					case 0x0c:
						mTW.write(0x9f1a, 1, 0, "tinymix 8 0");//fm in off
						mTW.write(0x9f1a, 1, 0, "tinymix 12 0");
						break;
				}
			} else {
				switch (mSource) {
					case 0x01:
					case 0x0c:
						mTW.write(0x9f1a, 1, 0, "tinymix 8 1");//fm in on
						mTW.write(0x9f1a, 1, 0, "tinymix 12 1");
						break;
				}
			}
		}
	}

	//kaicer add for penghui
	private void audioPlaypause(boolean is) {
		if (isSpeechMute) return;
		if (oem == 0x0023) {
			if (mSource == 0x03) {
				if (!is) {
					if (isMusicPlaying) {
						mTW.write(0x9e03, 5);//play
						isMusicPlaying = false;
					}
				} else {
					if (!isMusicPlaying && Settings.System.getInt(getContentResolver(), "ISMusicPLAYING", 0) == 0) {
						isMusicPlaying = true;
					}
					mTW.write(0x9e03, 6);//pause
				}
			} else if (mSource == 0x09) {
				if (!is) {
					mTW.write(0x9e09, 5);
				} else {
					mTW.write(0x9e09, 6);
				}
			} else {
				if (is)
					InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PAUSE, 0);
				else
					InteractionController.sendKey(KeyEvent.KEYCODE_MEDIA_PLAY, 0);
			}
		}
	}

	private void muteSpdif(boolean is) {
		if ((oem == 0x0023) && (SystemProperties.getInt("persist.spdif.out", 1) == 1)) {
			if ((mSource == 0x01)
					|| (mSource == 0x02)
					|| (mSource == 0x04)
					|| (mSource == 0x05)
					|| (mSource == 0x07)
					|| (((mConfig & 0x04) == 0x04) && (mSource == 0x08))
			) {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 0");
			} else {
				if (is)
					mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 0");
				else
					mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 1");
			}
		}
		audioPlaypause(is);
	}

	private ComponentName getTA() {
		try {
			return mActivityManager.getRunningTasks(1).get(0).topActivity;
		} catch (Exception e) {
		}
		return null;
	}

	private boolean isMute = false;

	private void muteSpdif2(boolean is) {
		if ((oem == 0x0023) && (SystemProperties.getInt("persist.spdif.out", 1) == 1)) {
			if ((mSource == 0x01)
					|| (mSource == 0x02)
					|| (mSource == 0x04)
					|| (mSource == 0x05)
					|| (mSource == 0x07)
					|| (((mConfig & 0x04) == 0x04) && (mSource == 0x08))
			) {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 0");
			} else {
				mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/tw/gtp/spdifstate 1");
			}
		}
	}

	private void muteMusic(boolean is) {
		if (isMute != is) {
			isMute = is;
			mAudioManager.setStreamMute(AudioManager.STREAM_MUSIC, is);
			mAudioManager.setStreamMute(AudioManager.STREAM_NOTIFICATION, is);
			muteRadio(is);
			muteSpdif(is);
			muteNavi();
			Timber.d("muteMusic=" + is);
		}
	}

	private void muteNavi() {
		if (!isMute) {
			if (isNavi) {
				mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, mMusicNavi, 0);
				if ((mMusicNavi / 3) == 0)
					muteRadio(true);
				else
					mTW.write(0x9f1a, 1, 0, "tinymix 3 " + mMusicNavi / 3);
			} else {
				mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, mMusic, 0);
				muteRadio(false);
				mTW.write(0x9f1a, 1, 0, "tinymix 3 " + mMusic / 3);
			}
			muteSpdif2(isNavi);
			//Log.d(TAG, "muteNavi=" + isNavi+" mMusicNavi:"+mMusicNavi+" mMusic:"+mMusic);
		}
	}

	private void openGps() {
		int cMode = Settings.Secure.getInt(getContentResolver(),
				Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF);
		if (cMode != Settings.Secure.LOCATION_MODE_HIGH_ACCURACY && cMode != Settings.Secure.LOCATION_MODE_SENSORS_ONLY) {
			int mode = Settings.Secure.LOCATION_MODE_HIGH_ACCURACY;
			Intent intent = new Intent(MODE_CHANGING_ACTION);
			intent.putExtra(NEW_MODE_KEY, mode);
			sendBroadcast(intent,
					android.Manifest.permission.WRITE_SECURE_SETTINGS);
			Settings.Secure.putInt(getContentResolver(),
					Settings.Secure.LOCATION_MODE, mode);
		}
	}

	private void killRecentTasks(boolean keepForground,boolean firstBoot) {
		BufferedReader brCustomPip = null;
		String pckCustomPip = null;
		try {
			brCustomPip = new BufferedReader(new FileReader("/data/tw/custom_pip_app_name"));
			pckCustomPip = brCustomPip.readLine();
		} catch (Exception e) {
		} finally {
			if (brCustomPip != null) {
				try {
					brCustomPip.close();
					brCustomPip = null;
				} catch (Exception e) {
				}
			}
		}
		if (homeInfo == null) {
			homeInfo = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).resolveActivityInfo(getPackageManager(), 0);
		}
		final List<ActivityManager.RecentTaskInfo> recentTasks = mActivityManager.getRecentTasks(64, ActivityManager.RECENT_IGNORE_UNAVAILABLE);
		if (recentTasks != null) for (ActivityManager.RecentTaskInfo recentInfo : recentTasks) {
			try {
				Intent intent = new Intent(recentInfo.baseIntent);
				ComponentName component = intent.getComponent();
				String packageName = component.getPackageName();
				if ("com.android.systemui".equals(packageName)
						|| "com.android.launcher".equals(packageName)
						|| "com.tw.service".equals(packageName)
						|| "com.tw.dsphelper".equals(packageName)
						|| "com.tw.cphelper".equals(packageName)
						|| "com.tw.overscan".equals(packageName)
						|| "com.tw.phfcam".equals(packageName)
						|| "com.percherry.roundadas".equals(packageName)
						|| "com.baony.tw360".equals(packageName)
						|| "cn.cardoor.zt360".equals(packageName)
						|| "com.megaview.avm".equals(packageName)
						|| "com.softwinner.dvr".equals(packageName)
						|| "com.atelectronic.atavm3d".equals(packageName)
						|| "com.dofun.overseasvariety".equals(packageName)
						|| "com.dofun.variety".equals(packageName)
						|| "com.dofun.tpms".equals(packageName)
						|| "com.chs.mt.hh_dbs460_carplay".equals(packageName)
						|| "com.chs.mt.hh_dbp810_carplay_usb".equals(packageName)
						|| "com.chs.mthh.hh_dbp810_carplay_usb1".equals(packageName)
						|| "com.example.ph360panramic".equals(packageName)
						|| "com.aispeech.aios".equals(packageName)
						|| "com.dofun.aios.voice".equals(packageName)
						|| "com.dofun.overseasvoice".equals(packageName)
						|| "com.aispeech.lyra.daemon".equals(packageName)
						|| "com.aispeech.lyra.view".equals(packageName)
						|| "com.dofun.bridge".equals(packageName)
						|| "com.tw.color".equals(packageName)
						|| "org.xbmc.kodi".equals(packageName)
						|| "com.vn.zestech.mapviet.tracking".equals(packageName)
						|| "com.dogen.usbcameradogen".equals(packageName)
						|| "com.tw.caratinfo".equals(packageName)
						|| "com.hooshafzar.uart".equals(packageName) //rayan
						|| "com.hooshafzar.fp".equals(packageName) //rayan
						|| "com.hooshafzar.shahinlockscreen".equals(packageName) //rayan
//						|| "org.rajman.neshan.traffic.tehran.navigator".equals(packageName)//rayan
						|| "com.google.android.apps.maps".equals(packageName)//rayan
						|| packageName.startsWith("com.iflytek.inputmethod")
						|| packageName.startsWith("com.sohu.inputmethod")
						|| packageName.startsWith("com.tencent.qqpinyin")
						|| (homeInfo != null
						&& homeInfo.packageName.equals(packageName)
						&& homeInfo.name.equals(component.getClassName())
						|| TextUtils.equals(pckCustomPip, packageName))) {
					continue;
				}

				if(!firstBoot && packageName.contains("org.rajman.neshan.traffic.tehran.navigator")){//rayan
					continue;
				}
//				if(keepForground && packageName.contains(getTopApplication(this))){//rayan
//					continue;
//				}
				Timber.d("killRecentTasks=" + packageName);
				mActivityManager.getService().removeTask(recentInfo.persistentId);
			} catch (Exception e) {
				Timber.d("error:" + e);
			}
		}
	}

	private boolean isNavi = false;

	private void killRecentTasks(String _packageName, boolean keepForground,boolean firstBoot) {
		if (homeInfo == null) {
			homeInfo = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).resolveActivityInfo(getPackageManager(), 0);
		}
		final List<ActivityManager.RecentTaskInfo> recentTasks = mActivityManager.getRecentTasks(64, ActivityManager.RECENT_IGNORE_UNAVAILABLE);
		List<ActivityManager.RecentTaskInfo> _recentTasks = new ArrayList<ActivityManager.RecentTaskInfo>();
		if (recentTasks != null) for (ActivityManager.RecentTaskInfo recentInfo : recentTasks) {
			try {
				Intent intent = new Intent(recentInfo.baseIntent);
				ComponentName component = intent.getComponent();
				String packageName = component.getPackageName();
				if ("com.android.systemui".equals(packageName)
						|| "com.android.launcher".equals(packageName)
						|| "com.tw.service".equals(packageName)
						|| "com.tw.dsphelper".equals(packageName)
						|| "com.tw.cphelper".equals(packageName)
						|| "com.tw.overscan".equals(packageName)
						|| "com.tw.phfcam".equals(packageName)
						|| "com.percherry.roundadas".equals(packageName)
						|| "com.baony.tw360".equals(packageName)
						|| "cn.cardoor.zt360".equals(packageName)
						|| "com.megaview.avm".equals(packageName)
						|| "com.softwinner.dvr".equals(packageName)
						|| "com.atelectronic.atavm3d".equals(packageName)
						|| "com.dofun.overseasvariety".equals(packageName)
						|| "com.dofun.variety".equals(packageName)
						|| "com.dofun.tpms".equals(packageName)
						|| "com.chs.mt.hh_dbs460_carplay".equals(packageName)
						|| "com.chs.mt.hh_dbp810_carplay_usb".equals(packageName)
						|| "com.chs.mthh.hh_dbp810_carplay_usb1".equals(packageName)
						|| "com.example.ph360panramic".equals(packageName)
						|| "com.aispeech.aios".equals(packageName)
						|| "com.dofun.aios.voice".equals(packageName)
						|| "com.dofun.overseasvoice".equals(packageName)
						|| "com.aispeech.lyra.daemon".equals(packageName)
						|| "com.aispeech.lyra.view".equals(packageName)
						|| "com.dofun.bridge".equals(packageName)
						|| "com.tw.color".equals(packageName)
						|| "org.xbmc.kodi".equals(packageName)
						|| "com.vn.zestech.mapviet.tracking".equals(packageName)
						|| "com.dogen.usbcameradogen".equals(packageName)
						|| "com.tw.caratinfo".equals(packageName)
						|| "com.hooshafzar.uart".equals(packageName) //rayan
						|| "com.hooshafzar.fp".equals(packageName) //rayan
						|| "com.hooshafzar.shahinlockscreen".equals(packageName) //rayan
//						|| "org.rajman.neshan.traffic.tehran.navigator".equals(packageName)//rayan
						|| "com.google.android.apps.maps".equals(packageName)//rayan
						|| packageName.startsWith("com.iflytek.inputmethod")
						|| packageName.startsWith("com.sohu.inputmethod")
						|| packageName.startsWith("com.tencent.qqpinyin")
						|| (homeInfo != null
						&& homeInfo.packageName.equals(packageName)
						&& homeInfo.name.equals(component.getClassName()))) {
					continue;
				}

				if(!firstBoot && packageName.contains("org.rajman.neshan.traffic.tehran.navigator")){//rayan
					continue;
				}
//				if(keepForground && packageName.contains(getTopApplication(this))){//rayan
//					continue;
//				}
				if (packageName.equals(_packageName)) {
					Timber.d("_recentTasks.add=" + packageName);
					_recentTasks.add(recentInfo);
				}
			} catch (Exception e) {
				Timber.d("error:" + e);
			}
		}
		if (_recentTasks.size() > 0) {
			for (ActivityManager.RecentTaskInfo recentInfo : _recentTasks) {
				try {
					mActivityManager.getService().removeTask(recentInfo.persistentId);
					Timber.d("removeTask=" + _packageName);
				} catch (Exception e) {
				}
			}
		} else {
			Timber.d("killRecentTasks=" + _packageName);
			mActivityManager.forceStopPackage(_packageName);
		}
	}

	private void postAirChanged(int what, int arg1, int arg2, byte[] obj) {
//		if(!isAir) mAirPanel.postAirChanged(what, arg1, arg2, obj);
	}

	private static final String MODE_CHANGING_ACTION = "com.android.settings.location.MODE_CHANGING";
	private static final String NEW_MODE_KEY = "NEW_MODE";

	private void closeGps() {
		int mode = Settings.Secure.LOCATION_MODE_OFF;
		Intent intent = new Intent(MODE_CHANGING_ACTION);
		intent.putExtra(NEW_MODE_KEY, mode);
		sendBroadcast(intent,
				android.Manifest.permission.WRITE_SECURE_SETTINGS);
		Settings.Secure.putInt(getContentResolver(),
				Settings.Secure.LOCATION_MODE, mode);
	}

	private void killPackages(boolean keepForground,boolean firstBoot) {
		List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
		if (pkgList != null) for (PackageInfo pkg : pkgList) {
			try {
				String packageName = pkg.packageName;
				if ((pkg.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
					if ("com.aispeech.aios".equals(packageName)
							|| "com.dofun.aios.voice".equals(packageName)
							|| "com.dofun.overseasvoice".equals(packageName)
							|| "com.tw.ac".equals(packageName)
							|| "com.tw.car".equals(packageName)
							|| "com.tw.canuart".equals(packageName)
							|| "com.aispeech.lyra.daemon".equals(packageName)
							|| "com.aispeech.lyra.view".equals(packageName)
							|| "com.dofun.bridge".equals(packageName)
							|| "com.tw.color".equals(packageName)
							|| "com.percherry.roundadas".equals(packageName)
							|| "com.baony.tw360".equals(packageName)
							|| "cn.cardoor.zt360".equals(packageName)
							|| "com.megaview.avm".equals(packageName)
							|| "com.softwinner.dvr".equals(packageName)
							|| "com.atelectronic.atavm3d".equals(packageName)
							|| "com.dofun.overseasvariety".equals(packageName)
							|| "com.dofun.variety".equals(packageName)
							|| "com.dofun.tpms".equals(packageName)
							|| "com.vn.zestech.mapviet.tracking".equals(packageName)
							|| "com.dogen.usbcameradogen".equals(packageName)
							|| "com.tw.caratinfo".equals(packageName)
							|| "com.tw.canuart_track".equals(packageName)
							|| "com.t3go.adriver".equals(packageName)
							|| packageName.startsWith("com.iflytek.inputmethod")
							|| packageName.startsWith("com.sohu.inputmethod")
							|| packageName.startsWith("com.tencent.qqpinyin")
							|| "com.chs.mt.hh_dbs460_carplay".equals(packageName)
							|| "com.chs.mt.hh_dbp810_carplay_usb".equals(packageName)
							|| "com.chs.mthh.hh_dbp810_carplay_usb1".equals(packageName)
							|| "com.example.ph360panramic".equals(packageName)) {
						//|| Settings.System.getString(getContentResolver(), "SYSTEM_WALLPAPER").equals(packageName)){
						continue;
					}
				} else {
					if ("android".equals(packageName) || "android.ext.services".equals(packageName)) {
						continue;
					} else if (!lowMem && packageName.startsWith("com.google.android.")) {
						if ("com.google.android.webview".equals(packageName)
								|| "com.google.android.gsf".equals(packageName)
								|| "com.google.android.gms".equals(packageName)) {
							continue;
						}
					} else if (packageName.startsWith("com.android.")) {
						if (!("com.android.smspush".equals(packageName)
								|| "com.android.email".equals(packageName)
								|| "com.android.exchange".equals(packageName)
								|| "com.android.mms".equals(packageName)
								|| "com.android.settings".equals(packageName)
								|| "com.android.chrome".equals(packageName)
								|| "com.android.browser".equals(packageName))) {
							continue;
						}
					} else if (packageName.startsWith("com.tw.")) {
						if ("com.tw.service".equals(packageName)
								|| "com.tw.dsphelper".equals(packageName)
								|| "com.tw.cphelper".equals(packageName)
								|| "com.tw.overscan".equals(packageName)
								|| "com.tw.phfcam".equals(packageName)
								|| "com.tw.bt".equals(packageName)
								|| "com.tw.color".equals(packageName)
								|| "com.tw.core".equals(packageName)
								|| "com.tw.caratinfo".equals(packageName)
								|| "com.tw.driving".equals(packageName)) {
							continue;
						}
					} else {
						if ("com.percherry.roundadas".equals(packageName)
								|| "com.baony.tw360".equals(packageName)
								|| "cn.cardoor.zt360".equals(packageName)
								|| "com.megaview.avm".equals(packageName)
								|| "com.softwinner.dvr".equals(packageName)
								|| "com.atelectronic.atavm3d".equals(packageName)
								|| "com.dofun.overseasvariety".equals(packageName)
								|| "com.dofun.variety".equals(packageName)
								|| "com.abupdate.fota_demo_iot".equals(packageName)
								|| "com.vn.zestech.mapviet.tracking".equals(packageName)
								|| "com.dogen.usbcameradogen".equals(packageName)
								|| "com.t3go.adriver".equals(packageName)
								|| packageName.startsWith("com.iflytek.inputmethod")
								|| packageName.startsWith("com.sohu.inputmethod")
								|| packageName.startsWith("com.tencent.qqpinyin")
								|| "org.xbmc.kodi".equals(packageName)) {
							continue;
						}
					}
				}
				if (packageName.equals("cn.kuwo.kwmusiccar")) continue;
				if (packageName.equals("com.tw.service") || packageName.equals("com.rayan.rayanquickbase3") || packageName.equals("com.hooshafzar.launcher2") || packageName.equals("com.hooshafzar.uart") || packageName.equals("com.hooshafzar.fp") || packageName.equals("com.hooshafzar.shahinlockscreen"))
					continue;
				if (!firstBoot && (packageName.equals("org.rajman.neshan.traffic.tehran.navigator") || packageName.equals("com.google.android.apps.maps")))
					continue;

//				if(keepForground && packageName.contains(getTopApplication(this))){//rayan
//					continue;
//				}
				Timber.d("killPackages3=" + packageName);
				mActivityManager.forceStopPackage(packageName);
			} catch (Exception e) {
				Timber.d("error:" + e);
			}
		}
	}

	private ActivityInfo homeInfo = null;

	private void preSleep() {
		mSource = sleepSource;
		mCall = 0;
		mActivity = 0;
		if ((sleepPath != null) && sleepPath.startsWith("/mnt/sdcard"))
			mMediaScanCount = 1;
		else
			mMediaScanCount = 0;
		isMute = false;
	}

	private void preinstall() {
		if (!new File(PREINSTALL).exists()) {
			Timber.d(PREINSTALL);
			mTW.write(0x9f1a, 3, 0, "touch " + PREINSTALL);
			if (new File("/data/media/0/0").exists()) {
				Timber.d("/data/media");
				mTW.write(0x9f1a, 3, 0, "mv /data/media/0 /data/media/1");
				mTW.write(0x9f1a, 3, 0, "mv /data/media/1/0 /data/media/");
				mTW.write(0x9f1a, 3, 0, "rm -r /data/media/1");
			}
			//parseCfg("/sdcard/.Tcfg", "t5q.cfg");
			restoreFactoryImport();
			if (isZsender || isCsender)
				setWifiApBand5G();
			mHandler.sendEmptyMessageDelayed(PREINSTALL_START, 2000);
			new Thread(new Runnable() {
				@Override
				public void run() {
					try {
						File[] apks = new File("/sdcard/CarChooseAPK").listFiles(new FileFilter() {
							@Override
							public boolean accept(File f) {
								String n = f.getName();
                                return f.isFile() && !n.startsWith("vmd") && n.endsWith(".apk") && !n.endsWith(".tmp.apk");
                            }
						});
						if (apks != null) {
							for (File apk : apks) {
								mTW.write(0x9f1a, 1, 0, "/system/bin/pm install " + apk.getAbsolutePath());
							}
							mHandler.postDelayed(new Runnable() {
								@Override
								public void run() {
									startServiceAPK("com.tw.car", "com.tw.car.permission.PermissionService");
								}
							}, 5000);

							mHandler.postDelayed(new Runnable() {
								@Override
								public void run() {
									startServiceAPK("com.tw.ac", "com.tw.ac.AirService");
									startServiceAPK("com.tw.car", "com.tw.car.CarService");
									startServiceAPK("com.tw.canuart", "com.tw.canuart.MainService");
								}
							}, 7000);
						}
					} catch (Exception e) {
					}
					try {
						File[] apks = new File("/sdcard/.apk").listFiles(new FileFilter() {
							@Override
							public boolean accept(File f) {
								String n = f.getName();
                                return f.isFile() && !n.startsWith("vmd") && n.endsWith(".apk") && !n.endsWith(".tmp.apk");
                            }
						});
						if (apks != null) {
							for (File apk : apks) {
								mTW.write(0x9f1a, 1, 0, "/system/bin/pm install " + apk.getAbsolutePath());
							}
						}
					} catch (Exception e) {
					}
					mTW.write(0x9f1a, 3, 0, "mount -t vfat /dev/block/by-name/bootloader /bootloader");
					//mTW.write(0x9f1a, 3, 0, "cp /bootloader/bootanimation.zip /data/local/bootanimation.zip");
					//mTW.write(0x9f1a, 3, 0, "chmod 755 /data/local/bootanimation.zip");
					mTW.write(0x9f1a, 3, 0, "cp /bootloader/.VersionSettings /sdcard/.VersionSettings");
					mTW.write(0x9f1a, 3, 0, "umount /bootloader");
					mTW.write(0x9f1a, 3, 0, "touch " + PREINSTALL);
					checkVersion();
					isPrestallFinished = true;
					mHandler.sendEmptyMessageDelayed(PREINSTALL_COMPLETE, 2000);
				}
			}).start();
		} else {
			checkVersion();
			isPrestallFinished = true;
			if (Settings.System.getInt(getContentResolver(), "RestoreFactoryImportState", -1) == 0) {//0表示恢复出厂设置起来导入过程被中断  -1没使用过，1导入成功
				restoreFactoryImport();
			} else {
				//需要把禁用apk安装器的方式放到此处，不然会影响恢复出厂设置起来恢复配置数据，禁用方式会杀掉车载设置，导致导入过程中断
				//mHandler.sendEmptyMessageDelayed(START_CHANGE_TPMS, 3 * 1000);
				//mHandler.sendEmptyMessageDelayed(START_CHANGE_WHEEL, 3 * 1000);
				//mHandler.sendEmptyMessageDelayed(START_CHANGE_INSTALL_APK, 3 * 1000);
			}
		}
		checkDDRFreq();
	}

	private void restoreFactoryImport() {
		try {
			if (!new File("/sdcard/.Tcfg").exists()) {
				return;
			}
			mHandler.postDelayed(new Runnable() {

				@Override
				public void run() {
					Intent it = new Intent();
					it.setComponent(new ComponentName("com.dofun.carsetting", "com.dofun.carsetting.config.ConfigService"));
					it.putExtra("carsetting.fragment", "factoryFragment");
					it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_TASK_ON_HOME);
					it.putExtra("cmd", AUTO_IMPORT_CFG);
					it.putExtra("path", "/sdcard/.Tcfg");
					it.putExtra("isRestoreFactoryImport", true);
					startService(it);
				}
			}, 1000);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private boolean isAirplaneModeOn() {
        return Settings.Global.getString(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON).equals("1");
    }

	private void postSleep() {
		preSleep();
		isSystemNavi = SystemProperties.getInt("persist.systemnavi", 0) != 0;
		mAudioManager.setStreamMute(AudioManager.STREAM_MUSIC, false);
		mAudioManager.setStreamMute(AudioManager.STREAM_NOTIFICATION, false);
		mAudioManager.setStreamMute(AudioManager.STREAM_VOICE_CALL, false);
		isStartRecorder = Settings.System.getInt(getContentResolver(), "SYSTEM_RECORDER", 0) == 1;
		isStartNavi = Settings.System.getInt(getContentResolver(), "SYSTEM_NAVI2", 0) != 0;
		isDoor = Settings.System.getInt(getContentResolver(), "SYSTEM_DOOR2", 0) != 0;
		//if(new File("/mnt/sdcard").canRead()) sendMedia(Intent.ACTION_MEDIA_UNMOUNTED, "file:///mnt/sdcard");
		//if(new File("/mnt/sdcard").canRead()) sendMedia(Intent.ACTION_MEDIA_MOUNTED, "file:///mnt/sdcard");

		mTW.write(0x9e10, 1);
		mTW.write(0x0202, 0x03);
		mHandler.postDelayed(new Runnable() {
			@Override
			public void run() {
				mTW.write(0x0301, 0xff);
			}
		}, 4000);
	}

	private final String PREINSTALL = "/data/preinstall";

	private void setAirplaneModeOn(boolean on) {
		int airplanemode = Settings.Global.getInt(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0);
		Timber.d("setAirplaneModeOn:" + on + " AIRPLANE_MODE_ON:" + airplanemode);
		if (on) {
			if (airplanemode == 0) {
				Settings.Global.putInt(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 1);
				Intent intent = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
				sendBroadcast(intent);
			}
		} else {
			if (airplanemode == 1) {
				Settings.Global.putInt(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0);
				Intent intent = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
				sendBroadcast(intent);
			}
		}
	}

	private boolean isWifiOn() {
		return ((WifiManager) getSystemService(WIFI_SERVICE)).isWifiEnabled();
	}

	private void setWifi(boolean on) {
		((WifiManager) getSystemService(WIFI_SERVICE)).setWifiEnabled(on);
		if (on) {
			mHandler.postDelayed(new Runnable() {
				@Override
				public void run() {
					startWifiScan();
				}
			}, 5000);
		}
	}

	private void startWifiScan() {
		if (isWifiOn())
			((WifiManager) getSystemService(WIFI_SERVICE)).startScan();
	}

	private boolean isWifiApOn() {
		return ((WifiManager) getSystemService(WIFI_SERVICE)).isWifiApEnabled();
	}

	private void setWifiAp(boolean on) {
		//WifiManager wifi = (WifiManager)getSystemService(WIFI_SERVICE);
		//WifiConfiguration wifiConfig = wifi.getWifiApConfiguration();
		//wifi.setWifiApEnabled(wifiConfig, on);
		if (!on)
			((ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).stopTethering(0);
	}

	private boolean isWifiWakeupOn() {
//		return Settings.Global.getInt(getContentResolver(),Settings.Global.WIFI_WAKEUP_ENABLED, 0) == 1;
		return false;
	}

	private boolean isWifiScanOn() {
//		return Settings.Global.getInt(getContentResolver(),Settings.Global.WIFI_SCAN_ALWAYS_AVAILABLE, 0) == 1;
		return false;
	}

	private void setWifiApBand5G() {
		WifiManager mWifiM = (WifiManager) getSystemService(WIFI_SERVICE);
		WifiConfiguration apconfig = mWifiM.getWifiApConfiguration();
		apconfig.apBand = 1;
		mWifiM.setWifiApConfiguration(apconfig);
	}

	private void showLog(String str) {
		if (showLog) {
			Timber.d(str);
		}
	}

	private void setWifiWakeup(boolean on) {
//    	Settings.Global.putInt(getContentResolver(), Settings.Global.WIFI_WAKEUP_ENABLED, on ? 1 : 0);
	}

	private void initWindow() {
		ytbWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
		ytbLayoutParams = new LayoutParams(
				LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, 1, 0,
				LayoutParams.TYPE_PHONE,
				LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCHABLE,
				PixelFormat.RGBA_8888);
		ytbLayoutParams.gravity = Gravity.BOTTOM;
		warningView = ((LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.window_warning, null);
	}

	private void setWifiScan(boolean on) {
//    	Settings.Global.putInt(getContentResolver(), Settings.Global.WIFI_SCAN_ALWAYS_AVAILABLE, on ? 1 : 0);
	}

	private void onBack() {
		new Thread() {
			public void run() {
				try {
					Instrumentation inst = new Instrumentation();
					inst.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
				} catch (Exception e) {
				}
			}

        }.start();
	}

	boolean showLog = true;

	private String getSleepPath() {
		String vpath = null;
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader("/data/tw/music"));
				vpath = br.readLine();
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {
		}
		return vpath;
	}

	private WindowManager ytbWindowManager;
	private LayoutParams ytbLayoutParams;
	private static final int YOUTUBE = 9999;
	public static final int RETURN_BRAKE = 0x0205;
	private boolean mBrake;
	private final boolean windowWaning = false;
	private View warningView;

	private void setResumeMusic(int delaytime) {
		if (sleepSource == 0x03) {
			isMusicResume = true;
			if (sleepPath == null) sleepPath = getSleepPath();
			if ((sleepPath != null) && sleepPath.startsWith("/mnt/sdcard")) {
				startResumeMusic("/mnt/sdcard", 500);
			} else {/*
				mHandler.postDelayed(new Runnable() {
					@Override
					public void run() {
						isMusicResume = false;
						Timber.d("isMusicResume false");
					}
				}, delaytime);*/
			}
		}
	}

	private void startResumeMusic(String path, int delaytime) {
//		if (isMusicResume) {
//			if ((sleepPath != null) && sleepPath.startsWith(path)) {
//				isMusicResume = false;
//				mHandler.postDelayed(new Runnable() {
//					@Override
//					public void run() {
//						Log.d(TAG, "startResumeMusic:" + mActivity + " sleepSource:" + sleepSource + " mSource:" + mSource + " mMediaScanCount:" + mMediaScanCount);
//						if ((sleepSource == 0x03 || mSource == 0x03) && (mMediaScanCount > 0))
//							startServiceAPK("com.tw.music", "com.tw.music.MusicService", "resume");
//					}
//				}, delaytime);
//			}
//		}
	}

	private boolean CheckAppRunning(String packname) {
		if (packname.equals("")) return false;
		List<RunningTaskInfo> list = mActivityManager.getRunningTasks(64);
		for (RunningTaskInfo info : list) {
			if (info.topActivity.getPackageName().equals(packname) || info.baseActivity.getPackageName().equals(packname))
				return true;
		}
		return false;
	}

	private boolean startChange360(int mode, int keytype) {
		if ((TWTW.mTvdtype != 0) && (TWTW.mTvdtype < 4)) return false;//not 360
		ComponentName cn = getTA();
		if ((cn != null) && (cn.getPackageName() != null)) {
			if (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360) {
				if (cn.getPackageName().equals("com.percherry.roundadas")
						|| cn.getPackageName().equals("com.baony.tw360")
						|| cn.getPackageName().equals("cn.cardoor.zt360")
						|| cn.getPackageName().equals("com.softwinner.dvr")
						|| cn.getPackageName().equals("com.atelectronic.atavm3d")
						|| cn.getPackageName().equals("com.megaview.avm")
				) {
					if (m360TopActivity != null) {
						if (cn.getPackageName().equals("com.baony.tw360")
								|| cn.getPackageName().equals("cn.cardoor.zt360")
								|| cn.getPackageName().equals("com.atelectronic.atavm3d")
								|| cn.getPackageName().equals("com.megaview.avm")
						) {
							send360ViewMode("close360");
						} else {
							Intent it = new Intent();
							it.setComponent(m360TopActivity);
							it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
							startActivity(it);
						}
					}
					return true;
				} else if ((mode == 0) || (mode == 1) && (keytype == 2)) {
					start360Activity(false);
					return true;
				}
			}
		}
		return false;
	}

	private void startServiceAPK(String pkg, String cls) {
		try {
			Intent it = new Intent();
			it.setComponent(new ComponentName(pkg, cls));
			startService(it);
		} catch (Exception e) {
		}
	}

	private void startServiceAPK(String pkg, String cls, String cmd) {
		try {
			Intent it = new Intent();
			it.setComponent(new ComponentName(pkg, cls));
			it.putExtra("cmd", cmd);
			startService(it);
		} catch (Exception e) {
		}
	}

	private boolean check360notRunning() {
		if (!isStart360) return true;
		if (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360) {
            return (isRoundadas && (!CheckAppRunning("com.percherry.roundadas")))
                    || (isBaony && (!CheckAppRunning("com.baony.tw360")))
                    || (isZt360 && (!CheckAppRunning("cn.cardoor.zt360")))
                    || (isTWDvr && (!CheckAppRunning("com.softwinner.dvr")))
                    || (isAt360 && (!CheckAppRunning("com.atelectronic.atavm3d")))
                    || (isLd360 && (!CheckAppRunning("com.megaview.avm")));
		}
		return false;
	}

	private boolean check360isnotTop() {
		ComponentName cn = getTA();
		if (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360) {
			if ((cn != null) && (cn.getPackageName() != null)) {
                return (isRoundadas && (!cn.getPackageName().equals("com.percherry.roundadas")))
                        || (isBaony && (!cn.getPackageName().equals("com.baony.tw360")))
                        || (isZt360 && (!cn.getPackageName().equals("cn.cardoor.zt360")))
                        || (isTWDvr && (!cn.getPackageName().equals("com.softwinner.dvr")))
                        || (isAt360 && (!cn.getPackageName().equals("com.atelectronic.atavm3d")))
                        || (isLd360 && (!cn.getPackageName().equals("com.megaview.avm")));
			}
		}
		return false;
	}

	private void send360ViewMode(String viewmode) {
		if (!isTvd360()) return;//not 360
		if (!viewmode.equals("close360")) {
			if (check360notRunning())
				start360Activity(false);
		}
		sendBroadcastAsUser(new Intent("com.percherry.roundadas.LOOK_AROUND_360_SPEECH").putExtra("audioControl", viewmode), UserHandle.ALL);
	}

	private void send360ACC(int on) {
		if (!isTvd360()) return;//not 360
		if (on == 0)
			isStart360 = false;
		sendBroadcastAsUser(new Intent("com.percherry.roundadas.LOOK_AROUND_3D_POWER").putExtra("acc", on), UserHandle.ALL);
		Timber.d("-send360ACC");
	}

	/*
	private boolean appInstalled(String packageName) {
		List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
        if (pkgList != null) {
            for (int i = 0; i < pkgList.size(); i++) {
                String package_name = pkgList.get(i).packageName;
                if (package_name.equals(packageName)) {
                    return true;
                }
            }
        }
        return false;
    }
*/
	private void app360Installed() {
		/*List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
        if (pkgList != null) {
            for (int i = 0; i < pkgList.size(); i++) {
                String package_name = pkgList.get(i).packageName;
				Timber.i("   package_name  "+package_name);
                if (package_name.equals("com.percherry.roundadas")) {
					isRoundadas = true;
                    return;
                }else if (package_name.equals("com.baony.tw360")) {
					isBaony = true;
                    return;
                }else if (package_name.equals("cn.cardoor.zt360")) {
					isZt360 = true;
                    return;
                }else if (package_name.equals("com.softwinner.dvr")) {
					isTWDvr = true;
                    return;
                }else if (package_name.equals("com.atelectronic.atavm3d")) {
					isAt360 = true;
                    return;
                }else if (package_name.equals("com.megaview.avm")) {
					isLd360 = true;
                    return;
                }
            }
        }*/
		isBaony = getAppState("com.baony.tw360");
		isRoundadas = getAppState("com.percherry.roundadas");
		isZt360 = getAppState("cn.cardoor.zt360");
		isTWDvr = getAppState("com.softwinner.dvr");
		isAt360 = getAppState("com.atelectronic.atavm3d");
		isLd360 = getAppState("com.megaview.avm");
		Timber.d("app360Installed isBaony:" + isBaony + " isZt360:" + isZt360 + " isTWDvr:" + isTWDvr + " isLd360:" + isLd360);
	}

	private void kill360() {
		if (mActivityManager != null) {
			if (isRoundadas)
				mActivityManager.forceStopPackage("com.percherry.roundadas");
			else if (isBaony)
				mActivityManager.forceStopPackage("com.baony.tw360");
			else if (isZt360)
				mActivityManager.forceStopPackage("cn.cardoor.zt360");
			else if (isTWDvr)
				mActivityManager.forceStopPackage("com.softwinner.dvr");
			else if (isAt360)
				mActivityManager.forceStopPackage("com.atelectronic.atavm3d");
			else if (isLd360)
				mActivityManager.forceStopPackage("com.megaview.avm");
		}
	}

	private void start360Activity(boolean firststart) {
		if (mSR != 0) return;//kaicer add 20210223
		if (!isTvd360()) return;//not 360
		if (isStart360 && firststart) return;//kaicer add 20211018
		if ((getStart360() != 1) && (mTW != null) && (!isTWDvr))
			mTW.write(0x9f1a, 1, 0, "rwrite /sys/class/car_reverse/start360 1");
		if (isRoundadas) {
			m360TopActivity = getTA();
			Timber.d("start360 roundadas");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("com.percherry.roundadas");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		} else if (isBaony) {
			m360TopActivity = getTA();
			Timber.d("start360 baony");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("com.baony.tw360");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		} else if (isZt360) {
			m360TopActivity = getTA();
			Timber.d("start360 zt360");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("cn.cardoor.zt360");
				it.putExtra("launch_type", "system");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		} else if (isTWDvr) {
			m360TopActivity = getTA();
			Timber.d("start360 twdvr");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("com.softwinner.dvr");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		} else if (isAt360) {
			m360TopActivity = getTA();
			Timber.d("start360 at360");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("com.atelectronic.atavm3d");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		} else if (isLd360) {
			m360TopActivity = getTA();
			Timber.d("start360 ld360");
			try {
				Intent it = getPackageManager().getLaunchIntentForPackage("com.megaview.avm");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(it);
			} catch (Exception e) {
			}
		}
		isStart360 = true;
	}

	private boolean isTvd360() {
        return (TWTW.mTvdtype == 0) || (TWTW.mTvdtype > 4);
    }

	private boolean isAutostart360() {
		if (!isTvd360()) return false;//not 360
        return (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360) && (Settings.System.getInt(getContentResolver(), "SYSTEM_360", 1) == 1);
	}

	private boolean isnotAutostart360() {
		if (!isTvd360()) return false;//not 360
        return (isRoundadas || isBaony || isZt360 || isTWDvr || isAt360 || isLd360) && (Settings.System.getInt(getContentResolver(), "SYSTEM_360", 1) != 1);
	}

	private void appOtherInstalled() {
		List<PackageInfo> pkgList = getPackageManager().getInstalledPackages(0);
		if (pkgList != null) {
			for (int i = 0; i < pkgList.size(); i++) {
				String package_name = pkgList.get(i).packageName;
				if (package_name.equals("com.tw.eq")) {
					isEQ = true;
				}/*else if (package_name.equals("com.tw.auxin")) {
                    isAUX = true;
                }else if (package_name.equals("com.tw.tv")) {
                    isTV = true;
                }*/
			}
		}
	}

	private void parseCfg(String path, String name) {
		if (!new File(path).exists()) {
			return;
		}
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader(path + "/" + name));
				String line = null;
				while ((line = br.readLine()) != null) {
					try {
						String[] l = line.split("=");
						if (!parseSettings(l[0], l[1]) && !parseSystem(l[0], l[1]) && !parseFile(l[0], path + "/" + l[1])) {
							// add other parse
						}
					} catch (Exception e) {
					}
				}
			} catch (Exception e) {
				Timber.e(e);
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private boolean parseSettings(String key, String value) {
		if (key.equals("left_right_seat")) {
			mTW.write(0x010b, 0x10, Integer.parseInt(value));
			Settings.System.putString(getContentResolver(), "LEFT_RIGHT_SEAT", value);
			return true;
		}
		return false;
	}

	private boolean parseSystem(String key, final String value) {
		try {
			if (key.equals("timezone")) {
				((AlarmManager) getSystemService(Context.ALARM_SERVICE)).setTimeZone(value);
				return true;
			} else if (key.equals("fontScale")) {
				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							IActivityManager am = ActivityManagerNative.getDefault();
							Configuration config = am.getConfiguration();
							float fontScale = Float.parseFloat(value);
							if (config.fontScale != fontScale) {
								config.fontScale = fontScale;
								am.updatePersistentConfiguration(config);
							}
						} catch (Exception e) {
						}
					}
				}).start();
				return true;
			} else if (key.equals("locale")) {
				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							IActivityManager am = ActivityManagerNative.getDefault();
							Configuration config = am.getConfiguration();
							Locale loc = Locale.forLanguageTag(value);
							LocaleList localeList = new LocaleList(loc);
							if (!config.locale.equals(loc)) {
								updateLanguage(localeList);
							}
						} catch (Exception e) {
						}
					}
				}).start();
				return true;
			}
			return false;
		} catch (Exception e) {
			return true;
		}
	}

	private boolean parseFile(String key, final String value) {
		try {
			if (key.equals("bootanimation")) {
				if (new File(value).exists()) {
					if (value.endsWith(".mp4")) {
						mTW.write(0x9f1a, 1, 0, "cp " + value + " /data/local/boot.mp4");
						mTW.write(0x9f1a, 3, 0, "cp " + value + " /sdcard/.Tcfg/");
						mTW.write(0x9f1a, 1, 0, "chown 1000.1000 /data/local/boot.mp4");
						mTW.write(0x9f1a, 3, 0, "chmod 755 /data/local/boot.mp4");
					} else {
						mTW.write(0x9f1a, 1, 0, "cp " + value + " /data/local/bootanimation.zip");
						mTW.write(0x9f1a, 3, 0, "cp " + value + " /sdcard/.Tcfg/");
						mTW.write(0x9f1a, 1, 0, "chown 1000.1000 /data/local/bootanimation.zip");
						mTW.write(0x9f1a, 3, 0, "chmod 755 /data/local/bootanimation.zip");
					}
				}
				return true;
			} else if (key.equals("bt_ini")) {
				if (new File(value).exists()) {
					String path = null;
					if (value != null && value.endsWith("BtSettings.INI")) {//IVT
						path = " /data/bluesoleil/BtSettings.INI";
					} else if (value != null && value.endsWith("bt_conf.ini")) {
						path = " /data/goc/bt_conf.ini";
					}
					if (path != null) {
						mTW.write(0x9f1a, 1, 0, "cp " + value + path);
						mTW.write(0x9f1a, 3, 0, "cp " + value + " /sdcard/.Tcfg/");
						mTW.write(0x9f1a, 1, 0, "chown 1000.1000 " + path);
						mTW.write(0x9f1a, 3, 0, "chmod 666 " + path);
					}
				}
				return true;
			}
			return false;
		} catch (Exception e) {
			Timber.e(e);
			return true;
		}
	}

	/**
	 * 获取当前栈顶的包名
	 *
	 * @return
	 */
	public String getRuningPackageName() {
		ActivityManager activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
		String runningPackage = activityManager.getRunningTasks(1).get(0).topActivity.getPackageName();
		return runningPackage;
	}

	private void copyThemeToDefaultDir() {
		try {
			File twDefaultTheme = new File("/data/tw/theme/default/");
			if (!twDefaultTheme.exists()) {
				mTW.write(0x9f1a, 1, 0, "mkdir -p " + "/data/tw/theme/default");
				mTW.write(0x9f1a, 1, 0, "mkdir -p " + "/data/tw/theme/day");
				mTW.write(0x9f1a, 1, 0, "mkdir -p " + "/data/tw/theme/night");
				mTW.write(0x9f1a, 1, 0, "chmod -R 777 /data/tw/theme");

				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							mTW.write(0x9f1a, 3, 0, "cp -rf /system/etc/theme/ /data/tw/theme/");
							mTW.write(0x9f1a, 1, 0, "chmod -R 777 /data/tw/theme");
						} catch (Exception e) {
							Timber.e("copyThemeToDefaultDir:" + e.getLocalizedMessage());
						}
					}
				}).start();
			}
			File sdcardDefaultTheme = new File("/sdcard/theme/default/Launcher/LauncherTheme.apk");
			if (!sdcardDefaultTheme.exists()) {
				mTW.write(0x9f1a, 1, 0, "mkdir -p " + "/sdcard/theme/default/");
				mTW.write(0x9f1a, 1, 0, "chmod -R 777 /sdcard/theme");
				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							mTW.write(0x9f1a, 3, 0, "cp -rf system/etc/theme/ /sdcard/theme/");
						} catch (Exception e) {
							Timber.e("copyThemeToDefaultDir:" + e.getLocalizedMessage());
						}
					}
				}).start();
			}
		} catch (Exception e) {
			// TODO: handle exception
		}

	}

	protected void updateLanguage(LocaleList locale) {
		if (locale != null) {
			try {
				Class classActivityManagerNative = Class.forName("android.app.ActivityManagerNative");
				Method getDefault = classActivityManagerNative.getDeclaredMethod("getDefault");
				Object objIActivityManager = getDefault.invoke(classActivityManagerNative);
				Class classIActivityManager = Class.forName("android.app.IActivityManager");
				Method getConfiguration = classIActivityManager.getDeclaredMethod("getConfiguration");
				Configuration config = (Configuration) getConfiguration.invoke(objIActivityManager);
				config.setLocales(locale);
				// 此处需要声明权限:android.permission.CHANGE_CONFIGURATION
				// 会重新调用 onCreate();
				Class[] clzParams = {Configuration.class};
				Method updateConfiguration = classIActivityManager.getDeclaredMethod("updatePersistentConfiguration", clzParams);
				updateConfiguration.invoke(objIActivityManager, config);
				// BackupManager.dataChanged("com.android.providers.settings");
			} catch (Exception e) {
				Timber.d("updateLanguage: " + e.getLocalizedMessage());
			}
		}
	}

	private void toDSPEQ(int dspCode) {
		if (!isEQ) return;
		switch (dspCode) {
			case 3:
				eqIsMagic = "magic".equals(SystemProperties.get("persist.sys.eqtype.2313"));
				changeEQName(true);
				break;
			case 4:
			case 5:
			case 6:
			case 7:
			case 8:
				changeEQName(false);
				break;
			default:
				changeEQName(false);
				break;
		}
	}

	private void changeEQName(boolean isNormal) {
		if (eqIsMagic) {
			isNormal = false;
		}
		ComponentName mEQComponent = new ComponentName("com.tw.eq", "com.tw.eq.EQChoiceActivity");
		ComponentName mDSPComponent = new ComponentName("com.tw.eq", "com.tw.eq.DSPActivity");
		if (mEQComponent == null || mDSPComponent == null) return;
		if (isNormal) {
			getPackageManager().setComponentEnabledSetting(mDSPComponent,
					PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
					PackageManager.DONT_KILL_APP);
			getPackageManager().setComponentEnabledSetting(mEQComponent,
					PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
					PackageManager.DONT_KILL_APP);
		} else {
			getPackageManager().setComponentEnabledSetting(mEQComponent,
					PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
					PackageManager.DONT_KILL_APP);
			getPackageManager().setComponentEnabledSetting(mDSPComponent,
					PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
					PackageManager.DONT_KILL_APP);
		}
	}

	/**
	 * swc speech press :short
	 */
	private void speechShortPress() {
		BufferedReader br = null;
		try {
			br = new BufferedReader(new FileReader("/data/tw/speech_name"));
			String packageName = br.readLine();
			String className = br.readLine();
			if (packageName.equals("com.dofun.aios.voice") || packageName.equals("com.dofun.bridge")) {
				sendBroadcast(new Intent(YZS_START));
			} else {
				Intent it = new Intent();
				if ("com.google.android.googlequicksearchbox".equals(packageName)) {
					//it.setAction("com.google.android.googlequicksearchbox.action.CLASSIC_GSA_VOICE_SEARCH");
					it.setAction(Intent.ACTION_VOICE_COMMAND);
					it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				} else {
					it.setClassName(packageName, className);
					it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				}
				startActivity(it);
			}
		} catch (Exception e) {
			String version = SystemProperties.get("ro.com.google.gmsversion");
			if (!TextUtils.isEmpty(version)) {
				Intent intent = new Intent(RecognizerIntent.ACTION_WEB_SEARCH);
//				 startActivityAsUser(intent, UserHandle.CURRENT);
			} else {
				sendBroadcast(new Intent(YZS_START));
			}
		} finally {
			try {
				if (br != null) {
					br.close();
					br = null;
				}
			} catch (Exception e2) {
				e2.printStackTrace();
			}

		}
	}

	/**
	 * swc speech prss:long
	 */
	private void speechLongPress() {
		String selectAppPackage = Settings.System.getString(getContentResolver(), "DEFAULT_PHONE_CONNECT_APP");
		Timber.e("TWService->speechLongPress:" + selectAppPackage);
		if (TextUtils.isEmpty(selectAppPackage)) {
			try {
				Intent it = new Intent();
				it.setAction("com.tw.xtsetting");
				it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				it.putExtra("carsetting.fragment", "DefaultAppSelectFragment");
				it.putExtra("default_app_choose", "CONNECT");
				startActivity(it);
			} catch (Exception e) {
				e.printStackTrace();
			}
			return;
		}
		if ("net.easyconn".equals(selectAppPackage)) {
			//TODO No interface
		} else if ("com.zjinnova.zlink".equals(selectAppPackage)) {
			sendZlinkKeyCode(1500);
		} else if ("cn.cardoor.hicar".equals(selectAppPackage)) {
			Intent intent = new Intent();
			intent.setAction("action.tw.open.hicarvoice");
			sendBroadcast(intent);
		}
	}

	/**
	 * youtube标记值
	 */
	private boolean isTopYoutube = false;

	private void sendZlinkKeyCode(int keyCode) {
		Intent intent = new Intent("com.zjinnova.zlink");
		intent.setPackage("com.zjinnova.zlink");


		Intent it = getPackageManager().getLaunchIntentForPackage("com.zjinnova.zlink");
		if (it == null || it.getComponent() == null) {
			return;
		}

		// Suding Carplay:  com.zjinnova.zlink/com.suding.speedplay.ui.MainActivity
		// ZhiJian Carplay: com.zjinnova.zlink/com.zjinnova.android.zlink.features.main.MainActivity

		ComponentName carPlayCn = it.getComponent();
		Timber.d("sendZlinkKeyCode: carPlayCn:" + carPlayCn + " keyCode:" + keyCode);
		if (TextUtils.equals(carPlayCn.getClassName(), "com.suding.speedplay.ui.MainActivity")) {
			ComponentName targetCn = new ComponentName("com.zjinnova.zlink", "com.texustek.speedplay.broadcast.VendorBroadcastReceiver");
			intent.setComponent(targetCn);
		}

		Timber.d("sendZlinkKeyCode: targetCn:" + intent.getComponent());
		intent.putExtra("command", "REQ_SPEC_FUNC_CMD");
		intent.putExtra("specFuncCode", keyCode);
		sendBroadcast(intent);
	}

	private Intent buildFactorySettingIntent(int cmd, String usbPath) {
		Timber.d("buildFactorySettingIntent:" + "cmd:" + cmd + " usbPath:" + usbPath);
		Intent it = new Intent();
		it.setClassName("com.dofun.carsetting", "com.dofun.carsetting.ui.MainActivity");
		it.putExtra("carsetting.fragment", "factoryFragment");
		it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_TASK_ON_HOME);
		if (cmd != -1) {
			it.putExtra("cmd", cmd);
		}
		if (!TextUtils.isEmpty(usbPath)) {
			it.putExtra("path", usbPath);
		}
		return it;
	}

	private boolean eqIsMagic;

	private String getCidFromFilePath(String path) {
		String deviceCid = "";
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader(path));
				deviceCid = br.readLine();
			} catch (Exception e) {
				Timber.e("getCidFromFilePath:1:" + e.getMessage());
			} finally {
				if (br != null) {
					br.close();
					br = null;
				}
			}
		} catch (Exception e) {
			deviceCid = "";
			Timber.e("getCidFromFilePath:2:" + e.getMessage());
		}
		return deviceCid;
	}

	private void initIcon() {
		if (new File("/system/priv-app/Baony360/Baony360.apk").exists()) {
			mComponent360 = new ComponentName("com.baony.tw360", "com.baony.ui.activity.TopwayBVActivity");
		} else if (new File("/system/priv-app/Zt360/Zt360.apk").exists()) {
			mComponent360 = new ComponentName("cn.cardoor.zt360", "cn.cardoor.zt360.ui.activity.RecordActivity");
		} else if (new File("/system/priv-app/Ld360/Ld360.apk").exists()) {
			mComponent360 = new ComponentName("com.megaview.avm", "com.megaview.avm.ui.activity.PermissionsActivity");
		}
		if (new File("/system/priv-app/Truck360/Truck360.apk").exists()) {
			mComponentDual = new ComponentName("com.softwinner.dvr", "com.softwinner.dvr.ui.activity.RecordActivity");
			mComponentTruck = new ComponentName("com.softwinner.dvr", "com.softwinner.dvr.ui.activity.RecordAliasActivity");
		}
		mPackageManager = getApplicationContext().getPackageManager();
		showIcon();
	}

	private static final String YZS_START = "com.unisound.intent.action.START_TALK";

	private void showIcon() {
		Intent mIntent = new Intent();
		Timber.i("getTvdType() " + getTvdType());
		switch (getTvdType()) {
			case 0:
				changeAppState("com.softwinner.dvr", false);
				if (new File("/system/priv-app/Baony360/Baony360.apk").exists()) {
					changeAppState("com.baony.tw360", true);
					disable(mComponentDual);
					disable(mComponentTruck);
					enable(mComponent360);
				} else if (new File("/system/priv-app/Zt360/Zt360.apk").exists()) {
					changeAppState("cn.cardoor.zt360", true);
					disable(mComponentDual);
					disable(mComponentTruck);
					enable(mComponent360);
				} else if (new File("/system/priv-app/Ld360/Ld360.apk").exists()) {
					changeAppState("com.megaview.avm", true);
					disable(mComponentDual);
					disable(mComponentTruck);
					enable(mComponent360);
				}
				break;
			case 5:
				changeAppState("com.softwinner.dvr", true);
				changeAppState("com.baony.tw360", false);
				changeAppState("cn.cardoor.zt360", false);
				changeAppState("com.megaview.avm", false);
				enable(mComponentDual);
				disable(mComponentTruck);
				disable(mComponent360);
				break;
			case 6:
				changeAppState("com.softwinner.dvr", true);
				changeAppState("com.baony.tw360", false);
				changeAppState("cn.cardoor.zt360", false);
				changeAppState("com.megaview.avm", false);
				enable(mComponentTruck);
				disable(mComponentDual);
				disable(mComponent360);
				break;
			default:
				changeAppState("com.baony.tw360", false);
				changeAppState("cn.cardoor.zt360", false);
				changeAppState("com.megaview.avm", false);
				disable(mComponent360);
				changeAppState("com.softwinner.dvr", false);
				disable(mComponentDual);
				disable(mComponentTruck);
				break;
		}
	}

	public boolean getAppState(String packageName) {
		PackageManager packageManager = getPackageManager();
		if (checkAppInstalled(packageName)) {
            return packageManager.getApplicationEnabledSetting(packageName) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
		} else {
			return false;
		}
	}

	public boolean checkAppInstalled(String pkgName) {
		PackageManager packageManager = getPackageManager();
		if (TextUtils.isEmpty(pkgName)) {
			return false;
		}
		try {
			packageManager.getPackageInfo(pkgName, 0);
		} catch (Exception x) {
			return false;
		}
		return true;
	}

	public void changeAppState(String packageName, boolean enable) {
		try {
			PackageManager packageManager = getPackageManager();
			if (enable) {
				//if (packageManager.getApplicationEnabledSetting(packageName)==PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
				packageManager.setApplicationEnabledSetting(packageName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, 0);
			} else {
				//if (packageManager.getApplicationEnabledSetting(packageName)==PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
				packageManager.setApplicationEnabledSetting(packageName, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, 0);
			}
		} catch (Exception e) {
			//TODO: handle exception
		}
	}

	public static String getDeviceCid() {
		try {
			BufferedReader br = null;
			try {
				br = new BufferedReader(new FileReader("/sys/class/block/mmcblk0/device/cid"));
				String s = br.readLine();
				return s;
			} catch (Exception e) {
			} finally {
				if (br != null) {
					br.close();
				}
			}
		} catch (Exception e) {
		}
		return "0";
	}

	private void checkAndUpdateThemeApk(String forcePipTag) {
		File publicThemeFile = new File("/system/etc/theme/public/theme.apk");
		File sfpThemeFile = new File("/system/etc/theme/sfp/theme.apk");
		File currentThemeFile = new File("/system/etc/theme/theme.apk");

		if (!publicThemeFile.exists() || !sfpThemeFile.exists() || !currentThemeFile.exists()) {
			return;
		}

		if (!publicThemeFile.canRead() || !sfpThemeFile.canRead() || !currentThemeFile.canRead()) {
			return;
		}

		boolean needUpdate = false;
		if (TextUtils.equals(forcePipTag, "1")) {
			if (currentThemeFile.length() != sfpThemeFile.length()) {
				needUpdate = true;
			}
		} else {
			if (currentThemeFile.length() != publicThemeFile.length()) {
				needUpdate = true;
			}
		}

		Timber.d("checkAndUpdateThemeApk:needUpdate:" + needUpdate);
		if (needUpdate) {
			mTW.write(0x9f1a, 1, 0, "mount -o remount,rw /");
			if (TextUtils.equals(forcePipTag, "1")) {
				mTW.write(0x9f1a, 1, 0, "cp -rf /system/etc/theme/sfp/theme.apk /system/etc/theme/");
				mTW.write(0x9f1a, 1, 0, "cp -rf /system/etc/theme/sfp/theme.apk /data/tw/theme/");
			} else {
				mTW.write(0x9f1a, 1, 0, "cp -rf /system/etc/theme/public/theme.apk /system/etc/theme/");
				mTW.write(0x9f1a, 1, 0, "cp -rf /system/etc/theme/public/theme.apk /data/tw/theme/");
			}
			mTW.write(0x9f1a, 3, 0, "chmod 755 /system/etc/theme/theme.apk");
			mTW.write(0x9f1a, 3, 0, "chmod -R 777 /data/tw/theme");
			mTW.write(0x9f1a, 3, 0, "mount -o remount,ro /");
			mTW.write(0x9f1a, 3, 0, "sync");
		}
	}

	@Override
	public void onConfigurationChanged(Configuration newConfig) {
		boolean isH = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
//		mAirPanel.onConfigurationChanged(isH);

		super.onConfigurationChanged(newConfig);

		Timber.d("onConfigurationChanged:" + "newConfig:" + newConfig);
		if (TextUtils.equals(SystemProperties.get("persist.tw.forcepip", "0"), "1") && mTW != null) {
			final String isPip = SystemProperties.get("sys.df.desktop");
//			ComponentName cnPip = Configuration.getPipComponentName();
//			if(cnPip != null && TextUtils.equals(cnPip.getPackageName(), "com.nng.igo.primong.igoworld")){
//				mTW.write(0x9f1a, 1, 0, "kill "+getAppPid(this, "com.nng.igo.primong.igoworld"));
//			}
		}
	}

	private boolean isCursorknob() {
        return getSystemVersion().startsWith("PH");
    }

	private boolean getBTMusicMode() {
        return getSystemVersion().startsWith("PH44");
    }

	private int getAppPid(Context context, String packname) {
		ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
		List<ActivityManager.RunningAppProcessInfo> mRunningProcess = am.getRunningAppProcesses();
		int pid = -1;

		for (ActivityManager.RunningAppProcessInfo amProcess : mRunningProcess) {
			if (amProcess.processName.equals(packname)) {
				pid = amProcess.pid;
				Timber.d("packname:" + packname + " pid:" + pid);
				break;
			}
		}
		return pid;
	}

	private PackageManager mPackageManager;
	private ComponentName mComponentDual, mComponentTruck;
	private ComponentName mComponent360;

	/**
	 * 焦点临时丢失，音乐流临时静音
	 *
	 * @param mute
	 */
	public void transientMuteMusic(boolean mute) {
		if (mute) {
			switch (mSource) {
				case 0x01://radio
					mTW.write(0x0308, 0x01);
					break;
				case 0x03://music
					mTW.write(0x9e03, 11);
					break;
				case 0x04:
					mTW.write(0x9e04, 11);
					break;
				case 0x08://bt
					mTW.write(0x9e08, 11);
					break;
				case 0x09://video
					mTW.write(0x9e09, 11);
					break;
			}
		} else {
			switch (mSource) {
				case 0x01://radio
					mTW.write(0x0308, 0x00);
					break;
				case 0x03://music
					mTW.write(0x9e03, 12);
					break;
				case 0x04:
					mTW.write(0x9e04, 12);
					break;
				case 0x08://bt
					mTW.write(0x9e08, 12);
					break;
				case 0x09://video
					mTW.write(0x9e09, 12);
					break;
			}
		}

	}

//	public void sendStatusBarBroadcast(int visibility, int homePressed) {
//		final Intent intent = new Intent();
//		intent.setAction("com.android.statusstate");
//		intent.putExtra("statusbar_visibility", visibility);
//		intent.putExtra("statusbar_presshome", homePressed);
//		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
//		intent.setComponent(
//				new ComponentName("com.rayan.rayanquickbase3", "com.rayan.rayanquickbase3.receivers.StatusBarConfigReceiver"));
//		sendBroadcast(intent);
//	}

	public void sendPannelKeyBroadcast(String state) {//media - navi
		final Intent intent = new Intent();
		intent.setAction("com.android.keystate");
		intent.putExtra("keystate", state);
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.PanelKeysReceiver"));
		sendBroadcast(intent);
	}



	/**
	 * @param componentName
	 */
	private void enable(ComponentName componentName) {
		try {
			//if(mPackageManager.getComponentEnabledSetting(componentName) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED){
			mPackageManager.setComponentEnabledSetting(componentName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
			//}
		} catch (Exception e) {
			//TODO: handle exception
		}
	}

	/**
	 * @param componentName
	 */
	private void disable(ComponentName componentName) {
		try {
			//if(mPackageManager.getComponentEnabledSetting(componentName) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED){
			mPackageManager.setComponentEnabledSetting(componentName, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
			//}
		} catch (Exception e) {
			//TODO: handle exception
		}
	}

	public void sendAUXBroadcast(int state) {
		final Intent intent = new Intent();
		intent.setAction("com.android.auxstate");
		intent.putExtra("auxconnection", state);
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.AUXReceiver"));
		sendBroadcast(intent);
		intent.setComponent(
				new ComponentName("com.tw.rayanaux2", "com.tw.rayanaux2.receivers.AUXReceiver"));
		sendBroadcast(intent);
	}

	public void sendBrakeBroadcast(boolean brakeSt) {// 0 : brake engaged - 1 : brake not engaged
		int brakeState = (brakeSt) ? 1:0;
		final Intent intent = new Intent();
		Timber.i("sendBrakeBroadcast " + brakeState);
		intent.setAction("com.hooshafzar.BrakeState");
		intent.putExtra("brakestate", brakeState);
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.BrakeStateReceiver"));
		sendBroadcast(intent);
//		intent.setComponent(
//				new ComponentName("com.hooshafzar.videoplayer.shahin","shahin.lasuak.receivers.BrakeStateReceiver"));
//		sendBroadcast(intent);
	}

	public void sendLockScreenBroadcast() {
		final Intent intent = new Intent();
		intent.setAction("com.android.lockscreen.start");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.StartLockScreen"));
		sendBroadcast(intent);

		intent.setAction("com.android.lockscreen.stop");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.shahinlockscreen", "com.hooshafzar.shahinlockscreen.receivers.StopLockScreen"));
		sendBroadcast(intent);
	}

	public void sendVolumeLevelBroadcast(int level, boolean eq) {
		final Intent intent = new Intent();
		intent.setAction("com.android.level");
		intent.putExtra("level", level);
//		intent.putExtra("level", getCurrentMusicVolume());
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
				new ComponentName("com.hooshafzar.shahineq", "com.hooshafzar.shahineq.receivers.VolumeLevelReceiver"));
		sendBroadcast(intent);
		if (!eq) {
			intent.setComponent(
					new ComponentName("com.tw.bt", "com.tw.bt.receivers.VolumeLevelReceiver"));
			sendBroadcast(intent);

			intent.setComponent(
					new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.VolumeLevelReceiver"));
			sendBroadcast(intent);

		}

	}

//	private void sendMediaCommandBroadcast(String targetPackage, String targetClass, String extraKey, String extraValue) {
//		final Intent intent = new Intent("com.hooshafzar.ACTION_MEDIA_STATE");
//		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
//		intent.setComponent(new ComponentName(targetPackage, targetClass));
//		intent.putExtra(extraKey, extraValue);
//
//		Log.i("TWService", "Sending media command broadcast to " + targetPackage + " with extra: " + extraKey + "=" + extraValue);
//		sendBroadcast(intent);
//	}

	private void sendMusicNextPrevBroadcast(boolean next) {
		if (mSource != 0x03) {
			return;
		}
		final Intent intent = new Intent();
		intent.setAction("com.hooshafzar.ACTION_MEDIA_STATE");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		intent.setComponent(
//				new ComponentName("com.lasuak.kvplayer", "com.lasuak.receivers.MediaStateReceiver"));//music player
				new ComponentName("com.hooshafzar.musicplayer", "com.hooshafzar.musicplayer.receivers.MediaStateReceiver"));//music player
//		intent.setComponent(
//				new ComponentName("com.hooshafzar.videoplayer.shahin", "shahin.lasuak.kvplayer.receivers.MediaStateReceiver"));//video player

		if(next){
			intent.putExtra("nextPrevState", "next");
		}else{
			intent.putExtra("nextPrevState", "prev");
		}

		Timber.i("sendMusicNextPrevBroadcast");
		sendBroadcast(intent);
	}

	private void sendVideoNextPrevBroadcast(boolean next) {
		final Intent intent = new Intent();
		intent.setAction("com.hooshafzar.ACTION_MEDIA_STATE");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
//		intent.setComponent(
//				new ComponentName("com.lasuak.kvplayer", "com.lasuak.receivers.MediaStateReceiver"));//music player
		intent.setComponent(
//				new ComponentName("com.hooshafzar.videoplayer.shahin", "shahin.lasuak.kvplayer.receivers.MediaStateReceiver"));//video player
				new ComponentName("com.hooshafzar.videoplayer", "com.hooshafzar.videoplayer.receivers.MediaStateReceiver"));//video player

		if(next){
			intent.putExtra("nextPrevState", "next");
		}else{
			intent.putExtra("nextPrevState", "prev");
		}

		sendBroadcast(intent);
	}


	private void sendStatusBarBroadcast(int showLocation) {
		Timber.i("showLocation : "+showLocation);
		final Intent intent = new Intent();
		intent.setAction("com.statusBar.UPDATE_LOCATION");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
//		intent.setComponent(
//				new ComponentName("com.hooshafzar.videoplayer", "com.hooshafzar.videoplayer.receivers.MediaStateReceiver"));//video player

		intent.putExtra("LOCATION_STATE", showLocation);


		sendBroadcast(intent);
	}

	private void copyToPrivApp() {//rayan copyToPrivApp
		Toast.makeText(this, "copyToPrivApp", Toast.LENGTH_SHORT).show();
		try {
			File twDefaultDir = new File("/system/priv-app/SystemUI/");
			if (!twDefaultDir.exists()) {
				mTW.write(0x9f1a, 1, 0, "mkdir -p " + "/system/priv-app/SystemUI");
				mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/SystemUI");

				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							mTW.write(0x9f1a, 3, 0, "cp /SystemUI/SystemUI.apk /system/priv-app/SystemUI/SystemUI.apk");
							mTW.write(0x9f1a, 1, 0, "chmod 755 /system/priv-app/SystemUI");
						} catch (Exception e) {
							Timber.e("copyThemeToDefaultDir:" + e.getLocalizedMessage());
						}
					}
				}).start();
			}
		} catch (Exception e) {
			// TODO: handle exception
		}

	}

	public void setBroadcastReceivers() {
		Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: registering USB broadcast receiver");

		mReceiver = new BroadcastReceiver() {
			public void onReceive(Context context, Intent intent) {
				String action = intent.getAction();
				Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers onReceive: action=" + action);

				if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(action) || UsbManager.ACTION_USB_ACCESSORY_ATTACHED.equals(action)) {

					Intent intent0 = new Intent();

					Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers USB attached: mReverse=" + mReverse + " mPasswordPage=" + mPasswordPage
							+ " usbBroadcastIsAllowed=" + usbBroadcastIsAllowed + " usbBroadcastIsAllowedAfterBoot=" + usbBroadcastIsAllowedAfterBoot
							+ " foregroundApp=" + getSavedForgroundAppPackage());
//					if (usbBroadcastIsAllowedAfterBoot &&(mReverse == 0 && mPasswordPage == 0 && (usbBroadcastIsAllowed || (getSavedForgroundAppPackage().equals("com.hooshafzar.launcher2") || getSavedForgroundAppPackage().equals("com.lasuak.kvplayer"))))) {
//					if (usbBroadcastIsAllowedAfterBoot &&(mReverse == 0 && mPasswordPage == 0 && (usbBroadcastIsAllowed || ( getSavedForgroundAppPackage().equals("com.lasuak.kvplayer"))))) {
					if (usbBroadcastIsAllowedAfterBoot &&(mReverse == 0 && mPasswordPage == 0 && (usbBroadcastIsAllowed || ( getSavedForgroundAppPackage().equals("com.hooshafzar.musicplayer"))))) {

						if (intent0 != null) {
							intent0.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
							intent0.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
//                    intent.setComponent(new ComponentName("com.rayan.videoplayerquick", "com.rayan.videoplayerquick.MainActivity"));
//							intent0.setComponent(new ComponentName("com.lasuak.kvplayer", "com.lasuak.kvplayer.MainActivity"));
							intent0.setComponent(new ComponentName("com.hooshafzar.musicplayer", "com.hooshafzar.musicplayer.MainActivity"));
							try {
								Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: starting com.hooshafzar.musicplayer");
								startActivity(intent0);
							} catch (Exception e) {
								Timber.tag(ReleaseTree.USB_BROADCAST_TAG).e(e, "setBroadcastReceivers: failed to start music player");
							}
						}

					} else if (mPasswordPage != 0) {
						Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: USB attached but blocked, password page is active");
//						Toast.makeText(context, "show music after password page", Toast.LENGTH_SHORT).show();
					} else if (mReverse != 0) {
						Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: USB attached but blocked, reverse page is active");
//						Toast.makeText(context, "show music after reverse page", Toast.LENGTH_SHORT).show();
					} else {
						Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: USB attached but conditions not met");
					}

//					Toast.makeText(context, "ACTION_USB_DEVICE_ATTACHED", Toast.LENGTH_SHORT).show();
				} else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action) || UsbManager.ACTION_USB_ACCESSORY_DETACHED.equals(action)) {
					UsbDevice device = (UsbDevice) intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
					Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers USB detached: device=" + (device != null ? device.getDeviceName() : "null"));
					if (device != null) {
						//stop music player
						try {
							ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
//							activityManager.forceStopPackage("com.lasuak.kvplayer");
							activityManager.forceStopPackage("com.hooshafzar.musicplayer");
							Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: stopped com.hooshafzar.musicplayer");
						} catch (Exception e) {
							Timber.tag(ReleaseTree.USB_BROADCAST_TAG).e(e, "setBroadcastReceivers: failed to stop music player");
						}
						//stop video player
						try {
							ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
//							activityManager.forceStopPackage("com.hooshafzar.videoplayer.shahin");
							activityManager.forceStopPackage("com.hooshafzar.videoplayer");
							Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: stopped com.hooshafzar.videoplayer");
						} catch (Exception e) {
							Timber.tag(ReleaseTree.USB_BROADCAST_TAG).e(e, "setBroadcastReceivers: failed to stop video player");
						}

					}


				}
			}
		};

		IntentFilter filter = new IntentFilter();
		filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
		filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);

		registerReceiver(mReceiver, filter);
		Timber.tag(ReleaseTree.USB_BROADCAST_TAG).i("setBroadcastReceivers: USB receiver registered");

	}

	public void playBeep() {


		if (beepIsAllowed && TWApp.keyBeepIsActive == 1) {
			beepIsAllowed = false;

			int systemBeepIsActive = SystemProperties.getInt("persist.touch.beep", 255);

			if (systemBeepIsActive == 1) {
				mAudioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1f);
			} else if (systemBeepIsActive == 0) {
				handler.removeCallbacks(runnable); // Cancel any pending runnables

				runnable = new Runnable() {
					@Override
					public void run() {
						mTW.write(0x0104, 0x00, 1);
						new Handler().postDelayed(new Runnable() {
							@Override
							public void run() {
								mAudioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1f);
								new Handler().postDelayed(new Runnable() {
									@Override
									public void run() {
										mTW.write(0x0104, 0x00, 0);
									}
								}, 10);
							}
						}, 50);
					}
				};

				handler.post(runnable); // Delay execution by 1 second
			}


		}

		//=============debounce================
		new Handler().postDelayed(new Runnable() {
			@Override
			public void run() {
				beepIsAllowed = true;
			}
		}, 500);


	}

	private class FRadarView {
		private final WindowManager mWindowManager;
		private final LayoutParams mLayoutParams;
		private final View mView;
		private final RadarView mRV;
		private boolean isShow = false;
		private boolean isManualClose = false;

		public FRadarView() {
			mView = ((LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.radar, null);
			mRV = mView.findViewById(R.id.radar_rv);
			mView.findViewById(R.id.radar_back).setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					if (TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
						mTW.ssWrite(0xc6, 0x01, 0x00);
					} else {
						mTW.write(0x0507, 0x00);
					}
					isManualClose = true;
					hide();
				}
			});
			mView.findViewById(R.id.radar_voice).setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					if (TWTW.mModel == 0x10 || TWTW.mModel == 0x12 || TWTW.mModel == 0x13) {
						mTW.ssWrite(0xc6, 0x00, (mRadarVoice == 1) ? 0x00 : 0x01);
					} else if (TWTW.mModel == 0x11 || TWTW.mModel == 0x16) {
						mTW.ssWrite(0xc6, 0xab, (mRadarVoice == 1) ? 0x00 : 0x01);
					}
				}
			});
			mRV.setR(-15, 10, 2);
			mRV.setPercent(70);
			mRV.setAngle(240, -30);

			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(668, 400, 0, 0,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL,
					PixelFormat.RGBA_8888);
		}

		public void setVoice(int level) {
			((ImageView) mView.findViewById(R.id.radar_voice)).getDrawable().setLevel(level);
		}

		public void setVoiceVisibility(int visibility) {
			mView.findViewById(R.id.radar_voice).setVisibility(visibility);
		}

		public void setFRadar(int l, int cl, int cr, int r) {
			mRV.setFRadar(l, cl, cr, r);
			mRV.invalidate();
		}

		public void setRRadar(int l, int cl, int cr, int r) {
			mRV.setRRadar(l, cl, cr, r);
			mRV.invalidate();
		}

		public void show() {
			boolean isFRadar = Settings.System.getInt(getContentResolver(), "SYSTEM_FRADAR", 0) != 0
					|| Settings.System.getInt(getContentResolver(), "SYSTEM_FRONT_FRADAR", 0) != 0;
			if (!isFRadar && !isShow && !isManualClose) {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}

		public void hide() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}

		public boolean getShow() {
			return isShow;
		}

		public void setRefresh() {
			isManualClose = false;
		}
	}

	private class ButtonView {
		private final WindowManager mWindowManager;
		private final LayoutParams mLayoutParams;
		private final View mView;
		private boolean isShow = false;

		public ButtonView() {
			mView = ((LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.button, null);
			mView.findViewById(R.id.button_home).setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					hide();
					mTW.write(0x8201, 0x01, 0x10);
				}
			});
			mView.findViewById(R.id.button_menu).setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					hide();
					mTW.write(0x8201, 0x01, 0x51);
				}
			});
			mView.findViewById(R.id.button_menu).setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					hide();
					mTW.write(0x8201, 0x02, 0x51);
					return true;
				}
			});
			mView.findViewById(R.id.button_back).setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					mTW.write(0x8201, 0x01, 0x12);
					mHandler.removeMessages(BV_HIDE);
					mHandler.sendEmptyMessageDelayed(BV_HIDE, 3000);
				}
			});
			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(142, 360, 0, 15,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE,
					PixelFormat.RGBA_8888);
			mLayoutParams.gravity = Gravity.LEFT | Gravity.TOP;
		}

		public void show() {
			if (!isShow) {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}

		public void hide() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}
	}

	private class DoorView {
		private final WindowManager mWindowManager;
		private final LayoutParams mLayoutParams;
		private final View mView;
		private boolean isShow = false;
		private int mDoor = 0;
		private boolean cF = false, cB = false, cL = false, cR = false;

		public DoorView() {
			mView = ((LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.door, null);
			mView.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					hide();
				}
			});
			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(316, 316, 0, 0,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE,
					PixelFormat.RGBA_8888);
		}

		private void showDoor() {
			if (Settings.System.getInt(getApplicationContext().getContentResolver(), "LEFT_RIGHT_SEAT", 0) == 0) {
				if ((mDoor & 0x01) == 0x01) {
					mView.findViewById(R.id.door_fl).setVisibility(View.VISIBLE);
				} else {
					mView.findViewById(R.id.door_fl).setVisibility(View.GONE);
				}
				if ((mDoor & 0x02) == 0x02) {
					mView.findViewById(R.id.door_fr).setVisibility(View.VISIBLE);
				} else {
					mView.findViewById(R.id.door_fr).setVisibility(View.GONE);
				}
			} else {
				if ((mDoor & 0x01) == 0x01) {
					mView.findViewById(R.id.door_fr).setVisibility(View.VISIBLE);
				} else {
					mView.findViewById(R.id.door_fr).setVisibility(View.GONE);
				}
				if ((mDoor & 0x02) == 0x02) {
					mView.findViewById(R.id.door_fl).setVisibility(View.VISIBLE);
				} else {
					mView.findViewById(R.id.door_fl).setVisibility(View.GONE);
				}
			}
			if ((mDoor & 0x04) == 0x04) {
				mView.findViewById(R.id.door_bl).setVisibility(View.VISIBLE);
			} else {
				mView.findViewById(R.id.door_bl).setVisibility(View.GONE);
			}
			if ((mDoor & 0x08) == 0x08) {
				mView.findViewById(R.id.door_br).setVisibility(View.VISIBLE);
			} else {
				mView.findViewById(R.id.door_br).setVisibility(View.GONE);
			}
			((ImageView) mView.findViewById(R.id.door_b)).getDrawable().setLevel((mDoor >> 4) & 0x03);
			show();
		}

		private void setDoor(boolean fl, boolean fr, boolean bl, boolean br, boolean b, boolean f) {
			int config = Settings.System.getInt(getContentResolver(), "SYSTEM_DOOR", 0);
			if ((config & 0x01) == 0x01) cF = true;
			if ((config & 0x02) == 0x02) cB = true;
			if ((config & 0x04) == 0x04) cL = true;
			if ((config & 0x08) == 0x08) cR = true;
			if (cF) {
				boolean t = fl;
				fl = fr;
				fr = t;
			}
			if (cB) {
				boolean t = bl;
				bl = br;
				br = t;
			}
			if (cL) {
				boolean t = fl;
				fl = bl;
				bl = t;
			}
			if (cR) {
				boolean t = fr;
				fr = br;
				br = t;
			}
			int door = 0;
			if (fl) door |= 0x01;
			if (fr) door |= 0x02;
			if (bl) door |= 0x04;
			if (br) door |= 0x08;
			if (b) door |= 0x10;
			if (f) door |= 0x20;
			if (mDoor != door) {
				mDoor = door;
				if (door == 0) {
					if (TWTW.mCType == 1) {
						hide();
					} else if (TWTW.mCType == 2) {
						mHandler.removeMessages(DOOR_HIDE);
						mHandler.sendEmptyMessageDelayed(DOOR_HIDE, 1000);
					} else {
						hide();
					}
				} else {
					if (TWTW.mCType == 1) {
						showDoor();
					} else if (TWTW.mCType == 2) {
						mHandler.removeMessages(DOOR_HIDE);
						showDoor();
					} else {
						showDoor();
					}
				}
			}
		}

		public void setDoor1(int door) {
			boolean fl = false, fr = false, bl = false, br = false, b = false, f = false;
			if ((door & 0x80) == 0x80) fl = true;
			if ((door & 0x40) == 0x40) fr = true;
			if ((door & 0x20) == 0x20) bl = true;
			if ((door & 0x10) == 0x10) br = true;
			if ((door & 0x08) == 0x08) b = true;
			if ((door & 0x04) == 0x04) f = true;
			setDoor(fl, fr, bl, br, b, f);
		}

		public void setDoor2(int door) {
			boolean fl = false, fr = false, bl = false, br = false, b = false, f = false;
			if ((door & 0x80) == 0x80) fr = true;
			if ((door & 0x40) == 0x40) fl = true;
			if ((door & 0x20) == 0x20) br = true;
			if ((door & 0x10) == 0x10) bl = true;
			if ((door & 0x08) == 0x08) b = true;
			if ((door & 0x04) == 0x04) f = true;
			setDoor(fl, fr, bl, br, b, f);
		}

		public void setDoor3(int door) {
			boolean fl = false, fr = false, bl = false, br = false, b = false, f = false;
			if ((door & 0x01) == 0x01) fl = true;
			if ((door & 0x02) == 0x02) fr = true;
			if ((door & 0x04) == 0x04) bl = true;
			if ((door & 0x08) == 0x08) br = true;
			if ((door & 0x10) == 0x10) b = true;
			if ((door & 0x20) == 0x20) f = true;
			setDoor(fl, fr, bl, br, b, f);
		}

		public void setDoor4(int door) {
			boolean fl = false, fr = false, bl = false, br = false, b = false, f = false;
			if ((door & 0x80) == 0x80) fr = true;
			if ((door & 0x40) == 0x40) fl = true;
			if ((door & 0x20) == 0x20) br = true;
			if ((door & 0x10) == 0x10) bl = true;
			if ((door & 0x08) == 0x08) b = true;
			if (!fl && ((door & 0x01) == 0x01)) fl = true;
			if (!fr && !br && !bl && ((door & 0x02) == 0x02)) fr = true;
			setDoor(fl, fr, bl, br, b, f);
		}

		private void show() {
			isDoor = Settings.System.getInt(getContentResolver(), "SYSTEM_DOOR2", 0) == 0;
			if (isDoor && !isShow && !isZt360) {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}

		private void hide() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}
	}

	private final class ServiceHandler extends Handler {
		public ServiceHandler(Looper looper) {
			super(looper);
		}

		@Override
		public void handleMessage(Message msg) {

			Timber.i("msg.what = " + msg.what + " - " + "msg.arg1 = " + msg.arg1 + " - " + "msg.arg2 = " + msg.arg2);

			Intent intent = (Intent) msg.obj;
			if (intent.getAction().equals(Intent.ACTION_MEDIA_UNMOUNTED)) {
				String path = intent.getData().getPath();
				if (path.equals("/mnt/sdcard")) {
					mTW.write(0x9e1f, 3, 0);
				} else if (path.startsWith("/storage/extsd")) {
					mTW.write(0x9e1f, 1, 0, path.substring(9));
				} else if (path.startsWith("/storage/usb")) {
					mTW.write(0x9e1f, 2, 0, path.substring(9));
				}
			} else if (intent.getAction().equals(Intent.ACTION_MEDIA_MOUNTED)) {
				String path = intent.getData().getPath();
				if (msg.what < 0 || new File(path).canRead()) {
					if (path.equals("/mnt/sdcard")) {
						path += "/iNand";
						new File(path).mkdir();
					} else if (path.startsWith("/storage/usb") || path.startsWith("/storage/extsd")) {
						Timber.e("ACTION_MEDIA_MOUNTED:" + path);
						//carplay update
						File sdCarplaySvcFile = new File(path + "/CPbox/sdCarplaySvc");
						if (sdCarplaySvcFile.exists()) {
							mTW.write(0x9f1a, 1, 0, "mount -o rw,remount /");
							mTW.write(0x9f1a, 3, 0, "cp " + path + "/CPbox/sdCarplaySvc /system/bin/");
							mTW.write(0x9f1a, 1, 0, "chown root.root /system/bin/sdCarplaySvc");
							mTW.write(0x9f1a, 3, 0, "chmod 755 " + "/system/bin/sdCarplaySvc");
							mTW.write(0x9f1a, 3, 0, "sync");
							mTW.write(0x9f1a, 3, 0, "cp " + path + "/CPbox/sdCarplaySvc  " + path + "/CPbox/sdCarplaySvc_updatecomplete");
							try {
								Intent it = buildFactorySettingIntent(AUTO_REBOOT_DELAY, path);
								startActivity(it);
							} catch (Exception e) {
								Timber.e("ACTION_MEDIA_MOUNTED:" + e.getMessage());
							}
						} else {
							try {
								File disableAutoUpdateFile = new File(path + DISABLE_AUTO_UPDATE_FILE_NAME);
								File disableAutoImportFile = new File(path + DISABLE_AUTO_IMPORT_FILE_NAME);
								File autoRebootByUpdateBoot = new File(path + AUTO_REBOOT_BY_UPDATE_BOOT);

								Timber.d("path:disableAutoUpdateFile:" + disableAutoUpdateFile.getAbsolutePath() + " exists:" + disableAutoUpdateFile.exists());
								Timber.d("path:disableAutoImportFile:" + disableAutoImportFile.getAbsolutePath() + " exists:" + disableAutoImportFile.exists());
								Timber.d("path:autoRebootByUpdateBoot:" + autoRebootByUpdateBoot.getAbsolutePath() + " exists:" + autoRebootByUpdateBoot.exists());

								String deviceCid = getDeviceCid();
								String saveCid = getCidFromFilePath(path + "/deviceid");

								Timber.d("ACTION_MEDIA_MOUNTED:" + "deviceCid:" + deviceCid + " saveCid:" + saveCid);

								if (new File(path + "/deviceid").exists() && !TextUtils.equals(deviceCid, saveCid)) {
									mTW.write(0x9f1a, 3, 0, "rm " + disableAutoUpdateFile.getAbsolutePath());
									mTW.write(0x9f1a, 3, 0, "rm " + disableAutoImportFile.getAbsolutePath());
									mTW.write(0x9f1a, 3, 0, "rm " + autoRebootByUpdateBoot.getAbsolutePath());
									mTW.write(0x9f1a, 3, 0, "rm " + path + "/deviceid");
								}

								if (disableAutoUpdateFile.exists() && disableAutoImportFile.exists()) {//既不执行自动升级也不执行自动导入,删除
									mTW.write(0x9f1a, 3, 0, "rm " + disableAutoUpdateFile.getAbsolutePath());
									mTW.write(0x9f1a, 3, 0, "rm " + disableAutoImportFile.getAbsolutePath());
								} else if (!disableAutoUpdateFile.exists() && disableAutoImportFile.exists()) {//仅有禁止自动导入文件(表示自动导入完成，并且不执行自动升级)
									mTW.write(0x9f1a, 3, 0, "rm " + disableAutoImportFile.getAbsolutePath());
								} else if (disableAutoUpdateFile.exists() && !disableAutoImportFile.exists()) {//仅有禁止自动升级文件(表示自动升级完成,需要执行自动导入)
									//先判断有没有升级过boot，如果有升级过boot,则需要先重启一下,目的是为了解决升级boot需要重启两次屏才能正常显示的问题
									if (autoRebootByUpdateBoot.exists()) {
										mTW.write(0x9f1a, 3, 0, "rm " + autoRebootByUpdateBoot.getAbsolutePath());
										mTW.write(0x9f1a, 3, 0, "sync");
										//跳转到CarSetting,CarSetting执行自动重启的功能
										try {
											Intent it = buildFactorySettingIntent(AUTO_REBOOT_DELAY, path);
											startActivity(it);
										} catch (Exception e) {
											Timber.e("ACTION_MEDIA_MOUNTED:" + e.getMessage());
										}
									} else {
										File cfg = new File(path + "/t5q.cfg");
										if (cfg.exists() && cfg.isFile() && cfg.canRead()) {//如果U盘存在导入文件，则执行自动导入
											copyFiles = true;
											try {
												Intent it = buildFactorySettingIntent(AUTO_IMPORT_CFG, path);
												startActivity(it);
											} catch (Exception e) {
												Intent it = buildFactorySettingIntent(-1, null);
//											startActivityAsUser(it, UserHandle.CURRENT);
											}
										} else {//如果U盘不存在导入文件,则删除禁止自动升级的标志文件
											mTW.write(0x9f1a, 3, 0, "rm " + disableAutoUpdateFile.getAbsolutePath());
										}
									}
								} else {
									//1.先判断有没有自动复制的文件夹(xxx-e1a1)，有就打开CarSetting,CarSetting会在自动复制完成后看有没有xxx-e1a1-0文件,有就执行自动升级
									//2.如果没有自动复制的文件夹(xxx-e1a1),就执行自动导入
									File cp = new File(path + "/t5q-e1a1");
									Timber.d("path:cpDirPath:" + cp.getAbsolutePath() + " exists:" + cp.exists());
									if (cp.exists() && cp.isDirectory() && cp.canRead()) {//自动升级(ts10-e1a1文件夹用于自动复制,如果ts10-e1a1-0存在，会在自动复制完成后执行自动升级)
										copyFiles = true;
										try {
											Intent it = buildFactorySettingIntent(COPY_FILE_AND_UPDATE_SYSTEM, path);
											startActivity(it);
										} catch (Exception e) {
											Intent it = buildFactorySettingIntent(COPY_FILE_AND_UPDATE_SYSTEM, path);
//										startActivityAsUser(it, UserHandle.CURRENT);
										}
									} else {//自动导入
										File cfg = new File(path + "/t5q.cfg");
										Timber.d("path:cfg file path:" + cfg.getAbsolutePath() + " exists:" + cfg.exists());

										if (cfg.exists() && cfg.isFile() && cfg.canRead()) {
											copyFiles = true;
											try {
												Intent it = buildFactorySettingIntent(AUTO_IMPORT_CFG, path);
												startActivity(it);
											} catch (Exception e) {
												Intent it = buildFactorySettingIntent(-1, null);
//											startActivityAsUser(it, UserHandle.CURRENT);
											}
										}
									}
								}
							} catch (Exception e) {
							}
						}
					}
				}
				new MediaScan().scanMedia(path);
				mMediaScanCount++;
				if (path.startsWith("/mnt/sdcard")) {
					mTW.write(0x9e1f, 3, 1);
				} else if (path.startsWith("/storage/extsd")) {
					mTW.write(0x9e1f, 1, 1, path.substring(9));
				} else if (path.startsWith("/storage/usb")) {
					mTW.write(0x9e1f, 2, 1, path.substring(9));
				}
				startResumeMusic(path, 2000);
				if (mActivity == 0) {
					switch (mSource) {
						case 0x03: {

							if ((!isTvd360())//not 360
									|| (isnotAutostart360())//360 not auto start
							) {
								mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x29), 2000);
								if (isStartNavi) {
									mHandler.removeMessages(START_NAVI);
									mHandler.sendEmptyMessageDelayed(START_NAVI, 5000);
								} else if (isStartRecorder) {
									mHandler.removeMessages(START_RECORDER);
									mHandler.sendEmptyMessageDelayed(START_RECORDER, 5000);
								}
							}
							break;
						}
						case 0x09: {
							if ((!isTvd360())//not 360
									|| (isnotAutostart360())//360 not auto start
							) {
								mHandler.sendMessageDelayed(mHandler.obtainMessage(0x8201, 0x01, 0x2c), 2000);
								if (isStartNavi) {
									mHandler.removeMessages(START_NAVI);
									mHandler.sendEmptyMessageDelayed(START_NAVI, 5000);
								} else if (isStartRecorder) {
									mHandler.removeMessages(START_RECORDER);
									mHandler.sendEmptyMessageDelayed(START_RECORDER, 5000);
								}
							}
							break;
						}
					}
				}
			}
		}
	}

	private class UIView {
		private WindowManager mWindowManager;
		private LayoutParams mLayoutParams;
		private TextView mView;
		private boolean isShow = false;
		private boolean isLockShow = false;

		public UIView() {
			this(false);
		}

		public UIView(boolean ui) {
			if (!isLockShow) {
				mView = new TextView(TWService.this);
				mView.setGravity(Gravity.CENTER);
				String s = null;
				try {
					s = getString(ui ? R.string.language_ui : R.string.ui);
				} catch (Exception e) {
				}
				if (s == null || s.length() == 0) {
					s = "UI unauthorized, please contact the supplier";
				}
				mView.setText(s);
				mView.setTextColor(0xffff0000);
				mView.setBackgroundResource(R.drawable.panel_background);
				mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
				mLayoutParams = new LayoutParams(
						LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0,
						LayoutParams.TYPE_PHONE,
						LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCHABLE,
						PixelFormat.RGBA_8888);
				mLayoutParams.gravity = Gravity.TOP;
			}
		}

		public UIView(String s, int size) {
			mView = new TextView(TWService.this);
			mView.setGravity(Gravity.CENTER);
			mView.setText(s);
			mView.setTextColor(0xffff0000);
			mView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
			mView.setBackgroundResource(R.drawable.panel_background);
			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(
					LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCHABLE,
					PixelFormat.RGBA_8888);
			mLayoutParams.gravity = Gravity.TOP;
		}

		public void lock(boolean lock) {
			isLockShow = lock;
		}

		public void set(String s) {
			if (isShow) {
				mView.setText(s);
			}
		}

		public void hide() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}

		public void show() {
			if (!isShow) {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}
	}


//	public void startAccTimer() {
//		stopAccTimer(); // Stop any previous ticking
//
//		handler = new Handler(Looper.getMainLooper());
//		runnable = new Runnable() {
//			@Override
//			public void run() {
//				// Code to execute every second goes here
//				Log.d("hamedhamed", "Tick at " + System.currentTimeMillis()/1000);
//				generateTextViews("Tick at " + System.currentTimeMillis()/1000);
//				handler.postDelayed(this,1000);
//			}
//		};
//
//		// Start the initial tick
//		handler.post(runnable);
//	}
//
//	public void stopAccTimer() {
//		if (handler != null) {
//			handler.removeCallbacks(runnable);
//		}
//		handler = null;
//		runnable = null;
//	}


//	Intent svcLogo ;
//	public void showLogoService() {
//		if(svcLogo==null) {
//			svcLogo = new Intent(this, LogoOverlayService.class);
//		}
////		try {
//			startService(svcLogo);
////		} catch (Exception e) {
////			throw new RuntimeException(e);
////		}
//	}
//
//	public void stopLogoService() {
//		if(svcLogo!=null) {
//			try {
//				stopService(svcLogo);
//			} catch (Exception e) {
//				throw new RuntimeException(e);
//			}
//		}
//	}

	private class DotView {
		private final WindowManager mWindowManager;
		private final LayoutParams mLayoutParams;
		private final TextView mView;
		private boolean isShow = false;

		public DotView(String s, int size) {
			mView = new TextView(TWService.this);
			mView.setGravity(Gravity.CENTER);
			mView.setText(s);
			mView.setTextColor(0xffff0000);
			mView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
			mView.setBackgroundResource(R.drawable.dot);
			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(
					LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCHABLE,
					PixelFormat.RGBA_8888);
			mLayoutParams.gravity = Gravity.BOTTOM | Gravity.LEFT;
		}

		public void show() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			} else {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}
	}


	BroadcastReceiver mReceiver;

	private class TAView {
		private final WindowManager mWindowManager;
		private final LayoutParams mLayoutParams;
		private final View mView;
		private ImageView mImageView;
		private boolean isShow = false;

		public TAView() {
			mView = ((LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE)).inflate(R.layout.ta_layout, null);
			mView.findViewById(R.id.img_ta).setOnClickListener(new OnClickListener() {

				@Override
				public void onClick(View v) {
					mTW.write(0x0404, 0x01, 0);
					hide();
				}
			});
			mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
			mLayoutParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT,
					0, 0,
					LayoutParams.TYPE_PHONE,
					LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE,
					PixelFormat.RGBA_8888);
		}

		public void show() {
			if (!isShow) {
				isShow = true;
				mWindowManager.addView(mView, mLayoutParams);
			}
		}

		public void hide() {
			if (isShow) {
				mWindowManager.removeView(mView);
				isShow = false;
			}
		}
	}





	public void powerMode(boolean lock,boolean brodcast){
		if (!lock) {
			muteSpeech(false);
//			transientMuteMusic(false);
			new Handler().postDelayed(new Runnable() {
				@Override
				public void run() {
					if((getTopApplication(instance.get()).equals("com.hooshafzar.videoplayer"))){
						sendVideoPlayPauseBroadcast(true,instance.get());//pauseVideo
					}

				}
			},1000);

			mLockScreen = 0;
			mPowerMode = false;

			if(brodcast) {
				final Intent intent = new Intent();
				intent.setAction("com.android.lockscreen.stop");
				intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
				intent.putExtra("POWERMODESTOP", true);
				intent.setComponent(
						new ComponentName("com.hooshafzar.shahinlockscreen", "com.hooshafzar.shahinlockscreen.receivers.StopLockScreen"));
				sendBroadcast(intent);
			}
		} else{
			muteSpeech(true);
//			transientMuteMusic(true);
			sendVideoPlayPauseBroadcast(false, instance.get());//pauseVideo
			sendMusicPlayPauseBroadcast(false, instance.get());//pauseMusic

			mLockScreen = 1;
			mPowerMode = true;

			if(brodcast) {
				final Intent intent = new Intent();
				intent.setAction("com.android.lockscreen.start");
				intent.putExtra("POWERMODE", true);
				intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
				intent.setComponent(
						new ComponentName("com.hooshafzar.launcher2", "com.hooshafzar.launcher2.receivers.StartLockScreen"));
				sendBroadcast(intent);
			}
		}
	}

	private void pauseMediaPlayersForSource(int newSource) {
		if (newSource == 0) {
			Timber.tag(ReleaseTree.PLAY_PAUSE_BROADCAST_TAG).i(
					"pauseMediaPlayersForSource: skipped, newSource=0x0 (transient release), currentSource=0x"
							+ Integer.toHexString(mSource));
			return;
		}
		TWService svc = instance != null ? instance.get() : null;
		if (svc == null) {
			Timber.tag(ReleaseTree.PLAY_PAUSE_BROADCAST_TAG).w(
					"pauseMediaPlayersForSource: skipped, service instance is null, newSource=0x"
							+ Integer.toHexString(newSource));
			return;
		}
		Timber.tag(ReleaseTree.PLAY_PAUSE_BROADCAST_TAG).i(
				"pauseMediaPlayersForSource: newSource=0x" + Integer.toHexString(newSource)
						+ " currentSource=0x" + Integer.toHexString(mSource));
		if (newSource != 0x03) {
			sendMusicPlayPauseBroadcast(false, svc);
		}
		if (newSource != 0x09) {
			sendVideoPlayPauseBroadcast(false, svc);
		}
	}

	private void sendVideoPlayPauseBroadcast(boolean play, Context context) {
		final Intent intent = new Intent();
		intent.setAction("com.hooshafzar.ACTION_MEDIA_STATE");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		ComponentName component = new ComponentName(
				"com.hooshafzar.videoplayer",
				"com.hooshafzar.videoplayer.receivers.MediaStateReceiver");
		intent.setComponent(component);

		String playPauseState = play ? "play" : "pause";
		intent.putExtra("playPauseState", playPauseState);
		Timber.tag(ReleaseTree.PLAY_PAUSE_BROADCAST_TAG).i(
				"sendVideoPlayPauseBroadcast: playPauseState=" + playPauseState
						+ " target=" + component.flattenToShortString());
		context.sendBroadcast(intent);
	}

	private void sendMusicPlayPauseBroadcast(boolean play, Context context) {
		final Intent intent = new Intent();
		intent.setAction("com.hooshafzar.ACTION_MEDIA_STATE");
		intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
		ComponentName component = new ComponentName(
				"com.hooshafzar.musicplayer",
				"com.hooshafzar.musicplayer.receivers.MediaStateReceiver");
		intent.setComponent(component);

		String playPauseState = play ? "play" : "pause";
		intent.putExtra("playPauseState", playPauseState);
		Timber.tag(ReleaseTree.PLAY_PAUSE_BROADCAST_TAG).i(
				"sendMusicPlayPauseBroadcast: playPauseState=" + playPauseState
						+ " target=" + component.flattenToShortString());
		context.sendBroadcast(intent);
	}


	private int getCurrentMusicVolume() {
		if (mAudioManager != null) {
			return mAudioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
		}
		return -1; // Return an error value if AudioManager isn't ready
	}



}
