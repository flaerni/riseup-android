package com.loris.riseup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SequenceTest {

    @Test
    public void validate_acceptsTwoAscendingKeyframesStartingAtZero() {
        sequenceOf(keyframe(0), keyframe(1000)).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsFewerThanTwoKeyframes() {
        sequenceOf(keyframe(0)).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsNullKeyframes() {
        new Sequence(null).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsMoreThanMaxKeyframes() {
        List<Keyframe> keyframes = new ArrayList<>();
        for (int i = 0; i <= Sequence.MAX_KEYFRAMES; i++) {
            keyframes.add(keyframe(i * 1000L));
        }
        new Sequence(keyframes).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsFirstKeyframeNotAtZero() {
        sequenceOf(keyframe(500), keyframe(1000)).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsNonAscendingOffsets() {
        sequenceOf(keyframe(0), keyframe(1000), keyframe(1000)).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validate_rejectsTotalDurationOverMax() {
        sequenceOf(keyframe(0), keyframe(Sequence.MAX_TOTAL_DURATION_MS + 1)).validate();
    }

    @Test
    public void validate_acceptsTotalDurationAtMax() {
        sequenceOf(keyframe(0), keyframe(Sequence.MAX_TOTAL_DURATION_MS)).validate();
    }

    private static Sequence sequenceOf(Keyframe... keyframes) {
        List<Keyframe> list = new ArrayList<>();
        for (Keyframe keyframe : keyframes) {
            list.add(keyframe);
        }
        return new Sequence(list);
    }

    private static Keyframe keyframe(long offsetMs) {
        return new Keyframe(offsetMs, 0f, 1f, 1f, 0.25f, 0.1f, 0.75f, 0.9f);
    }
}
