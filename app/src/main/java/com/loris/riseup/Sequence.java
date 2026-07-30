package com.loris.riseup;

import java.io.Serializable;
import java.util.List;

public class Sequence implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int MAX_KEYFRAMES = 10;
    public static final long MAX_TOTAL_DURATION_MS = 60 * 60 * 1000L;

    private List<Keyframe> keyframes;

    public Sequence() {
    }

    public Sequence(List<Keyframe> keyframes) {
        this.keyframes = keyframes;
    }

    public List<Keyframe> getKeyframes() {
        return keyframes;
    }

    public void setKeyframes(List<Keyframe> keyframes) {
        this.keyframes = keyframes;
    }

    /**
     * Throws IllegalArgumentException if this sequence violates any of the wire-protocol
     * contract's rules (see docs/PROTOCOL.md's "Custom light sequences" section, in the
     * RiseUpServer repo). Both repos call this identically — server-authoritative at
     * create/update time, client as a UX pre-check.
     */
    public void validate() {
        if (keyframes == null || keyframes.size() < 2) {
            throw new IllegalArgumentException("Sequence must have at least 2 keyframes");
        }
        if (keyframes.size() > MAX_KEYFRAMES) {
            throw new IllegalArgumentException("Sequence must have at most " + MAX_KEYFRAMES + " keyframes");
        }
        if (keyframes.get(0).getOffsetMs() != 0) {
            throw new IllegalArgumentException("First keyframe must have offsetMs == 0");
        }
        long previousOffset = -1;
        for (Keyframe keyframe : keyframes) {
            if (keyframe.getOffsetMs() <= previousOffset) {
                throw new IllegalArgumentException("Keyframe offsets must be strictly ascending");
            }
            previousOffset = keyframe.getOffsetMs();
        }
        long totalDurationMs = keyframes.get(keyframes.size() - 1).getOffsetMs();
        if (totalDurationMs > MAX_TOTAL_DURATION_MS) {
            throw new IllegalArgumentException("Sequence total duration must be at most " + MAX_TOTAL_DURATION_MS + "ms");
        }
    }
}
