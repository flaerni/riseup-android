package com.loris.riseup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Progression chart and timeline view for custom light sequences.
 * Displays:
 * 1. A full-contrast color gradient strip along the bottom (always sampled at Value = 1.0 so
 *    colors are never obscured by low brightness).
 * 2. An interactive 2D progression chart with toggleable curve editing (Brightness vs Saturation)
 *    where keyframe nodes can be dragged horizontally to change time and vertically to adjust
 *    the curve value.
 * 3. Curve segments mathematically rendered using each keyframe's cubic-bezier easing.
 */
public class SequenceTimelineView extends View {

    public enum CurveMode {
        BRIGHTNESS,
        SATURATION
    }

    static final long MIN_GAP_MS = 100;
    private static final float HANDLE_RADIUS_DP = 9f;
    private static final float HIT_RADIUS_DP = 28f;
    private static final float TAP_SLOP_DP = 8f;
    private static final int GRADIENT_SAMPLES = 32;
    private static final int CURVE_SUBDIVISIONS = 24;

    public interface OnKeyframeTappedListener {
        void onKeyframeTapped(int index);
    }

    public interface OnSegmentTappedListener {
        void onSegmentTapped(int index);
    }

    public interface OnSequenceChangedListener {
        void onSequenceChanged();
    }

    private List<Keyframe> keyframes = new ArrayList<>();
    private CurveMode curveMode = CurveMode.BRIGHTNESS;
    private int draggingIndex = -1;
    private float touchDownX;
    private float touchDownY;
    private boolean moved;

    private OnKeyframeTappedListener keyframeTappedListener;
    private OnSegmentTappedListener segmentTappedListener;
    private OnSequenceChangedListener sequenceChangedListener;

    // Paints
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeCurvePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeCurveFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inactiveCurvePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleInnerDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path curvePath = new Path();
    private final Path fillPath = new Path();
    private final int[] gradientColors = new int[GRADIENT_SAMPLES];
    private final float[] gradientPositions = new float[GRADIENT_SAMPLES];
    private Sequence previewSequence;

    public SequenceTimelineView(Context context) {
        super(context);
        init();
    }

    public SequenceTimelineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SequenceTimelineView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        trackBorderPaint.setColor(Color.parseColor("#141414"));
        trackBorderPaint.setStyle(Paint.Style.STROKE);
        trackBorderPaint.setStrokeWidth(dp(1.5f));

