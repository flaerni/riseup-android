package com.loris.riseup;

import java.io.Serializable;

public class Keyframe implements Serializable {
    private static final long serialVersionUID = 1L;

    private long offsetMs;
    private float hue;
    private float saturation;
    private float brightness;
    private float easeX1;
    private float easeY1;
    private float easeX2;
    private float easeY2;

    public Keyframe() {
    }

    public Keyframe(long offsetMs, float hue, float saturation, float brightness,
                     float easeX1, float easeY1, float easeX2, float easeY2) {
        this.offsetMs = offsetMs;
        this.hue = hue;
        this.saturation = saturation;
        this.brightness = brightness;
        this.easeX1 = easeX1;
        this.easeY1 = easeY1;
        this.easeX2 = easeX2;
        this.easeY2 = easeY2;
    }

    public long getOffsetMs() {
        return offsetMs;
    }

    public void setOffsetMs(long offsetMs) {
        this.offsetMs = offsetMs;
    }

    public float getHue() {
        return hue;
    }

    public void setHue(float hue) {
        this.hue = hue;
    }

    public float getSaturation() {
        return saturation;
    }

    public void setSaturation(float saturation) {
        this.saturation = saturation;
    }

    public float getBrightness() {
        return brightness;
    }

    public void setBrightness(float brightness) {
        this.brightness = brightness;
    }

    public float getEaseX1() {
        return easeX1;
    }

    public void setEaseX1(float easeX1) {
        this.easeX1 = easeX1;
    }

    public float getEaseY1() {
        return easeY1;
    }

    public void setEaseY1(float easeY1) {
        this.easeY1 = easeY1;
    }

    public float getEaseX2() {
        return easeX2;
    }

    public void setEaseX2(float easeX2) {
        this.easeX2 = easeX2;
    }

    public float getEaseY2() {
        return easeY2;
    }

    public void setEaseY2(float easeY2) {
        this.easeY2 = easeY2;
    }
}
