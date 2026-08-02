/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.tw.service;


import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Message;
import timber.log.Timber;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.View.OnClickListener;
import android.view.WindowManager.LayoutParams;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.SeekBar.OnSeekBarChangeListener;
import android.widget.TextView;
import android.tw.john.TWUtil;

import androidx.core.content.res.ResourcesCompat;

import java.util.Locale;

public class VolumePanel extends Handler {
    private static final String TAG = "VolumePanel";
    private static boolean LOGD = false;

    private static final int FREE_DELAY = 10000;

    private static final int MSG_VOLUME_CHANGED = 0;
    private static final int MSG_FREE_RESOURCES = 1;
    private static final int REMOVE_VIEW = 2;
    

    protected Context mContext;

    /*private final MToast mToast;*/
    private final View mView;
    private final TextView mMessage;
    private final TextView mAdditionalMessage;
    private final ImageView mSmallStreamIcon;
    private final ImageView mLargeStreamIcon;
    private final SeekBar mLevel;
    private TWUtil mTWUtil;
    
    private WindowManager mWindowManager;
	private LayoutParams mLayoutParams;
	/*private TextView mIncomingText;
	private boolean isShow = false;
	private float startX = 0, startY = 0;
	private float startRawX = 0, startRawY = 0;
	private double stateHeight;*/
	
	public boolean mMute = false;

    public int lastLevel = 0 ;

//    public int mMax = 30 ;
    public int mMax = TWApp.volumeMax ;

    //	private float normalizeVolumeRatio =4f/3f;
    private float normalizeVolumeRatio =1;

    private Typeface mTypeface;

    public int getmLevel() {
        return mLevel.getProgress();
    }

    public void setmLevel(int level){
        mLevel.setProgress(level);
    }



