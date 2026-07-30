package com.loris.riseup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Single-segment cubic-bezier timing-curve editor: fixed endpoints at (0,0)/(1,1), two
 * draggable control-point handles. Same 4 control points drive both this view's drawing
 * (Path.cubicTo) and the actual server-side/CubicBezierEasing math — this view only
 * visualizes the curve shape, it doesn't sample it.
 */
public class BezierEditorView extends View {

    private static final float MIN_Y = -0.5f;
    private static final float MAX_Y = 1.5f;
    private static final float HANDLE_RADIUS_DP = 10f;
    private static final float HIT_RADIUS_DP = 24f;

    public interface OnEasingChangedListener {
        void onEasingChanged(float x1, float y1, float x2, float y2);
    }

    private float x1 = 0.25f;
    private float y1 = 0.1f;
    private float x2 = 0.75f;
    private float y2 = 0.9f;

    private OnEasingChangedListener listener;
    private int draggingHandle = -1; // 1 or 2, -1 = none

    private final Paint curvePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path curvePath = new Path();

    public BezierEditorView(Context context) {
        super(context);
        init();
    }

    public BezierEditorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        curvePaint.setColor(Color.parseColor("#B74593"));
        curvePaint.setStyle(Paint.Style.STROKE);
        curvePaint.setStrokeWidth(dp(3));

        guidePaint.setColor(Color.parseColor("#D9D3C6"));
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(dp(1.5f));

        handlePaint.setColor(Color.parseColor("#141414"));
        handlePaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.parseColor("#8A857A"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
    }

    public void setEasing(float x1, float y1, float x2, float y2) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        invalidate();
    }

    public void setOnEasingChangedListener(OnEasingChangedListener listener) {
        this.listener = listener;
    }

    public float getX1() {
        return x1;
    }

    public float getY1() {
        return y1;
    }

    public float getX2() {
        return x2;
    }

    public float getY2() {
        return y2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        RectF bounds = plotBounds();
        canvas.drawRect(bounds, borderPaint);

        float[] p0 = toScreen(bounds, 0f, 0f);
        float[] p1 = toScreen(bounds, x1, y1);
        float[] p2 = toScreen(bounds, x2, y2);
        float[] p3 = toScreen(bounds, 1f, 1f);

        canvas.drawLine(p0[0], p0[1], p1[0], p1[1], guidePaint);
        canvas.drawLine(p3[0], p3[1], p2[0], p2[1], guidePaint);

        curvePath.reset();
        curvePath.moveTo(p0[0], p0[1]);
        curvePath.cubicTo(p1[0], p1[1], p2[0], p2[1], p3[0], p3[1]);
        canvas.drawPath(curvePath, curvePaint);

        canvas.drawCircle(p1[0], p1[1], dp(HANDLE_RADIUS_DP), handlePaint);
        canvas.drawCircle(p2[0], p2[1], dp(HANDLE_RADIUS_DP), handlePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        RectF bounds = plotBounds();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                draggingHandle = nearestHandle(bounds, event.getX(), event.getY());
                return draggingHandle != -1;
            case MotionEvent.ACTION_MOVE:
                if (draggingHandle != -1) {
                    float[] value = toValue(bounds, event.getX(), event.getY());
                    float clampedX = Math.max(0f, Math.min(1f, value[0]));
                    float clampedY = Math.max(MIN_Y, Math.min(MAX_Y, value[1]));
                    if (draggingHandle == 1) {
                        x1 = clampedX;
                        y1 = clampedY;
                    } else {
                        x2 = clampedX;
                        y2 = clampedY;
                    }
                    invalidate();
                    if (listener != null) {
                        listener.onEasingChanged(x1, y1, x2, y2);
                    }
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
                performClick();
                draggingHandle = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                draggingHandle = -1;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private int nearestHandle(RectF bounds, float touchX, float touchY) {
        float[] p1 = toScreen(bounds, x1, y1);
        float[] p2 = toScreen(bounds, x2, y2);
        float hitRadiusPx = dp(HIT_RADIUS_DP);

        double d1 = distance(touchX, touchY, p1[0], p1[1]);
        double d2 = distance(touchX, touchY, p2[0], p2[1]);

        if (d1 <= hitRadiusPx && d1 <= d2) {
            return 1;
        }
        if (d2 <= hitRadiusPx) {
            return 2;
        }
        return -1;
    }

    private static double distance(float ax, float ay, float bx, float by) {
        return Math.hypot(ax - bx, ay - by);
    }

    private RectF plotBounds() {
        float padding = dp(HANDLE_RADIUS_DP) + dp(4);
        return new RectF(padding, padding, getWidth() - padding, getHeight() - padding);
    }

    /** Maps a (x in [0,1], y in [MIN_Y, MAX_Y]) curve-space point to screen coordinates. */
    private float[] toScreen(RectF bounds, float x, float y) {
        float screenX = bounds.left + x * bounds.width();
        float normalizedY = (y - MIN_Y) / (MAX_Y - MIN_Y);
        float screenY = bounds.bottom - normalizedY * bounds.height();
        return new float[]{screenX, screenY};
    }

    /** Inverse of toScreen: maps a screen point back to (x, y) curve-space, unclamped. */
    private float[] toValue(RectF bounds, float screenX, float screenY) {
        float x = (screenX - bounds.left) / bounds.width();
        float normalizedY = (bounds.bottom - screenY) / bounds.height();
        float y = MIN_Y + normalizedY * (MAX_Y - MIN_Y);
        return new float[]{x, y};
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
