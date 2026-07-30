package com.loris.riseup;

import java.util.List;

/**
 * Client-only: samples a Sequence's HSV value at an elapsed time, for the timeline preview
 * strip. Mirrors Alarm.hsvAtElapsed's math verbatim (server repo) so the preview matches the
 * server's actual output bit-for-bit rather than just approximating the curve shape.
 */
final class SequenceColorSampler {

    private SequenceColorSampler() {
    }

    static float[] hsvAtElapsed(Sequence sequence, long elapsedMs) {
        List<Keyframe> keyframes = sequence.getKeyframes();
        Keyframe first = keyframes.get(0);
        Keyframe last = keyframes.get(keyframes.size() - 1);

        if (elapsedMs <= first.getOffsetMs()) {
            return new float[]{first.getHue(), first.getSaturation(), first.getBrightness()};
        }
        if (elapsedMs >= last.getOffsetMs()) {
            return new float[]{last.getHue(), last.getSaturation(), last.getBrightness()};
        }

        Keyframe segmentStart = first;
        Keyframe segmentEnd = last;
        for (int i = 0; i < keyframes.size() - 1; i++) {
            Keyframe a = keyframes.get(i);
            Keyframe b = keyframes.get(i + 1);
            if (elapsedMs >= a.getOffsetMs() && elapsedMs <= b.getOffsetMs()) {
                segmentStart = a;
                segmentEnd = b;
                break;
            }
        }

        long segmentDurationMs = segmentEnd.getOffsetMs() - segmentStart.getOffsetMs();
        float localT = segmentDurationMs == 0 ? 1f
                : (float) (elapsedMs - segmentStart.getOffsetMs()) / segmentDurationMs;
        float easedT = CubicBezierEasing.solve(localT,
                segmentStart.getEaseX1(), segmentStart.getEaseY1(),
                segmentStart.getEaseX2(), segmentStart.getEaseY2());

        float hue = lerpHue(segmentStart.getHue(), segmentEnd.getHue(), easedT);
        float saturation = clamp01(lerp(segmentStart.getSaturation(), segmentEnd.getSaturation(), easedT));
        float brightness = clamp01(lerp(segmentStart.getBrightness(), segmentEnd.getBrightness(), easedT));
        return new float[]{hue, saturation, brightness};
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float lerpHue(float a, float b, float t) {
        float delta = ((b - a) % 360 + 540) % 360 - 180;
        float hue = a + delta * t;
        return ((hue % 360) + 360) % 360;
    }

    private static float clamp01(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
