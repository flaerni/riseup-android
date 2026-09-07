package com.loris.riseup;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.Assert.assertEquals;

/**
 * Covers AlarmCenter's extracted, socket-free helpers: the wire time-string builder and the
 * action-code framing used by every server call (list/toggle/delete/create/test-lights).
 */
public class AlarmCenterWireFormatTest {

    @Test
    public void formatWireTime_padsSingleDigitHourAndMinute() {
        assertEquals("0730", AlarmCenter.formatWireTime(7, 30));
    }

    @Test
    public void formatWireTime_padsHourOnly() {
        assertEquals("0915", AlarmCenter.formatWireTime(9, 15));
    }

    @Test
    public void formatWireTime_padsMinuteOnly() {
        assertEquals("1305", AlarmCenter.formatWireTime(13, 5));
    }

    @Test
    public void formatWireTime_noPaddingNeeded() {
        assertEquals("2359", AlarmCenter.formatWireTime(23, 59));
    }

    @Test
    public void formatWireTime_midnight() {
        assertEquals("0000", AlarmCenter.formatWireTime(0, 0));
    }

    @Test
    public void writeAction_writesOnlyTheActionCode() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bytes);
        AlarmCenter.writeAction(oos, 3);
        oos.flush();

        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        assertEquals(3, ois.readObject());
    }

    @Test
    public void writeActionWithAlarm_writesActionCodeThenAlarm() throws Exception {
        Alarm alarm = new Alarm("0700", new int[]{1, 0, 0, 0, 0, 0, 0}, "song", true, "id-1");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bytes);
        AlarmCenter.writeActionWithAlarm(oos, 4, alarm);
        oos.flush();

        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        assertEquals(4, ois.readObject());
        Alarm restored = (Alarm) ois.readObject();
        assertEquals(alarm.getId(), restored.getId());
        assertEquals(alarm.getTime(), restored.getTime());
    }

    @Test
    public void writeAction_writesNightLightToggleActionCode7() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bytes);
        AlarmCenter.writeAction(oos, 7);

        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        assertEquals(7, ois.readObject());
    }

    @Test
    public void writeActionWithNightLightSettings_writesActionCode8ThenSettings() throws Exception {
        NightLightSettings settings = new NightLightSettings(35.5f, 0.85f, 0.25f);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bytes);
        AlarmCenter.writeActionWithNightLightSettings(oos, 8, settings);

        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        assertEquals(8, ois.readObject());
        NightLightSettings restored = (NightLightSettings) ois.readObject();
        assertEquals(settings.getHue(), restored.getHue(), 0.001f);
        assertEquals(settings.getSaturation(), restored.getSaturation(), 0.001f);
        assertEquals(settings.getBrightness(), restored.getBrightness(), 0.001f);
    }
}
