package com.tw.service;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;


public class ReverseLineRuler extends View {

    private static final String TAG = "ReversePathView";

    private static final String POINT1 = "Point1";
    private static final String POINT2 = "Point2";
    private static final String POINT3 = "Point3";
    private static final String POINT4 = "Point4";

    private Paint lineRulerPaint;
    private Path lineRulerPath;

    private int viewWith;
    private int viewHeight;

    Point pointStart;
    Point pointMiddle;
    Point pointEnd;


    ArrayList<Point> rectPointList = new ArrayList<Point>();
    ArrayList<Point> sidePointList = new ArrayList<Point>();
    ArrayList<Point> allRectPointList = new ArrayList<Point>();//梯形上的所有点，包括四个顶点和斜边的的各3个点，共10个点

    private int paintColor = Color.argb(255, 255, 102, 0);

    private Context context;


    /*梯形轨迹初始信息*/

    int echelonRecTopWith = 202;//梯形上宽
    int echelonRecBottomWith = 696;//梯形下宽
    int echelonRecTopHeight = 204;//梯形高

    int paddingBottom = 75;

    private SharedPreferences sp;

    private boolean defaultLineRuler;
    private LineRulerState lineRulerState;

    public ReverseLineRuler(Context context) {
        super(context);
        this.context = context;
        init();
    }

    public ReverseLineRuler(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
        init();
    }

    public ReverseLineRuler(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.context = context;
        init();
    }

    private void init() {

        for (int i = 0; i < 10; i++) {//初始化,总共十个点
            allRectPointList.add(new Point(0, 0));
        }

        lineRulerPath = new Path();

        lineRulerPaint = new Paint();
        lineRulerPaint.setAntiAlias(true);
        lineRulerPaint.setStyle(Paint.Style.STROKE);
        lineRulerPaint.setStrokeWidth(10);
        lineRulerPaint.setColor(paintColor);
        lineRulerPaint.setStrokeCap(Paint.Cap.ROUND);//圆形线帽

        lineRulerPaint.setStyle(Paint.Style.STROKE);
        lineRulerPaint.setColor(paintColor);

        pointStart = new Point();
        pointMiddle = new Point();
        pointEnd = new Point();

        sp = context.getSharedPreferences(TAG, Context.MODE_PRIVATE);

    }

    Point pointLeftBottom = new Point();//左下角
    Point pointLeftTop = new Point();//左上角
    Point pointRightTop = new Point();//右上角
    Point pointRightBottom = new Point();//右下角


    Point pl1 = new Point();//左斜边点1
    Point pl2 = new Point();//左斜边点2
    Point pl3 = new Point();//左斜边点3

    Point pr1 = new Point();//右斜边点1
    Point pr2 = new Point();//右斜边点2
    Point pr3 = new Point();//右斜边点3

    private void initData() {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int screenWith = dm.widthPixels;
        int screenHeight = dm.heightPixels;

        if (screenWith == 1024) {

            echelonRecTopWith = 258;
            echelonRecBottomWith = 890;
            echelonRecTopHeight = 256;

            paddingBottom = dp2px(context, 94);

        } else {
            echelonRecTopWith = 202;
            echelonRecBottomWith = 696;
            echelonRecTopHeight = 204;

            paddingBottom = dp2px(context, 75);
        }

        rectPointList.clear();

        pointLeftBottom = getDataFromSP(POINT1);
        if (pointLeftBottom == null || defaultLineRuler) {//如果本地没有保存point的数据，或者defaultLineRuler=true,则使用默认数据
            pointLeftBottom = new Point();
            pointLeftBottom.x = viewWith / 2 - echelonRecBottomWith / 2;
            pointLeftBottom.y = viewHeight - paddingBottom;

        }
        rectPointList.add(pointLeftBottom);
        allRectPointList.set(0, pointLeftBottom);

        int tempW = (echelonRecBottomWith - echelonRecTopWith) / 2;
        pointLeftTop = getDataFromSP(POINT2);
        if (pointLeftTop == null || defaultLineRuler) {
            pointLeftTop = new Point();
            pointLeftTop.x = pointLeftBottom.x + tempW;
            pointLeftTop.y = pointLeftBottom.y - echelonRecTopHeight;
        }
        rectPointList.add(pointLeftTop);
        allRectPointList.set(4, pointLeftTop);

        pointRightTop = getDataFromSP(POINT3);
        if (pointRightTop == null || defaultLineRuler) {
            pointRightTop = new Point();
            pointRightTop.x = pointLeftTop.x + echelonRecTopWith;
            pointRightTop.y = pointLeftTop.y;
        }
        rectPointList.add(pointRightTop);
        allRectPointList.set(5, pointRightTop);

        pointRightBottom = getDataFromSP(POINT4);
        if (pointRightBottom == null || defaultLineRuler) {
            pointRightBottom = new Point();
            pointRightBottom.x = viewWith / 2 + echelonRecBottomWith / 2;
            pointRightBottom.y = viewHeight - paddingBottom;
        }
        rectPointList.add(pointRightBottom);
        allRectPointList.set(9, pointRightBottom);

        resetSidePoint(pointLeftBottom, pointLeftTop, pointRightTop, pointRightBottom);

        defaultLineRuler = false;

    }

