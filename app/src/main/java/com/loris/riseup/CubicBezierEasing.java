package com.loris.riseup;

/**
 * CSS-cubic-bezier()-style timing curve: fixed endpoints (0,0)/(1,1), two free control points.
 * Given x (progress through a segment's duration, 0-1), solves for the parametric t where
 * Bx(t) == x, then returns By(t) (the eased progress) — which may fall outside [0,1] if the
 * caller supplied an overshooting y1/y2. Callers are responsible for clamping the result to
 * whatever range the value it drives requires.
 *
 * Duplicated verbatim from the server repo so this app's live curve/color preview matches the
 * server's actual output bit-for-bit.
 */
public final class CubicBezierEasing {

    private static final int NEWTON_ITERATIONS = 8;
    private static final double NEWTON_MIN_SLOPE = 0.001;
    private static final int BISECTION_ITERATIONS = 20;
    private static final double EPSILON = 1e-7;

    private CubicBezierEasing() {
    }

    public static float solve(float x, float x1, float y1, float x2, float y2) {
        double cx1 = clamp01(x1);
        double cx2 = clamp01(x2);
        double clampedX = clamp01(x);

        if (clampedX <= 0) {
            return 0f;
        }
        if (clampedX >= 1) {
            return 1f;
        }

        double t = solveForT(clampedX, cx1, cx2);
        return (float) bezierValue(t, y1, y2);
    }

    private static double solveForT(double x, double x1, double x2) {
        double t = x;
        for (int i = 0; i < NEWTON_ITERATIONS; i++) {
            double currentX = bezierValue(t, x1, x2) - x;
            if (Math.abs(currentX) < EPSILON) {
                return t;
            }
            double derivative = bezierDerivative(t, x1, x2);
            if (Math.abs(derivative) < NEWTON_MIN_SLOPE) {
                break;
            }
            t -= currentX / derivative;
        }

        double lo = 0;
        double hi = 1;
        t = x;
        for (int i = 0; i < BISECTION_ITERATIONS; i++) {
            double currentX = bezierValue(t, x1, x2);
            if (Math.abs(currentX - x) < EPSILON) {
                return t;
            }
            if (currentX < x) {
                lo = t;
            } else {
                hi = t;
            }
            t = (lo + hi) / 2;
        }
        return t;
    }

    private static double bezierValue(double t, double p1, double p2) {
        double c = 3 * p1;
        double b = 3 * (p2 - p1) - c;
        double a = 1 - c - b;
        return ((a * t + b) * t + c) * t;
    }

    private static double bezierDerivative(double t, double p1, double p2) {
        double c = 3 * p1;
        double b = 3 * (p2 - p1) - c;
        double a = 1 - c - b;
        return (3 * a * t + 2 * b) * t + c;
    }

    private static double clamp01(double value) {
        return Math.max(0, Math.min(1, value));
    }
}
