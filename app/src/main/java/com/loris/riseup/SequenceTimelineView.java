package com.loris.riseup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal timeline: a live gradient preview strip (sampled via SequenceColorSampler/HsvRgb,
 * the exact math the server runs) plus draggable keyframe stops. Tapping a stop opens the
 * color/brightness picker for it (via the tapped listener, wired by the hosting fragment);
 * tapping a gap between stops selects that segment for the bezier editor; dragging a stop
 * (other than the pinned first one) moves it in time, clamped between its neighbors.
 *
 * Geometry math is kept in static, package-visible methods so it's unit-testable without
 * Android's view/touch framework (see SequenceTimelineGeometryTest).
 */
public class SequenceTimelineView extends View {

    static final long MIN_GAP_MS = 100;
    private static final float HANDLE_RADIUS_DP = 9f;
    private static final float HIT_RADIUS_DP = 24f;
    private static final float TAP_SLOP_DP = 8f;
    private static final int GRADIENT_SAMPLES = 32;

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
    private int draggingIndex = -1;
    private float touchDownX;
    private boolean moved;

    private OnKeyframeTappedListener keyframeTappedListener;
    private OnSegmentTappedListener segmentTappedListener;
    private OnSequenceChangedListener sequenceChangedListener;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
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

    private void init() {
        handlePaint.setColor(Color.parseColor("#141414"));
        handlePaint.setStyle(Paint.Style.FILL);
        handleBorderPaint.setColor(Color.parseColor("#F3EFE6"));
        handleBorderPaint.setStyle(Paint.Style.STROKE);
        handleBorderPaint.setStrokeWidth(dp(2));
    }

    public void setKeyframes(List<Keyframe> keyframes) {
        this.keyframes = keyframes;
        this.previewSequence = new Sequence(keyframes);
        invalidate();
    }

    public List<Keyframe> getKeyframes() {
        return keyframes;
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
        float trackTop = height * 0.25f;
        float trackBottom = height * 0.75f;

        if (keyframes.size() >= 2) {
            long totalDurationMs = totalDurationMs();
            for (int i = 0; i < GRADIENT_SAMPLES; i++) {
                float fraction = (float) i / (GRADIENT_SAMPLES - 1);
                long elapsedMs = Math.round(fraction * totalDurationMs);
                float[] hsv = SequenceColorSampler.hsvAtElapsed(previewSequence, elapsedMs);
                int[] rgb = HsvRgb.toRgb(hsv[0], hsv[1], hsv[2]);
                gradientColors[i] = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
                gradientPositions[i] = fraction;
            }
            trackPaint.setShader(new LinearGradient(0, 0, width, 0, gradientColors, gradientPositions, Shader.TileMode.CLAMP));
            canvas.drawRect(0, trackTop, width, trackBottom, trackPaint);
        }

        for (int i = 0; i < keyframes.size(); i++) {
            float x = mapOffsetToX(keyframes.get(i).getOffsetMs(), totalDurationMs(), width);
            float centerY = (trackTop + trackBottom) / 2f;
            canvas.drawCircle(x, centerY, dp(HANDLE_RADIUS_DP), handlePaint);
            canvas.drawCircle(x, centerY, dp(HANDLE_RADIUS_DP), handleBorderPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float width = getWidth();
        long totalDurationMs = totalDurationMs();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = event.getX();
                moved = false;
                draggingIndex = nearestKeyframeIndex(keyframes, totalDurationMs, width, event.getX(), dp(HIT_RADIUS_DP));
                return true;
            case MotionEvent.ACTION_MOVE:
                if (draggingIndex > 0) {
                    if (Math.abs(event.getX() - touchDownX) > dp(TAP_SLOP_DP)) {
                        moved = true;
                    }
                    long proposedOffsetMs = mapXToOffset(event.getX(), totalDurationMs, width);
                    long clamped = clampDraggedOffset(keyframes, draggingIndex, proposedOffsetMs,
                            MIN_GAP_MS, Sequence.MAX_TOTAL_DURATION_MS);
                    keyframes.get(draggingIndex).setOffsetMs(clamped);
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
                    int segmentIndex = nearestSegmentIndex(keyframes, totalDurationMs, width, touchDownX);
                    if (segmentIndex != -1 && segmentTappedListener != null) {
                        segmentTappedListener.onSegmentTapped(segmentIndex);
                    }
                }
                draggingIndex = -1;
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

    // --- Pure geometry helpers, package-visible for direct unit testing. ---

    static float mapOffsetToX(long offsetMs, long totalDurationMs, float width) {
        if (totalDurationMs <= 0) {
            return 0f;
        }
        return width * ((float) offsetMs / totalDurationMs);
    }

    static long mapXToOffset(float x, long totalDurationMs, float width) {
        if (width <= 0) {
            return 0;
        }
        float fraction = Math.max(0f, Math.min(1f, x / width));
        return Math.round(fraction * totalDurationMs);
    }

    static int nearestKeyframeIndex(List<Keyframe> keyframes, long totalDurationMs, float width,
                                     float touchX, float hitRadiusPx) {
        int nearest = -1;
        float nearestDistance = Float.MAX_VALUE;
        for (int i = 0; i < keyframes.size(); i++) {
            float x = mapOffsetToX(keyframes.get(i).getOffsetMs(), totalDurationMs, width);
            float distance = Math.abs(touchX - x);
            if (distance <= hitRadiusPx && distance < nearestDistance) {
                nearest = i;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    static int nearestSegmentIndex(List<Keyframe> keyframes, long totalDurationMs, float width, float touchX) {
        if (keyframes.size() < 2) {
            return -1;
        }
        long offsetAtTouch = mapXToOffset(touchX, totalDurationMs, width);
        for (int i = 0; i < keyframes.size() - 1; i++) {
            if (offsetAtTouch >= keyframes.get(i).getOffsetMs() && offsetAtTouch <= keyframes.get(i + 1).getOffsetMs()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Clamps a dragged keyframe's proposed new offset between its immediate neighbors (with a
     * minimum gap so keyframes never collide/reorder), or up to the total duration cap if it's
     * the last keyframe (dragging the last stop is how the user extends/shortens the sequence).
     */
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
}