        gridPaint.setColor(Color.parseColor("#D9D3C6"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1f));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(4)}, 0));

        gridTextPaint.setColor(Color.parseColor("#8A857A"));
        gridTextPaint.setTextSize(dp(9));
        gridTextPaint.setStyle(Paint.Style.FILL);

        activeCurvePaint.setStyle(Paint.Style.STROKE);
        activeCurvePaint.setStrokeWidth(dp(3));

        activeCurveFillPaint.setStyle(Paint.Style.FILL);

        inactiveCurvePaint.setColor(Color.parseColor("#8A857A"));
        inactiveCurvePaint.setStyle(Paint.Style.STROKE);
        inactiveCurvePaint.setStrokeWidth(dp(1.5f));
        inactiveCurvePaint.setPathEffect(new DashPathEffect(new float[]{dp(3), dp(3)}, 0));

        handlePaint.setStyle(Paint.Style.FILL);

        handleBorderPaint.setColor(Color.parseColor("#141414"));
        handleBorderPaint.setStyle(Paint.Style.STROKE);
        handleBorderPaint.setStrokeWidth(dp(2f));

        handleInnerDotPaint.setColor(Color.parseColor("#F3EFE6"));
        handleInnerDotPaint.setStyle(Paint.Style.FILL);

        guideLinePaint.setColor(Color.parseColor("#D9D3C6"));
        guideLinePaint.setStyle(Paint.Style.STROKE);
        guideLinePaint.setStrokeWidth(dp(1f));
        guideLinePaint.setPathEffect(new DashPathEffect(new float[]{dp(2), dp(2)}, 0));
    }

    public void setKeyframes(List<Keyframe> keyframes) {
        this.keyframes = keyframes != null ? keyframes : new ArrayList<>();
        this.previewSequence = new Sequence(this.keyframes);
        invalidate();
    }

    public List<Keyframe> getKeyframes() {
        return keyframes;
    }

    public void setCurveMode(CurveMode mode) {
        if (this.curveMode != mode) {
            this.curveMode = mode;
            invalidate();
        }
    }

    public CurveMode getCurveMode() {
        return curveMode;
    }

    public void setOnKeyframeTappedListener(OnKeyframeTappedListener listener) {
        this.keyframeTappedListener = listener;
    }

    public void setOnSegmentTappedListener(OnSegmentTappedListener listener) {
        this.segmentTappedListener = listener;
    }

    public void setOnSequenceChangedListener(OnSequenceChangedListener listener) {
        this.sequenceChangedListener = listener;
    }

    private long totalDurationMs() {
        if (keyframes.isEmpty()) {
            return 0;
        }
        return keyframes.get(keyframes.size() - 1).getOffsetMs();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        float stripHeight = dp(20);
        float labelWidth = dp(24);
        float padRight = dp(10);
        float padTop = dp(10);
        float padBottom = dp(6);

        float plotLeft = labelWidth;
        float plotRight = width - padRight;
        float plotTop = padTop;
        float plotBottom = height - stripHeight - padBottom - dp(10);
        float plotWidth = Math.max(1f, plotRight - plotLeft);
        float plotHeight = Math.max(1f, plotBottom - plotTop);

        float stripTop = plotBottom + dp(8);
        float stripBottom = stripTop + stripHeight;

        long totalDuration = totalDurationMs();

        // 1. Draw Grid lines & percentage labels (0%, 50%, 100%)
        drawGrid(canvas, plotLeft, plotRight, plotTop, plotBottom, plotHeight);

        // 2. Draw Inactive & Active curves
        if (keyframes.size() >= 2 && totalDuration > 0) {
            CurveMode inactiveMode = (curveMode == CurveMode.BRIGHTNESS)
                    ? CurveMode.SATURATION : CurveMode.BRIGHTNESS;

            // Draw Inactive curve (subtle dashed line)
            drawCurve(canvas, inactiveMode, plotLeft, plotWidth, plotTop, plotHeight, totalDuration, false);

            // Draw Active curve (prominent with fill)
            drawCurve(canvas, curveMode, plotLeft, plotWidth, plotTop, plotHeight, totalDuration, true);
        }

        // 3. Draw Full-Contrast Gradient Preview Strip
        if (keyframes.size() >= 2 && totalDuration > 0) {
            for (int i = 0; i < GRADIENT_SAMPLES; i++) {
                float fraction = (float) i / (GRADIENT_SAMPLES - 1);
                long elapsedMs = Math.round(fraction * totalDuration);
                float[] hsv = SequenceColorSampler.hsvAtElapsed(previewSequence, elapsedMs);
                // FULL CONTRAST: Use Brightness = 1.0f so colors are always vibrant and visible!
                int[] rgb = HsvRgb.toRgb(hsv[0], hsv[1], 1.0f);
                gradientColors[i] = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
                gradientPositions[i] = fraction;
            }
            trackPaint.setShader(new LinearGradient(plotLeft, 0, plotRight, 0, gradientColors, gradientPositions, Shader.TileMode.CLAMP));
            RectF stripRect = new RectF(plotLeft, stripTop, plotRight, stripBottom);
            canvas.drawRoundRect(stripRect, dp(4), dp(4), trackPaint);
            canvas.drawRoundRect(stripRect, dp(4), dp(4), trackBorderPaint);
        }

        // 4. Draw Keyframe Handles and vertical guide lines
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe k = keyframes.get(i);
            float x = mapOffsetToX(k.getOffsetMs(), totalDuration, plotLeft, plotWidth);
            float activeVal = (curveMode == CurveMode.BRIGHTNESS) ? k.getBrightness() : k.getSaturation();
            float y = mapValueToY(activeVal, plotTop, plotHeight);

            // Guide line connecting handle to strip
            canvas.drawLine(x, y, x, stripBottom, guideLinePaint);

            // Stop pin mark on the gradient strip
            canvas.drawCircle(x, (stripTop + stripBottom) / 2f, dp(4), handleBorderPaint);
            canvas.drawCircle(x, (stripTop + stripBottom) / 2f, dp(2.5f), handleInnerDotPaint);

            // Keyframe handle on the active curve
            int[] rgb = HsvRgb.toRgb(k.getHue(), k.getSaturation(), 1.0f);
            handlePaint.setColor(0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2]);

            float handleRadius = dp(HANDLE_RADIUS_DP);
            if (i == draggingIndex) {
                handleRadius = dp(HANDLE_RADIUS_DP + 2f);
            }

            canvas.drawCircle(x, y, handleRadius, handlePaint);
            canvas.drawCircle(x, y, handleRadius, handleBorderPaint);
            canvas.drawCircle(x, y, dp(2.5f), handleInnerDotPaint);
        }
    }

    private void drawGrid(Canvas canvas, float left, float right, float top, float bottom, float height) {
        // 100% line
        canvas.drawLine(left, top, right, top, gridPaint);
        canvas.drawText("100%", dp(2), top + dp(3.5f), gridTextPaint);

        // 50% line
        float midY = top + height * 0.5f;
        canvas.drawLine(left, midY, right, midY, gridPaint);
        canvas.drawText("50%", dp(2), midY + dp(3.5f), gridTextPaint);

        // 0% line
        canvas.drawLine(left, bottom, right, bottom, gridPaint);
        canvas.drawText("0%", dp(2), bottom + dp(3.5f), gridTextPaint);
    }

    private void drawCurve(Canvas canvas, CurveMode mode, float plotLeft, float plotWidth,
                           float plotTop, float plotHeight, long totalDuration, boolean isActive) {
        curvePath.reset();
        fillPath.reset();
        float plotBottom = plotTop + plotHeight;

        Keyframe first = keyframes.get(0);
        float firstVal = (mode == CurveMode.BRIGHTNESS) ? first.getBrightness() : first.getSaturation();
        float firstX = mapOffsetToX(first.getOffsetMs(), totalDuration, plotLeft, plotWidth);
        float firstY = mapValueToY(firstVal, plotTop, plotHeight);

        curvePath.moveTo(firstX, firstY);
        if (isActive) {
            fillPath.moveTo(firstX, plotBottom);
            fillPath.lineTo(firstX, firstY);
        }

        for (int i = 0; i < keyframes.size() - 1; i++) {
            Keyframe start = keyframes.get(i);
            Keyframe end = keyframes.get(i + 1);

            float startVal = (mode == CurveMode.BRIGHTNESS) ? start.getBrightness() : start.getSaturation();
            float endVal = (mode == CurveMode.BRIGHTNESS) ? end.getBrightness() : end.getSaturation();

            long segmentDuration = end.getOffsetMs() - start.getOffsetMs();

            for (int step = 1; step <= CURVE_SUBDIVISIONS; step++) {
                float localU = (float) step / CURVE_SUBDIVISIONS;
                float easedT = CubicBezierEasing.solve(localU,
                        start.getEaseX1(), start.getEaseY1(),
                        start.getEaseX2(), start.getEaseY2());
                float clampedT = clamp01(easedT);

                float val = startVal + (endVal - startVal) * clampedT;
                long offset = start.getOffsetMs() + Math.round(localU * segmentDuration);

                float x = mapOffsetToX(offset, totalDuration, plotLeft, plotWidth);
                float y = mapValueToY(val, plotTop, plotHeight);

                curvePath.lineTo(x, y);
                if (isActive) {
                    fillPath.lineTo(x, y);
                }
            }
        }

        if (isActive) {
            Keyframe last = keyframes.get(keyframes.size() - 1);
            float lastX = mapOffsetToX(last.getOffsetMs(), totalDuration, plotLeft, plotWidth);
            fillPath.lineTo(lastX, plotBottom);
            fillPath.close();

            int curveColor = (mode == CurveMode.BRIGHTNESS)
                    ? Color.parseColor("#FFB703") // Mustard for brightness
                    : Color.parseColor("#B74593"); // Magenta for saturation

            activeCurvePaint.setColor(curveColor);
            activeCurveFillPaint.setColor(curveColor);
            activeCurveFillPaint.setAlpha(45); // 18% transparent fill

            canvas.drawPath(fillPath, activeCurveFillPaint);
            canvas.drawPath(curvePath, activeCurvePaint);
        } else {
            canvas.drawPath(curvePath, inactiveCurvePaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0 || keyframes.isEmpty()) {
            return super.onTouchEvent(event);
        }

        float stripHeight = dp(20);
        float labelWidth = dp(24);
        float padRight = dp(10);
        float padTop = dp(10);
        float padBottom = dp(6);

        float plotLeft = labelWidth;
        float plotRight = width - padRight;
        float plotTop = padTop;
        float plotBottom = height - stripHeight - padBottom - dp(10);
        float plotWidth = Math.max(1f, plotRight - plotLeft);
        float plotHeight = Math.max(1f, plotBottom - plotTop);

        long totalDuration = totalDurationMs();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = event.getX();
                touchDownY = event.getY();
                moved = false;
                draggingIndex = nearestKeyframeIndex2D(keyframes, curveMode, totalDuration,
                        plotLeft, plotWidth, plotTop, plotHeight,
                        event.getX(), event.getY(), dp(HIT_RADIUS_DP));
                if (draggingIndex == -1) {
                    // Check if touched near the bottom strip
                    draggingIndex = nearestKeyframeIndex(keyframes, totalDuration,
                            plotLeft, plotWidth, event.getX(), dp(HIT_RADIUS_DP));
                }
                if (draggingIndex != -1 && getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (draggingIndex != -1) {
                    float dx = event.getX() - touchDownX;
                    float dy = event.getY() - touchDownY;
                    if (Math.hypot(dx, dy) > dp(TAP_SLOP_DP)) {
                        moved = true;
                    }

                    // 1. Horizontal drag -> update time offset (if not pinned first stop)
                    if (draggingIndex > 0) {
                        long proposedOffset = mapXToOffset(event.getX(), plotLeft, plotWidth, totalDuration);
                        long clampedOffset = clampDraggedOffset(keyframes, draggingIndex, proposedOffset,
                                MIN_GAP_MS, Sequence.MAX_TOTAL_DURATION_MS);
                        keyframes.get(draggingIndex).setOffsetMs(clampedOffset);
                    }

                    // 2. Vertical drag -> update active curve value (brightness or saturation)
                    float proposedVal = mapYToValue(event.getY(), plotTop, plotHeight);
                    float clampedVal = Math.max(0f, Math.min(1f, proposedVal));
                    if (curveMode == CurveMode.BRIGHTNESS) {
                        keyframes.get(draggingIndex).setBrightness(clampedVal);
                    } else {
                        keyframes.get(draggingIndex).setSaturation(clampedVal);
                    }

                    previewSequence = new Sequence(keyframes);
                    invalidate();
                    if (sequenceChangedListener != null) {
                        sequenceChangedListener.onSequenceChanged();
                    }
                }
                return true;

            case MotionEvent.ACTION_UP:
                performClick();
                // fall through
            case MotionEvent.ACTION_CANCEL:
                if (draggingIndex != -1 && !moved) {
                    if (keyframeTappedListener != null) {
                        keyframeTappedListener.onKeyframeTapped(draggingIndex);
                    }
                } else if (draggingIndex == -1) {
                    int segmentIndex = nearestSegmentIndex(keyframes, totalDuration, plotLeft, plotWidth, touchDownX);
                    if (segmentIndex != -1 && segmentTappedListener != null) {
                        segmentTappedListener.onSegmentTapped(segmentIndex);
                    }
                }
                draggingIndex = -1;
                invalidate();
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

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    // --- Static geometry helpers, package-visible for unit testing ---

    static float mapOffsetToX(long offsetMs, long totalDurationMs, float width) {
        return mapOffsetToX(offsetMs, totalDurationMs, 0f, width);
    }

    static float mapOffsetToX(long offsetMs, long totalDurationMs, float plotLeft, float plotWidth) {
        if (totalDurationMs <= 0 || plotWidth <= 0) {
            return plotLeft;
        }
        return plotLeft + plotWidth * ((float) offsetMs / totalDurationMs);
    }

    static long mapXToOffset(float x, long totalDurationMs, float width) {
        return mapXToOffset(x, 0f, width, totalDurationMs);
    }

    static long mapXToOffset(float x, float plotLeft, float plotWidth, long totalDurationMs) {
        if (plotWidth <= 0) {
            return 0;
        }
        float fraction = Math.max(0f, Math.min(1f, (x - plotLeft) / plotWidth));
        return Math.round(fraction * totalDurationMs);
    }

    static float mapValueToY(float value, float plotTop, float plotHeight) {
        return plotTop + (1f - Math.max(0f, Math.min(1f, value))) * plotHeight;
    }

    static float mapYToValue(float y, float plotTop, float plotHeight) {
        if (plotHeight <= 0) {
            return 0f;
        }
        float fraction = (plotTop + plotHeight - y) / plotHeight;
        return Math.max(0f, Math.min(1f, fraction));
    }

    static int nearestKeyframeIndex(List<Keyframe> keyframes, long totalDurationMs, float width,
                                    float touchX, float hitRadiusPx) {
        return nearestKeyframeIndex(keyframes, totalDurationMs, 0f, width, touchX, hitRadiusPx);
    }

    static int nearestKeyframeIndex(List<Keyframe> keyframes, long totalDurationMs, float plotLeft,
                                    float plotWidth, float touchX, float hitRadiusPx) {
        int nearest = -1;
        float nearestDistance = Float.MAX_VALUE;
        for (int i = 0; i < keyframes.size(); i++) {
            float x = mapOffsetToX(keyframes.get(i).getOffsetMs(), totalDurationMs, plotLeft, plotWidth);
            float distance = Math.abs(touchX - x);
            if (distance <= hitRadiusPx && distance < nearestDistance) {
                nearest = i;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    static int nearestKeyframeIndex2D(List<Keyframe> keyframes, CurveMode mode, long totalDurationMs,
                                      float plotLeft, float plotWidth, float plotTop, float plotHeight,
                                      float touchX, float touchY, float hitRadiusPx) {
        int nearest = -1;
        float nearestDistance = Float.MAX_VALUE;
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe k = keyframes.get(i);
            float x = mapOffsetToX(k.getOffsetMs(), totalDurationMs, plotLeft, plotWidth);
            float val = (mode == CurveMode.BRIGHTNESS) ? k.getBrightness() : k.getSaturation();
            float y = mapValueToY(val, plotTop, plotHeight);

            float distance = (float) Math.hypot(touchX - x, touchY - y);
            if (distance <= hitRadiusPx && distance < nearestDistance) {
                nearest = i;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    static int nearestSegmentIndex(List<Keyframe> keyframes, long totalDurationMs, float width, float touchX) {
        return nearestSegmentIndex(keyframes, totalDurationMs, 0f, width, touchX);
    }

    static int nearestSegmentIndex(List<Keyframe> keyframes, long totalDurationMs, float plotLeft,
                                   float plotWidth, float touchX) {
        if (keyframes.size() < 2) {
            return -1;
        }
        long offsetAtTouch = mapXToOffset(touchX, plotLeft, plotWidth, totalDurationMs);
        for (int i = 0; i < keyframes.size() - 1; i++) {
            if (offsetAtTouch >= keyframes.get(i).getOffsetMs() && offsetAtTouch <= keyframes.get(i + 1).getOffsetMs()) {
                return i;
            }
        }
        return -1;
    }

    static long clampDraggedOffset(List<Keyframe> keyframes, int draggingIndex, long proposedOffsetMs,
                                   long minGapMs, long maxTotalDurationMs) {
        long minOffset = keyframes.get(draggingIndex - 1).getOffsetMs() + minGapMs;
        long maxOffset = draggingIndex < keyframes.size() - 1
                ? keyframes.get(draggingIndex + 1).getOffsetMs() - minGapMs
                : maxTotalDurationMs;
        if (maxOffset < minOffset) {
            maxOffset = minOffset;
        }
        return Math.max(minOffset, Math.min(maxOffset, proposedOffsetMs));
    }

    static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
