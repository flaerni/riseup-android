package com.loris.riseup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class SequenceTimelineGeometryTest {

    @Test
    public void mapOffsetToX_scalesProportionally() {
        assertEquals(0f, SequenceTimelineView.mapOffsetToX(0, 10_000, 200f), 0.01f);
        assertEquals(100f, SequenceTimelineView.mapOffsetToX(5_000, 10_000, 200f), 0.01f);
        assertEquals(200f, SequenceTimelineView.mapOffsetToX(10_000, 10_000, 200f), 0.01f);
    }

    @Test
    public void mapOffsetToX_zeroDurationDoesNotDivideByZero() {
        assertEquals(0f, SequenceTimelineView.mapOffsetToX(0, 0, 200f), 0.01f);
    }

    @Test
    public void mapXToOffset_isInverseOfMapOffsetToX() {
        assertEquals(5_000L, SequenceTimelineView.mapXToOffset(100f, 10_000, 200f));
        assertEquals(0L, SequenceTimelineView.mapXToOffset(-50f, 10_000, 200f));
        assertEquals(10_000L, SequenceTimelineView.mapXToOffset(500f, 10_000, 200f));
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
