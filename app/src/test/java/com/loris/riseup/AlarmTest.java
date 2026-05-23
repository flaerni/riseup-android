package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AlarmTest {

    @Test
    public void equals_matchesById() {
        Alarm a = new Alarm("0700", new int[]{1, 1, 1, 1, 1, 1, 1}, "song", true, "id-1");
        Alarm b = new Alarm("0800", new int[]{0, 0, 0, 0, 0, 0, 0}, "other", false, "id-1");
        assertEquals(a, b);
    }

    @Test
    public void equals_differentIds() {
        Alarm a = new Alarm("0700", new int[]{1, 1, 1, 1, 1, 1, 1}, "song", true, "id-1");
        Alarm b = new Alarm("0700", new int[]{1, 1, 1, 1, 1, 1, 1}, "song", true, "id-2");
        assertNotEquals(a, b);
    }

    @Test
    public void compareTo_sameIdReturnsZero() {
        Alarm a = new Alarm("0700", new int[]{1, 0, 0, 0, 0, 0, 0}, "song", true, "same");
        Alarm b = new Alarm("0800", new int[]{0, 1, 1, 1, 1, 1, 1}, "other", false, "same");
        assertEquals(0, a.compareTo(b));
    }

    @Test
    public void toString_containsFormattedTime() {
        Alarm alarm = new Alarm("0730", new int[]{0, 1, 1, 1, 1, 1, 0}, "Mumford", true, "42");
        String text = alarm.toString();
        assertTrue(text.contains("07:30"));
        assertTrue(text.contains("42"));
    }
}