    private void resetSidePoint(Point point1, Point point2, Point point3, Point point4) {

        sidePointList.clear();

        int tempWL = point2.x - point1.x;
        int echelonRecTopHeightL = point1.y - point2.y;


        int tempWR = point4.x - point3.x;
        int echelonRecTopHeightR = point4.y - point3.y;

        pl1.x = (int) (point1.x + 0.25 * tempWL);
        pl1.y = (int) (point1.y - (echelonRecTopHeightL * 0.25));
        sidePointList.add(pl1);
        allRectPointList.set(1, pl1);

        pl2.x = (int) (point1.x + 0.5 * tempWL);
        pl2.y = (int) (point1.y - (echelonRecTopHeightL * 0.5));
        sidePointList.add(pl2);
        allRectPointList.set(2, pl2);

        pl3.x = (int) (point1.x + 0.75 * tempWL);
        pl3.y = (int) (point1.y - (echelonRecTopHeightL * 0.75));
        sidePointList.add(pl3);
        allRectPointList.set(3, pl3);

        /*----------------------*/

        pr1.x = (int) (point4.x - 0.25 * tempWR);
        pr1.y = (int) (point4.y - (echelonRecTopHeightR * 0.25));
        sidePointList.add(pr1);
        allRectPointList.set(8, pr1);//注意添加的位置，这个点是最靠近底部的点

        pr2.x = (int) (point4.x - 0.5 * tempWR);
        pr2.y = (int) (point4.y - (echelonRecTopHeightR * 0.5));
        sidePointList.add(pr2);
        allRectPointList.set(7, pr2);

        pr3.x = (int) (point4.x - 0.75 * tempWR);
        pr3.y = (int) (point4.y - (echelonRecTopHeightR * 0.75));
        sidePointList.add(pr3);
        allRectPointList.set(6, pr3);

    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        viewWith = getMeasuredWidth();
        viewHeight = getMeasuredHeight();
        initData();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawLineRulerPath(canvas);
        if (lineRulerState == LineRulerState.Adjust) {
            drawIndicate(canvas);
        }

    }

    private void drawIndicate(Canvas canvas) {
        Bitmap mBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.line_point);

