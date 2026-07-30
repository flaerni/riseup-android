package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CubicBezierEasingTest {

    private static final float DELTA = 0.01f;

    @Test
    public void solve_endpointsAlwaysZeroAndOne() {
        assertEquals(0f, CubicBezierEasing.solve(0f, 0.8f, 0.1f, 0.2f, 1.4f), DELTA);
        assertEquals(1f, CubicBezierEasing.solve(1f, 0.8f, 0.1f, 0.2f, 1.4f), DELTA);
    }

    @Test
    public void solve_linearControlPointsApproximatesIdentity() {
        assertEquals(0.5f, CubicBezierEasing.solve(0.5f, 0f, 0f, 1f, 1f), DELTA);
        assertEquals(0.25f, CubicBezierEasing.solve(0.25f, 0f, 0f, 1f, 1f), DELTA);
    }

    @Test
    public void solve_easeInBiasesLowTTowardZero() {
        float eased = CubicBezierEasing.solve(0.3f, 0.8f, 0f, 0.9f, 0.1f);
        assertTrue("expected ease-in to lag behind linear at t=0.3, got " + eased, eased < 0.3f);
    }

    @Test
    public void solve_overshootProducesValuesOutsideZeroOne() {
        float eased = CubicBezierEasing.solve(0.5f, 0.1f, 1.5f, 0.9f, 1.5f);
        assertTrue("expected overshoot easing to exceed 1, got " + eased, eased > 1f);
    }
}
