package com.tw.service;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class RadarView extends View {
	public RadarView(Context context) {
		super(context);
	}
	
	public RadarView(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	private int mFLR, mFCLR, mFCRR, mFRR;
	private int mRLR, mRCLR, mRCRR, mRRR;
	
	public void setFRadar(int l, int cl, int cr, int r) {
		mFLR = l > mR1 ? mR1 : l;
		mFCLR = cl > mR1 ? mR1 : cl;
		mFCRR = cr > mR1 ? mR1 : cr;
		mFRR = r > mR1 ? mR1 : r;
	}
	
	public void setRRadar(int l, int cl, int cr, int r) {
		mRLR = l > mR1 ? mR1 : l;
		mRCLR = cl > mR1 ? mR1 : cl;
		mRCRR = cr > mR1 ? mR1 : cr;
		mRRR = r > mR1 ? mR1 : r;
	}
	
	@Override
	protected void onDraw(Canvas canvas) {
		if(mFLRadarArc != null) {
			mFLRadarArc.drawR(canvas, mFLR);
		}
		if(mFCLRadarArc != null) {
			mFCLRadarArc.drawR(canvas, mFCLR);
		}
		if(mFCRRadarArc != null) {
			mFCRRadarArc.drawR(canvas, mFCRR);
		}
		if(mFRRadarArc != null) {
			mFRRadarArc.drawR(canvas, mFRR);
		}
		if(mRLRadarArc != null) {
			mRLRadarArc.drawR(canvas, mRLR);
		}
		if(mRCLRadarArc != null) {
			mRCLRadarArc.drawR(canvas, mRCLR);
		}
		if(mRCRRadarArc != null) {
			mRCRRadarArc.drawR(canvas, mRCRR);
		}
		if(mRRRadarArc != null) {
			mRRRadarArc.drawR(canvas, mRRR);
		}
		super.onDraw(canvas);
	}
	
	private RadarArc mFLRadarArc = null;
	private RadarArc mFCLRadarArc = null;
	private RadarArc mFCRRadarArc = null;
	private RadarArc mFRRadarArc = null;
	private RadarArc mRLRadarArc = null;
	private RadarArc mRCLRadarArc = null;
	private RadarArc mRCRRadarArc = null;
	private RadarArc mRRRadarArc = null;

	private int mR0, mR1 = 10, mRRed = 2;
	public void setR(int r0, int r1, int rred) {
		mR0 = r0;
		mR1 = r1;
		mRRed = rred;
	}
	
	private int mPercent;
	public void setPercent(int percent) {
		mPercent = percent;
	}
	
	private int mA0, mA;
	public void setAngle(int a0, int a) {
		mA0 = a0;
		mA = a;
	}
	
	private void setFRadarArc(RadarArc radarArc, int w, int h, int a0, int a) {
		if(w < h) {
			radarArc.x0 = w / 2;
			radarArc.y0 = w / 2;
			radarArc.x1 = 0;
		} else {
			radarArc.x0 = h / 2;
			radarArc.y0 = h / 2;
			radarArc.x1 = 0;
		}
		radarArc.dx = (radarArc.x1 - radarArc.x0) / (radarArc.r1 - radarArc.r0);
		radarArc.a0 = a0;
		radarArc.a = a;
	}
	
	private void setRRadarArc(RadarArc radarArc, int w, int h, int a0, int a) {
		if(w < h) {
			radarArc.x0 = w / 2;
			radarArc.y0 = h - w / 2;
			radarArc.x1 = 0;
		} else {
			radarArc.x0 = w - h / 2;
			radarArc.y0 = h / 2;
			radarArc.x1 = w - h;
		}
		radarArc.dx = (radarArc.x1 - radarArc.x0) / (radarArc.r1 - radarArc.r0);
		radarArc.a0 = a0;
		radarArc.a = a;
	}
	
	@Override
	protected void onSizeChanged(int w, int h, int oldw, int oldh) {
		if(mFLRadarArc == null) {
			mFLRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setFRadarArc(mFLRadarArc, w, h, mA0 + mA * 3, mA);
		if(mFCLRadarArc == null) {
			mFCLRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setFRadarArc(mFCLRadarArc, w, h, mA0 + mA * 2, mA);
		if(mFCRRadarArc == null) {
			mFCRRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setFRadarArc(mFCRRadarArc, w, h, mA0 + mA, mA);
		if(mFRRadarArc == null) {
			mFRRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setFRadarArc(mFRRadarArc, w, h, mA0, mA);

		if(mRLRadarArc == null) {
			mRLRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setRRadarArc(mRLRadarArc, w, h, mA0 - 180, mA);
		if(mRCLRadarArc == null) {
			mRCLRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setRRadarArc(mRCLRadarArc, w, h, mA0 - 180 + mA, mA);
		if(mRCRRadarArc == null) {
			mRCRRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setRRadarArc(mRCRRadarArc, w, h, mA0 - 180 + mA * 2, mA);
		if(mRRRadarArc == null) {
			mRRRadarArc = new RadarArc(mR0, mR1, mRRed, mPercent);
		}
		setRRadarArc(mRRRadarArc, w, h, mA0 - 180 + mA * 3, mA);
	}
	
	private class RadarArc {
//		public RadarArc() {
//			
//		}
		
		public RadarArc(int sr0, int sr1, int srred, int sp) {
			r0 = sr0;
			r1 = sr1;
			rred = srred;
			percent = sp;
		}
		
		int x1;
		int r0, r1, rred;
		
		public void drawR(Canvas canvas, int r) {
			int i = 0;
			for(; (i < r) && (i < rred); i++) {
				Paint paint = new Paint();
				paint.setColor(Color.RED);
				paint.setAntiAlias(true);
				drawdX(canvas, paint, (i - r0) * (x1 - x0) / (r1 - r0) + x0);
			}
			for(; i < r; i++ ) {
				Paint paint = new Paint();
				paint.setColor(Color.GREEN);
				paint.setAntiAlias(true);
				drawdX(canvas, paint, (i - r0) * (x1 - x0) / (r1 - r0) + x0);
			}
		}
		
		int dx; // = (x1 - x0) / (r1 - r0)
		int percent;
		
		public void drawdX(Canvas canvas, Paint paint, int x) {
			int ddx = (int)(dx * percent / 100.0f + 0.5f);
			for(int i = 0; i > dx - ddx; i--) {
				drawX(canvas, paint, x + i);
			}
		}
		
		int x0, y0;
		int a0, a;
		
		public void drawX(Canvas canvas, Paint paint, int x) {
			canvas.drawArc(new RectF(x, y0 + x - x0, x0 * 2 - x, y0 + x0 -x), a0, a, false, paint);
		}
	}
}
