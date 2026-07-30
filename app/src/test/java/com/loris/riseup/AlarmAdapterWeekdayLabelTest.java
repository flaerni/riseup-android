package com.loris.riseup;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Covers AlarmAdapter's display-only formatters. formatWeekdays uses the client's own
 * Mon=0...Sun=6 index order (see WeekdayEncodingTest) - deliberately not Alarm.java's
 * private, server-facing (Sun=0) helper.
 */
public class AlarmAdapterWeekdayLabelTest {

    @Test
    public void formatWeekdays_singleDayIsPluralised() {
        int[] weekdays = {1, 0, 0, 0, 0, 0, 0};
        assertEquals("Mondays", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_sundayOnly() {
        int[] weekdays = {0, 0, 0, 0, 0, 0, 1};
        assertEquals("Sundays", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_everyDay() {
        int[] weekdays = {1, 1, 1, 1, 1, 1, 1};
        assertEquals("Every day", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_weekdays() {
        int[] weekdays = {1, 1, 1, 1, 1, 0, 0};
        assertEquals("Weekdays", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_weekends() {
        int[] weekdays = {0, 0, 0, 0, 0, 1, 1};
        assertEquals("Weekends", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_arbitraryComboFallsBackToList() {
        int[] weekdays = {1, 0, 1, 0, 1, 0, 0};
        assertEquals("Mon, Wed, Fri", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatWeekdays_none() {
        int[] weekdays = new int[7];
        assertEquals("", AlarmAdapter.formatWeekdays(weekdays));
    }

    @Test
    public void formatTime_insertsColon() {
        assertEquals("07:30", AlarmAdapter.formatTime("0730"));
    }

    @Test
    public void formatTime_leavesUnexpectedLengthUntouched() {
        assertEquals("730", AlarmAdapter.formatTime("730"));
    }
}
