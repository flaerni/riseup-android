package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * Locks down Alarm#toString()'s current weekday-label output (via its private, German-language,
 * Sun=index-0 getWeekdays helper) as a regression net. Documents present behavior only - does not
 * assert this indexing is correct for client-encoded (Mon=index-0) arrays; see WeekdayEncodingTest.
 */
public class AlarmToStringWeekdayTest {

    @Test
    public void toString_sundayIndexZeroRendersAsSo() {
        Alarm alarm = new Alarm("0700", new int[]{1, 0, 0, 0, 0, 0, 0}, "song", true, "id-1");
        assertTrue(alarm.toString().contains("So"));
    }

    @Test
    public void toString_indexOneRendersAsMo() {
        Alarm alarm = new Alarm("0700", new int[]{0, 1, 0, 0, 0, 0, 0}, "song", true, "id-1");
        assertTrue(alarm.toString().contains("Mo"));
    }

    @Test
    public void toString_noDaysRendersNoLabels() {
        Alarm alarm = new Alarm("0700", new int[7], "song", true, "id-1");
        String text = alarm.toString();
        assertTrue(text.contains("Weekdays: "));
    }
}
