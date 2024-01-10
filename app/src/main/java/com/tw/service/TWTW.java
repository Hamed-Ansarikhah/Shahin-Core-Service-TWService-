package com.tw.service;

import android.hardware.Camera;
import android.tw.john.TWUtil;

public class TWTW extends TWUtil {
	private static final String TAG = "TWTW";
	
	public TWTW() {
	}
	
	public TWTW(int clazz) {
		super(clazz);
	}
	
	private static TWTW mTW = new TWTW(0x10);
	private static int mCount = 0;
	public static TWTW open() {
		if(mCount++ == 0) {
	        if(mTW.open(new short[] {0x0102,0x0104,0x0204,0X0205, 0x0106, 0x0107, 0x010a, 0x0112, 0x0201, 0x0202, 0x0203, 0x020b, 0x020c, 0x0301, 0x0302,0x0304, 0x0404, 0x0501, 0x0505, 0x0506, 0x0507, 0x0508, 0x0509, (short)0x9e00, (short)0x9e11, (short)0x9f10, (short)0x9f1b, (short)0x9f1c}) != 0) {
	        	mCount--;
	        	return null;
	        }
	        mTW.start();
		}
		return mTW;
	}
	public static int getValue(byte data,int index){
		return((data & 1<<(int)(index))==0? 0:1); 
	}
	public void close() {
		if(mCount > 0) {
			if(--mCount == 0) {
				stop();
				super.close();
			}
		}
	}

	public static int mModel = -1;
	public static int mCType = 0;
	public static int mTvdtype = 0;//0:360 1:ahd 2:cvbs
	public static int mCsiuse = 0;
	public static int mTvdresolution = 0;//0:720p25 1:720p30 2:1080p25
	public static int mMirror = 0;
	public static int mReverseUnused = 0;
	public static Camera mCamera = null;
    public static int mCameraId = 4;
	
	public int ssWrite(int what, int arg1, int arg2) {
		return write(0x0501, what, 0x02, new byte[] {(byte)arg1, (byte)arg2});
	}
	
	public int ssWrite(int what) {
		return ssWrite(what, 0, 0);
	}
	
	public int ssWrite(int what, int arg1) {
		return ssWrite(what, arg1, 0);
	}
	
	/**
	 * gei value for more position
	 * @param data
	 * @param startBit
	 * @param length
	 * @return
	 */
	public static int getValue(byte data,int startBit,int length){
		byte temp = (byte)(0xFF>>(8-length));
		return (((data>>startBit) & temp) & 0xff); 
	}
	/**
	 * get value for position
	 * @param data
	 * @param index
	 * @return
	 */
	public static boolean getBit(byte data,int index){
		return((data & 1<<(int)(index))==0? false:true); 
	}
	public static int getBitvalue(byte data,int index){
		return((data & 1<<(int)(index))==0? 0:1); 
	}
	public static int getBitvalue(int data,int index){
		return(((byte)data & 1<<(int)(index))==0? 0:1); 
	}
}
