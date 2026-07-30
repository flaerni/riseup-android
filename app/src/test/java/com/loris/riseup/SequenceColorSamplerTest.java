package com.loris.riseup;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SequenceColorSamplerTest {

    private static final float DELTA = 0.01f;

    @Test
    public void hsvAtElapsed_atZeroEqualsFirstKeyframe() {
        Sequence sequence = twoKeyframeLinearSequence();
        float[] hsv = SequenceColorSampler.hsvAtElapsed(sequence, 0);
        assertEquals(0f, hsv[0], DELTA);
        assertEquals(0f, hsv[1], DELTA);
        assertEquals(0f, hsv[2], DELTA);
    }

    @Test
    public void hsvAtElapsed_atOrAfterLastOffsetEqualsLastKeyframe() {
        Sequence sequence = twoKeyframeLinearSequence();
        float[] atEnd = SequenceColorSampler.hsvAtElapsed(sequence, 60_000);
        float[] pastEnd = SequenceColorSampler.hsvAtElapsed(sequence, 999_999);
        for (float[] hsv : new float[][]{atEnd, pastEnd}) {
            assertEquals(120f, hsv[0], DELTA);
            assertEquals(1f, hsv[1], DELTA);
            assertEquals(1f, hsv[2], DELTA);
        }
    }

    @Test
    public void hsvAtElapsed_midpointOfLinearSegmentIsLinearLerp() {
        Sequence sequence = twoKeyframeLinearSequence();
        float[] hsv = SequenceColorSampler.hsvAtElapsed(sequence, 30_000);
        assertEquals(60f, hsv[0], DELTA);
        assertEquals(0.5f, hsv[1], DELTA);
        assertEquals(0.5f, hsv[2], DELTA);
    }

    @Test
    public void hsvAtElapsed_matchesServerHueWraparoundBehavior() {
        Keyframe start = new Keyframe(0, 350f, 1f, 1f, 0f, 0f, 1f, 1f);
        Keyframe end = new Keyframe(10_000, 10f, 1f, 1f, 0f, 0f, 1f, 1f);
        Sequence sequence = new Sequence(Arrays.asList(start, end));

        float[] midpoint = SequenceColorSampler.hsvAtElapsed(sequence, 5_000);
        assertEquals(0f, midpoint[0], DELTA);
    }

    @Test
    public void hsvAtElapsed_overshootIsClampedToZeroOneRange() {
        Keyframe start = new Keyframe(0, 0f, 1f, 1f, 0.1f, 1.5f, 0.9f, 1.5f);
        Keyframe end = new Keyframe(10_000, 0f, 1f, 1f, 0f, 0f, 1f, 1f);
        Sequence sequence = new Sequence(Arrays.asList(start, end));

        float[] hsv = SequenceColorSampler.hsvAtElapsed(sequence, 5_000);
        assertTrue("saturation not clamped: " + hsv[1], hsv[1] >= 0f && hsv[1] <= 1f);
        assertTrue("brightness not clamped: " + hsv[2], hsv[2] >= 0f && hsv[2] <= 1f);
    }

    private static Sequence twoKeyframeLinearSequence() {
        Keyframe start = new Keyframe(0, 0f, 0f, 0f, 0f, 0f, 1f, 1f);
        Keyframe end = new Keyframe(60_000, 120f, 1f, 1f, 0f, 0f, 1f, 1f);
        return new Sequence(Arrays.asList(start, end));
    }
}
