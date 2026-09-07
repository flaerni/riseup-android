package com.loris.riseup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class SequenceTimelineGeometryTest {

    private static final float DELTA = 0.01f;

    @Test
    public void mapOffsetToX_scalesProportionally() {
        assertEquals(0f, SequenceTimelineView.mapOffsetToX(0, 10_000, 200f), DELTA);
        assertEquals(100f, SequenceTimelineView.mapOffsetToX(5_000, 10_000, 200f), DELTA);
        assertEquals(200f, SequenceTimelineView.mapOffsetToX(10_000, 10_000, 200f), DELTA);
    }

    @Test
    public void mapOffsetToX_withPlotBounds() {
        float plotLeft = 20f;
        float plotWidth = 100f;
        assertEquals(20f, SequenceTimelineView.mapOffsetToX(0, 10_000, plotLeft, plotWidth), DELTA);
        assertEquals(70f, SequenceTimelineView.mapOffsetToX(5_000, 10_000, plotLeft, plotWidth), DELTA);
        assertEquals(120f, SequenceTimelineView.mapOffsetToX(10_000, 10_000, plotLeft, plotWidth), DELTA);
    }

    @Test
    public void mapOffsetToX_zeroDurationDoesNotDivideByZero() {
        assertEquals(0f, SequenceTimelineView.mapOffsetToX(0, 0, 200f), DELTA);
    }

    @Test
    public void mapXToOffset_isInverseOfMapOffsetToX() {
        assertEquals(5_000L, SequenceTimelineView.mapXToOffset(100f, 10_000, 200f));
        assertEquals(0L, SequenceTimelineView.mapXToOffset(-50f, 10_000, 200f));
        assertEquals(10_000L, SequenceTimelineView.mapXToOffset(500f, 10_000, 200f));
    }

    @Test
    public void mapXToOffset_withPlotBounds() {
        float plotLeft = 20f;
        float plotWidth = 100f;
        assertEquals(5_000L, SequenceTimelineView.mapXToOffset(70f, plotLeft, plotWidth, 10_000));
        assertEquals(0L, SequenceTimelineView.mapXToOffset(10f, plotLeft, plotWidth, 10_000));
        assertEquals(10_000L, SequenceTimelineView.mapXToOffset(150f, plotLeft, plotWidth, 10_000));
    }

    @Test
    public void mapValueToY_mapsNormalizedValueToScreenCoordinates() {
        float top = 10f;
        float height = 100f;
        // Value 1.0 is at top
        assertEquals(10f, SequenceTimelineView.mapValueToY(1f, top, height), DELTA);
        // Value 0.0 is at bottom (top + height)
        assertEquals(110f, SequenceTimelineView.mapValueToY(0f, top, height), DELTA);
        // Value 0.5 is at midpoint
        assertEquals(60f, SequenceTimelineView.mapValueToY(0.5f, top, height), DELTA);
    }

    @Test
    public void mapYToValue_isInverseOfMapValueToY() {
        float top = 10f;
        float height = 100f;
        assertEquals(1f, SequenceTimelineView.mapYToValue(10f, top, height), DELTA);
        assertEquals(0f, SequenceTimelineView.mapYToValue(110f, top, height), DELTA);
        assertEquals(0.5f, SequenceTimelineView.mapYToValue(60f, top, height), DELTA);
        // Clamping above top or below bottom
        assertEquals(1f, SequenceTimelineView.mapYToValue(0f, top, height), DELTA);
        assertEquals(0f, SequenceTimelineView.mapYToValue(150f, top, height), DELTA);
    }

    @Test
    public void nearestKeyframeIndex_findsClosestWithinHitRadius() {
        List<Keyframe> keyframes = Arrays.asList(keyframe(0), keyframe(5_000), keyframe(10_000));
        int index = SequenceTimelineView.nearestKeyframeIndex(keyframes, 10_000, 200f, 110f, 24f);
        assertEquals(1, index);
    }

    @Test
    public void nearestKeyframeIndex_returnsMinusOneOutsideHitRadius() {
        List<Keyframe> keyframes = Arrays.asList(keyframe(0), keyframe(5_000), keyframe(10_000));
        int index = SequenceTimelineView.nearestKeyframeIndex(keyframes, 10_000, 200f, 170f, 24f);
        assertEquals(-1, index);
    }

    @Test
    public void nearestKeyframeIndex2D_findsClosestInBrightnessMode() {
        Keyframe k0 = new Keyframe(0, 0f, 1f, 0.2f, 0f, 0f, 1f, 1f);
        Keyframe k1 = new Keyframe(5_000, 0f, 1f, 0.8f, 0f, 0f, 1f, 1f);
        Keyframe k2 = new Keyframe(10_000, 0f, 1f, 1.0f, 0f, 0f, 1f, 1f);
        List<Keyframe> keyframes = Arrays.asList(k0, k1, k2);

        float plotLeft = 0f;
        float plotWidth = 100f;
        float plotTop = 0f;
        float plotHeight = 100f;

        // k1 position: X = 50f, Y = mapValueToY(0.8f) = 20f
        int index = SequenceTimelineView.nearestKeyframeIndex2D(
                keyframes, SequenceTimelineView.CurveMode.BRIGHTNESS,
                10_000, plotLeft, plotWidth, plotTop, plotHeight, 52f, 22f, 20f);
        assertEquals(1, index);

        // Outside hit radius
        int none = SequenceTimelineView.nearestKeyframeIndex2D(
                keyframes, SequenceTimelineView.CurveMode.BRIGHTNESS,
                10_000, plotLeft, plotWidth, plotTop, plotHeight, 50f, 80f, 20f);
        assertEquals(-1, none);
    }

    @Test
    public void nearestSegmentIndex_findsSegmentContainingTouch() {
        List<Keyframe> keyframes = Arrays.asList(keyframe(0), keyframe(5_000), keyframe(10_000));
        assertEquals(0, SequenceTimelineView.nearestSegmentIndex(keyframes, 10_000, 200f, 50f));
        assertEquals(1, SequenceTimelineView.nearestSegmentIndex(keyframes, 10_000, 200f, 150f));
    }

    @Test
    public void clampDraggedOffset_clampsBetweenNeighbors() {
        List<Keyframe> keyframes = Arrays.asList(keyframe(0), keyframe(5_000), keyframe(10_000));
        long clampedLow = SequenceTimelineView.clampDraggedOffset(keyframes, 1, 100, 100, Sequence.MAX_TOTAL_DURATION_MS);
        long clampedHigh = SequenceTimelineView.clampDraggedOffset(keyframes, 1, 9_999, 100, Sequence.MAX_TOTAL_DURATION_MS);
        assertEquals(100L, clampedLow);
        assertEquals(9_900L, clampedHigh);
    }

    @Test
    public void clampDraggedOffset_lastKeyframeCanExtendUpToMaxDuration() {
        List<Keyframe> keyframes = Arrays.asList(keyframe(0), keyframe(5_000));
        long clamped = SequenceTimelineView.clampDraggedOffset(
                keyframes, 1, Sequence.MAX_TOTAL_DURATION_MS + 5_000, 100, Sequence.MAX_TOTAL_DURATION_MS);
        assertEquals(Sequence.MAX_TOTAL_DURATION_MS, clamped);
    }

    private static Keyframe keyframe(long offsetMs) {
        return new Keyframe(offsetMs, 0f, 1f, 1f, 0.25f, 0.1f, 0.75f, 0.9f);
    }
}
