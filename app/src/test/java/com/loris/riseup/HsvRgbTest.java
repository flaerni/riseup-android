package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;

public class HsvRgbTest {

    @Test
    public void toRgb_pureRed() {
        assertArrayEquals(new int[]{255, 0, 0}, HsvRgb.toRgb(0f, 1f, 1f));
    }

    @Test
    public void toRgb_pureGreen() {
        assertArrayEquals(new int[]{0, 255, 0}, HsvRgb.toRgb(120f, 1f, 1f));
    }

    @Test
    public void toRgb_pureBlue() {
        assertArrayEquals(new int[]{0, 0, 255}, HsvRgb.toRgb(240f, 1f, 1f));
    }

    @Test
    public void toRgb_white() {
        assertArrayEquals(new int[]{255, 255, 255}, HsvRgb.toRgb(0f, 0f, 1f));
    }

    @Test
    public void toRgb_black() {
        assertArrayEquals(new int[]{0, 0, 0}, HsvRgb.toRgb(0f, 1f, 0f));
    }

    @Test
    public void toRgb_wrapsHueAboveThreeSixty() {
        assertArrayEquals(HsvRgb.toRgb(0f, 1f, 1f), HsvRgb.toRgb(360f, 1f, 1f));
    }

    @Test
    public void toRgb_clampsSaturationAndBrightness() {
        assertArrayEquals(HsvRgb.toRgb(0f, 1f, 1f), HsvRgb.toRgb(0f, 2f, 5f));
    }
}
