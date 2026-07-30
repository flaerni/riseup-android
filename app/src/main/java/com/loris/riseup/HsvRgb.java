package com.loris.riseup;

/**
 * Plain HSV-to-RGB conversion, duplicated verbatim from the server repo rather than relying on
 * android.graphics.Color.HSVToColor, so this app's live curve/color preview matches the
 * server's actual output bit-for-bit.
 */
public final class HsvRgb {

    private HsvRgb() {
    }

    /**
     * @param hue        0-360 (wrapped)
     * @param saturation 0-1 (clamped)
     * @param brightness 0-1 (clamped)
     * @return {r, g, b}, each 0-255
     */
    public static int[] toRgb(float hue, float saturation, float brightness) {
        float h = ((hue % 360) + 360) % 360;
        float s = Math.max(0, Math.min(1, saturation));
        float v = Math.max(0, Math.min(1, brightness));

        float c = v * s;
        float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
        float m = v - c;

        float r1, g1, b1;
        if (h < 60) {
            r1 = c; g1 = x; b1 = 0;
        } else if (h < 120) {
            r1 = x; g1 = c; b1 = 0;
        } else if (h < 180) {
            r1 = 0; g1 = c; b1 = x;
        } else if (h < 240) {
            r1 = 0; g1 = x; b1 = c;
        } else if (h < 300) {
            r1 = x; g1 = 0; b1 = c;
        } else {
            r1 = c; g1 = 0; b1 = x;
        }

        int r = Math.round((r1 + m) * 255);
        int g = Math.round((g1 + m) * 255);
        int b = Math.round((b1 + m) * 255);
        return new int[]{clamp255(r), clamp255(g), clamp255(b)};
    }

    private static int clamp255(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