    public VolumePanel(Context context, TWUtil TW) {
        mContext = context;
        mTWUtil = TW;
        /*mToast = new MToast(context);*/
        mWindowManager = (WindowManager)mContext.getSystemService(mContext.WINDOW_SERVICE);
		
        LayoutInflater inflater = (LayoutInflater) context
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View view = mView = inflater.inflate(R.layout.volume_adjust, null);
        
        mLayoutParams = new LayoutParams(LayoutParams.MATCH_PARENT,
				LayoutParams.WRAP_CONTENT
				, (mWindowManager.getDefaultDisplay().getWidth() - 700)/2, 0, 
				LayoutParams.TYPE_PHONE, 
				LayoutParams.FLAG_NOT_TOUCH_MODAL | LayoutParams.FLAG_NOT_FOCUSABLE, 
				PixelFormat.RGBA_8888);
		mLayoutParams.gravity = Gravity.CENTER | Gravity.CENTER;
        mMessage = (TextView) view.findViewById(R.id.message);
        mAdditionalMessage =
                (TextView) view.findViewById(R.id.additional_message);
        mSmallStreamIcon = (ImageView) view.findViewById(R.id.other_stream_icon);





        mSmallStreamIcon.setOnClickListener(new OnClickListener() {				
			@Override
			public void onClick(View v) {
				mTWUtil.write(0x0203, 0x00, mMute ? 0 : 1);
				mMute = !mMute;

//                mSmallStreamIcon.setImageResource(mMute ? R.drawable.ic_mute2 : R.drawable.ic_speaker2);
                if(mMute){
                    lastLevel = getmLevel();
//                    onVolumeChanged(0,30);
                    onVolumeChanged(0,mMax);
                }else{
//                    onVolumeChanged(lastLevel,30);
                    onVolumeChanged(lastLevel,mMax);
                }
			}
		});
        mLargeStreamIcon = (ImageView) view.findViewById(R.id.ringer_stream_icon);
        mLevel = (SeekBar) view.findViewById(R.id.level);
        mLevel.setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
			
			@Override
			public void onStopTrackingTouch(SeekBar seekBar) {
				
			}
			
			@Override
			public void onStartTrackingTouch(SeekBar seekBar) {
				
			}
			
			@Override
			public void onProgressChanged(SeekBar seekBar, int progress,
					boolean fromUser) {

//                Log.d(TAG, "onProgressChanged: " + progress + " fromUser: " + fromUser);
				if(fromUser){
                    lastLevel = progress;
                    if(progress>0){
                        mSmallStreamIcon.setImageResource(R.drawable.ic_speaker2);
                        mMute = false ;
                    }else{
                        mSmallStreamIcon.setImageResource(R.drawable.ic_mute2);
                        mMute = true ;
                    }
//					mTWUtil.write(0x0203, 0x01, progress);//rayan
//                    float f = 3f / 4f;
                    float f = 1f/normalizeVolumeRatio;
					mTWUtil.write(0x0203, 0x01, Math.round((float) progress*f));
                    sendVolumeLevelBroadcast(mContext,Math.round((float) progress*f));
//                    postVolumeChanged(progress,30);
                    postVolumeChanged(progress,mMax);
				}
				updateREMOVE_VIEW();
			}
		});
    }

    public void postVolumeChanged(int level, int max) {
            if (isReverseActive()) {
                hide();
                return;
            }

            if (hasMessages(MSG_VOLUME_CHANGED)) return;
            removeMessages(MSG_FREE_RESOURCES);
            obtainMessage(MSG_VOLUME_CHANGED, level, max).sendToTarget();
            mSmallStreamIcon.setVisibility(View.VISIBLE);
            mSmallStreamIcon.setImageResource(mMute ? R.drawable.ic_mute2 : R.drawable.ic_speaker2);

            Timber.d("postVolumeChanged: " + level + " max: " + max);

            setDefaultTypeface();
        try {
            mMessage.setTypeface(mTypeface);
        } catch (Exception e) {
        }
    }

    /**
     * Override this if you have other work to do when the volume changes (for
     * example, vibrating, playing a sound, etc.). Make sure to call through to
     * the superclass implementation.
     */
    protected void onVolumeChanged(int level, int max) {
        if (isReverseActive()) {
            hide();
            return;
        }
        onShowVolumeChanged(level, max);
        removeMessages(MSG_FREE_RESOURCES);
        sendMessageDelayed(obtainMessage(MSG_FREE_RESOURCES), FREE_DELAY);

        Timber.d("onVolumeChanged: " + level + " max: " + max);
    }

    public boolean isViewShow = false;
    protected void onShowVolumeChanged(int level, int max) {
        if (isReverseActive()) {
            hide();
            return;
        }
        level &= 0x7fffffff;
        setSmallIcon(level);
        if(level == 0) {
	        mMessage.setText("0");
        } else {
	        mMessage.setText("" + level);
        }
        mAdditionalMessage.setVisibility(View.GONE);
        if (max != mLevel.getMax()) {
            mLevel.setMax(max);
        }
        mLevel.setProgress(level);
        
        if(!isViewShow){
        	isViewShow = true;
        	mWindowManager.addView(mView, mLayoutParams);
        	sendEmptyMessageDelayed(REMOVE_VIEW, 2500);
        }
        /*mToast.setView(mView);
        mToast.setDuration(MToast.LENGTH_SHORT);
        mToast.setGravity(Gravity.TOP, 0, 0);
        mToast.show();*/

        Timber.d("onShowVolumeChanged: " + level + " max: " + max);
    }
    
    private void updateREMOVE_VIEW(){
    	removeMessages(REMOVE_VIEW);
    	sendEmptyMessageDelayed(REMOVE_VIEW, 2500);
    }


    /**
     * Makes the small icon visible, and hides the large icon.
     *
     * @param index The volume index, where 0 means muted.
     */
    private void setSmallIcon(int level) {
        mLargeStreamIcon.setVisibility(View.GONE);
        mSmallStreamIcon.setVisibility(View.VISIBLE);
        if((level & 0x80000000) == 0x80000000) {
            mSmallStreamIcon.setImageResource(R.drawable.ic_mute2);
        } else {
            mSmallStreamIcon.setImageResource((level == 0) ? R.drawable.ic_mute2 : R.drawable.ic_speaker2);
        }
    }

    protected void onFreeResources() {
        // We'll keep the views, just ditch the cached drawable and hence
        // bitmaps
        mSmallStreamIcon.setImageDrawable(null);
        mLargeStreamIcon.setImageDrawable(null);
    }

    @Override
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case MSG_VOLUME_CHANGED: {
            	
                onVolumeChanged(msg.arg1, msg.arg2);
                updateREMOVE_VIEW();
                break;
            }
            case MSG_FREE_RESOURCES: {
                onFreeResources();
                updateREMOVE_VIEW();
                break;
            }
            case REMOVE_VIEW:{
            	if(isViewShow){
            		mWindowManager.removeView(mView);
                	isViewShow = false;
            	}
            	break;
            }
        }
    }


    private void setDefaultTypeface() {
        if (!Locale.getDefault().getLanguage().contains("en")) {
            mTypeface = ResourcesCompat.getFont(mContext, R.font.bkoodb);
        } else {
            mTypeface = Typeface.SANS_SERIF;
        }
    }

    public void sendVolumeLevelBroadcast(Context ctx ,int level) {
        if (isReverseActive()) {
            return;
        }

        final Intent intent = new Intent();
        intent.setAction("com.android.level");
        intent.putExtra("level", level);
        intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        intent.setComponent(
                new ComponentName("com.hooshafzar.shahineq", "com.hooshafzar.shahineq.receivers.VolumeLevelReceiver"));
        ctx.sendBroadcast(intent);
    }

    private boolean isReverseActive() {
        try {
            TWService twService = TWService.instance.get();
            return twService != null && twService.mReverse != 0;
        } catch (Exception e) {
            return false;
        }
    }

    public void hide() {
        // Cancel any pending show so async volume events cannot reappear during Reverse
        removeMessages(MSG_VOLUME_CHANGED);
        removeMessages(MSG_FREE_RESOURCES);
        removeMessages(REMOVE_VIEW);
        if (isViewShow) {
            try {
                mWindowManager.removeView(mView);
                isViewShow = false;
                Timber.d("VolumePanel hidden programmatically.");
            } catch (Exception e) {
                Timber.e(e, "Error while trying to hide VolumePanel");
                isViewShow = false;
            }
        }
    }
}
