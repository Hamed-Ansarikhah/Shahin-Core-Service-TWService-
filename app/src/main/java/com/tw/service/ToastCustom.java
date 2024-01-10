package com.tw.service;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.WindowManager.LayoutParams;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class ToastCustom {
	
	private static final int MESSAGE_WHAT = 0;
	public static final double LENGTH_SHORT = 2000.0;// 2s
	public static final double LENGTH_LONG = 3500.0;// 3,5s
	private static ToastCustom toastCustom;
	private static WindowManager mWindowManager;
	private static LayoutParams params;
	private double time;
	private static View mView;
	private static TextView textView;
	private MyHandler mHandler;

	private ToastCustom(Context context, CharSequence text, double time) {
		this.time = time;
		if (mWindowManager == null) {
			mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
		}
		mView = customView(context, text);
		setLayoutParams(-1);
	}

	private ToastCustom(Context context, String text, double time, int resAnimId) {
		this.time = time;
		mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
		mView = customView(context, text);
		setLayoutParams(resAnimId);
	}

	private void setLayoutParams(int resAnimId) {
		params = new LayoutParams();
		params.height = LayoutParams.WRAP_CONTENT;
		params.width = LayoutParams.WRAP_CONTENT;
		params.format = PixelFormat.RGBA_8888;
		params.windowAnimations = resAnimId;// Animation.INFINITE
		params.type = LayoutParams.TYPE_PHONE;
		params.flags = LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_FOCUSABLE;
		params.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
		params.y = 100;
		params.x = 0;
	}

	private View customView(Context context, CharSequence text) {
		LinearLayout toastView = new LinearLayout(context);
		toastView.setOrientation(LinearLayout.VERTICAL);
		toastView.setBackgroundResource(R.drawable.toast_custom_bg);
		textView = new TextView(context);
		textView.setText(text);
		textView.setTextColor(Color.parseColor("#000000"));
		textView.setTextSize(20);
		textView.setPadding(20, 12, 20, 12);
		textView.setGravity(Gravity.CENTER);
		toastView.addView(textView, 0);
		return toastView;
	}

	public static ToastCustom makeText(Context context, CharSequence text, double time) {
		if (toastCustom == null) {
			toastCustom = new ToastCustom(context, text, time);
		} else {
			setText(text);
		}
		return toastCustom;
	}

	public static ToastCustom makeTextAndIcon(Context context, CharSequence text, double time, int resIconId) {
		if (toastCustom == null) {
			toastCustom = new ToastCustom(context, text, time);
			LinearLayout toastView = (LinearLayout) toastCustom.getView();
			ImageView imageView = new ImageView(context);
			imageView.setImageResource(resIconId);
			toastView.addView(imageView, 0);
		} else {
			setText(text);
		}
		return toastCustom;
	}

	public static ToastCustom makeTextAndAnim(Context context, CharSequence text, double time, int resAnimId) {
		if (toastCustom == null) {
			toastCustom = new ToastCustom(context, text, time);
		} else {
			setText(text);
		}
		return toastCustom;
	}

	public static ToastCustom setView(View view) {
		mView = view;
		return toastCustom;
	}

	public static View getView() {
		return mView;
	}

	private static void setText(CharSequence message) {
		textView.setText(message);
	}

	public static ToastCustom setGravity(int gravity, int xOffset, int yOffset) {
		params.gravity = gravity;
		params.x = xOffset;
		params.y = yOffset;
		return toastCustom;
	}

	public void show() {
		if (mHandler == null) {
			mHandler = new MyHandler();
			mWindowManager.addView(mView, params);
			Log.d("ToastCustom", "show:"+time);
			mHandler.sendEmptyMessageDelayed(MESSAGE_WHAT, (long) (time));
		}
	}

	private void cancel() {
		mWindowManager.removeView(mView);
		mView = null;
		toastCustom = null;
		mHandler = null;
	}

	private class MyHandler extends Handler {
		@Override
		public void handleMessage(Message msg) {
			switch (msg.what) {
			case MESSAGE_WHAT:
				Log.d("ToastCustom", "dismiss:");
				cancel();
				break;
			}
		}
	}
}