        canvas.drawBitmap(mBitmap, rectPointList.get(0).x - mBitmap.getWidth() / 2, rectPointList.get(0).y - mBitmap.getHeight() / 2, new Paint());
        canvas.drawBitmap(mBitmap, rectPointList.get(1).x - mBitmap.getWidth() / 2, rectPointList.get(1).y - mBitmap.getHeight() / 2, new Paint());
        canvas.drawBitmap(mBitmap, rectPointList.get(2).x - mBitmap.getWidth() / 2, rectPointList.get(2).y - mBitmap.getHeight() / 2, new Paint());
        canvas.drawBitmap(mBitmap, rectPointList.get(3).x - mBitmap.getWidth() / 2, rectPointList.get(3).y - mBitmap.getHeight() / 2, new Paint());

    }

    private void drawLineRulerPath(Canvas canvas) {
        if (rectPointList.size() == 0) {
            return;
        }

        lineRulerPath.reset();
        lineRulerPaint.setColor(paintColor);
        lineRulerPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        lineRulerPaint.setStrokeWidth(3);

        for (int i = 0; i < sidePointList.size(); i++) {
            lineRulerPath.moveTo(sidePointList.get(i).x, sidePointList.get(i).y);
            if (i < 3) {
                lineRulerPath.lineTo(sidePointList.get(i + 3).x, sidePointList.get(i + 3).y);
            }
        }
        canvas.drawPath(lineRulerPath, lineRulerPaint);

        /*--------------------------------*/


//        for (int i = 0; i < rectPointList.size(); i++) {
//            if (i == 0) {
//                lineRulerPath.moveTo(rectPointList.get(0).x, rectPointList.get(0).y);
//            } else {
//                lineRulerPath.lineTo(rectPointList.get(i).x, rectPointList.get(i).y);
//            }
//        }
//
        for (int i = 0; i < allRectPointList.size() - 1; i++) {
            int color = 0;
            if (i == 0 || i == 8) {
                color = Color.argb(0xff, 0xff, 0x00, 0x00);//红色

            } else if (i == 1 || i == 2||i == 6 || i == 7) {
                color = Color.argb(0xff, 0xff, 0xff, 0x00);//黄色

            } else if (i == 3 || i == 4 || i == 5) {
                color = Color.argb(0xff, 0x00, 0xff, 0x00);//绿色

            } else {
                color = Color.GREEN;
            }
            drawLinePart(canvas, lineRulerPath, lineRulerPaint, color, allRectPointList.get(i), allRectPointList.get(i + 1));


        }
    }

    private void drawLinePart(Canvas canvas, Path path, Paint paint, int lineColor, Point startPoint, Point endPoint) {
        path.reset();
        paint.setColor(lineColor);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6);
        path.moveTo(startPoint.x, startPoint.y);
        path.lineTo(endPoint.x, endPoint.y);
        canvas.drawPath(path, paint);
    }

    public enum TouchAreaTypeEnum {
        LeftBottomPoint,
        LeftTopPoint,
        RightTopPoint,
        RightBottomPoint,
        TopLine,
        Illegal
    }

    public enum LineRulerState {
        Adjust,
        Normal
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        this.getParent().requestDisallowInterceptTouchEvent(true);

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                updateOnTouch(event);
                break;
            case MotionEvent.ACTION_MOVE:
                updateOnTouch(event);
                break;
            case MotionEvent.ACTION_UP:
                updateOnTouch(event);
                this.getParent().requestDisallowInterceptTouchEvent(false);
                break;
            case MotionEvent.ACTION_CANCEL:
                this.getParent().requestDisallowInterceptTouchEvent(false);
                break;
        }
        if (lineRulerState==LineRulerState.Adjust) {
        	return true;
		}
        return super.onTouchEvent(event);
    }

    private void updateOnTouch(MotionEvent event) {

        if (lineRulerState != LineRulerState.Adjust) {
            return;
        }

        switch (validateTouch(event.getX(), event.getY())) {
            case LeftBottomPoint: {
                Point newPoint = new Point((int) event.getX(), (int) event.getY());
                rectPointList.set(0, newPoint);
                allRectPointList.set(0, newPoint);
            }
            break;
            case LeftTopPoint: {
                Point newPoint = new Point((int) event.getX(), (int) event.getY());
                rectPointList.set(1, newPoint);
                allRectPointList.set(4, newPoint);
            }
            break;
            case RightTopPoint: {
                Point newPointRight = new Point((int) event.getX(), (int) event.getY());
                rectPointList.set(2, newPointRight);
                allRectPointList.set(5, newPointRight);
            }
            break;
            case RightBottomPoint: {
                Point newPoint = new Point((int) event.getX(), (int) event.getY());
                rectPointList.set(3, newPoint);
                allRectPointList.set(9, newPoint);
            }
            break;
            case TopLine: {
                Point newPointLeft = new Point(rectPointList.get(1).x, (int) event.getY());
                Point newPointRight = new Point(rectPointList.get(2).x, (int) event.getY());
                rectPointList.set(1, newPointLeft);
                rectPointList.set(2, newPointRight);
                allRectPointList.set(4, newPointLeft);
                allRectPointList.set(5, newPointRight);
            }
            break;
            case Illegal://非合法触摸区域
                return;
        }
        resetSidePoint(rectPointList.get(0), rectPointList.get(1), rectPointList.get(2), rectPointList.get(3));

        invalidate();
    }


    private TouchAreaTypeEnum validateTouch(float xPos, float yPos) {

        Point pointLeftBottom = rectPointList.get(0);
        Point pointLeftTop = rectPointList.get(1);
        Point pointRightTop = rectPointList.get(2);
        Point pointRightBottom = rectPointList.get(3);

        float plbMinX = pointLeftBottom.x - dp2px(context, 32);
        float plbMaxX = pointLeftBottom.x + dp2px(context, 32);
        float plbMinY = pointLeftBottom.y - dp2px(context, 32);
        float plbMaxY = pointLeftBottom.y + dp2px(context, 32);

        float pltMinX = pointLeftTop.x - dp2px(context, 32);
        float pltMaxX = pointLeftTop.x + dp2px(context, 32);
        float pltMinY = pointLeftTop.y - dp2px(context, 32);
        float pltMaxY = pointLeftTop.y + dp2px(context, 32);

        float prtMinX = pointRightTop.x - dp2px(context, 32);
        float prtMaxX = pointRightTop.x + dp2px(context, 32);
        float prtMinY = pointRightTop.y - dp2px(context, 32);
        float prtMaxY = pointRightTop.y + dp2px(context, 32);

        float prbMinX = pointRightBottom.x - dp2px(context, 32);
        float prbMaxX = pointRightBottom.x + dp2px(context, 32);
        float prbMinY = pointRightBottom.y - dp2px(context, 32);
        float prbMaxY = pointRightBottom.y + dp2px(context, 32);

        if ((xPos > plbMinX && xPos < plbMaxX) && (yPos > plbMinY && yPos < plbMaxY)) {//触摸位置是左下方点
            return TouchAreaTypeEnum.LeftBottomPoint;
        } else if ((xPos > pltMinX && xPos < pltMaxX) && (yPos > pltMinY && yPos < pltMaxY)) {//触摸位置是左上方点
            return TouchAreaTypeEnum.LeftTopPoint;
        } else if ((xPos > prtMinX && xPos < prtMaxX) && (yPos > prtMinY && yPos < prtMaxY)) {//触摸位置是右上方点
            return TouchAreaTypeEnum.RightTopPoint;
        } else if ((xPos > prbMinX && xPos < prbMaxX) && (yPos > prbMinY && yPos < prbMaxY)) {//触摸位置是右上方点
            return TouchAreaTypeEnum.RightBottomPoint;
        } else if ((xPos > pltMinX && xPos < prtMinX) && (xPos > pltMinY && yPos < pltMaxY)) {//触摸位置是顶端横线
            return TouchAreaTypeEnum.TopLine;
        } else {
            return TouchAreaTypeEnum.Illegal;
        }

    }

    public static int dp2px(Context context, float dpVal) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                dpVal, context.getResources().getDisplayMetrics());
    }

    public static float px2dp(Context context, float pxVal) {
        final float scale = context.getResources().getDisplayMetrics().density;
        return (pxVal / scale);
    }

    //保存数据
    private void saveData2SP() {

        SharedPreferences.Editor editor = sp.edit();

        editor.putString(POINT1, rectPointList.get(0).toString());
        editor.putString(POINT2, rectPointList.get(1).toString());
        editor.putString(POINT3, rectPointList.get(2).toString());
        editor.putString(POINT4, rectPointList.get(3).toString());
        editor.apply();

    }

    //获取数据
    public Point getDataFromSP(String key) {
        try {
            String string = sp.getString(key, null);
            if (string != null) {
                String dataTemp = string.substring(6, string.length() - 1);
                String[] data = dataTemp.split(",");
                return new Point(Integer.valueOf(data[0].trim()), Integer.valueOf(data[1].trim()));
            } else {
                return null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

    }

    //重置标尺线
    public void resetLineRuler() {
        defaultLineRuler = true;
        initData();
        invalidate();

    }

    //调节标尺线
    public void adjustLineRuler() {
        lineRulerState = LineRulerState.Adjust;
        invalidate();
    }


    //保存标尺线
    public void saveLineRuler() {
        saveData2SP();
        lineRulerState = LineRulerState.Normal;
        invalidate();
    }

}
