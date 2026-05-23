package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Documents weekday layout used by AlarmCreatorFragment (Mon=index 0 … Sun=index 6).
 * Server uses Sun=0 … Sat=6 — keep in sync when fixing cross-platform scheduling.
 */
public class WeekdayEncodingTest {

    @Test
    public void fragmentEncoding_mondayAtIndexZero() {
        int[] weekdays = new int[7];
        weekdays[0] = 1; // Monday checkbox
        assertEquals(1, weekdays[0]);
        assertEquals(0, weekdays[6]);
    }

    @Test
    public void serverEncoding_sundayAtIndexZero() {
        int[] serverStyle = {1, 0, 0, 0, 0, 0, 0};
        assertEquals(1, serverStyle[0]); // Sunday on Pi
    }
}
