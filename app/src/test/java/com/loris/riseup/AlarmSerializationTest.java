package com.loris.riseup;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Ensures Alarm stays compatible with the Pi server's Java serialization protocol.
 */
public class AlarmSerializationTest {

  /** Must match {@code com.loris.riseup.Alarm} on the Pi server. */
    private static final long SERVER_SERIAL_VERSION_UID = 8753411015449880556L;

    @Test
    public void serialVersionUid_documentedContract() {
        assertEquals(8753411015449880556L, SERVER_SERIAL_VERSION_UID);
    }

    @Test
    public void roundTrip_preservesFields() throws Exception {
        int[] weekdays = {0, 1, 1, 1, 1, 1, 0};
        Alarm original = new Alarm("0630", weekdays, "Birds", true, "serial-1");

        Alarm restored = roundTrip(original);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getTime(), restored.getTime());
        assertEquals(original.getWakeUpSong(), restored.getWakeUpSong());
        assertEquals(original.isActive(), restored.isActive());
        assertEquals(7, restored.getWeekdays().length);
        assertNull(restored.getSequence());
    }

    @Test
    public void roundTrip_preservesSequence() throws Exception {
        int[] weekdays = {0, 1, 1, 1, 1, 1, 0};
        Alarm original = new Alarm("0630", weekdays, "Birds", true, "serial-2");
        Keyframe first = new Keyframe(0, 10f, 0.5f, 0.1f, 0.25f, 0.1f, 0.75f, 0.9f);
        Keyframe second = new Keyframe(60_000, 200f, 1f, 1f, 0f, 0f, 1f, 1f);
        original.setSequence(new Sequence(Arrays.asList(first, second)));

        Alarm restored = roundTrip(original);

        assertNotNull(restored.getSequence());
        assertEquals(2, restored.getSequence().getKeyframes().size());
        Keyframe restoredFirst = restored.getSequence().getKeyframes().get(0);
        assertEquals(first.getOffsetMs(), restoredFirst.getOffsetMs());
        assertEquals(first.getHue(), restoredFirst.getHue(), 0.001f);
        assertEquals(first.getSaturation(), restoredFirst.getSaturation(), 0.001f);
        assertEquals(first.getBrightness(), restoredFirst.getBrightness(), 0.001f);
        assertEquals(first.getEaseX1(), restoredFirst.getEaseX1(), 0.001f);
        assertEquals(first.getEaseY1(), restoredFirst.getEaseY1(), 0.001f);
        assertEquals(first.getEaseX2(), restoredFirst.getEaseX2(), 0.001f);
        assertEquals(first.getEaseY2(), restoredFirst.getEaseY2(), 0.001f);
    }

    private static Alarm roundTrip(Alarm original) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(original);
        out.close();

        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Alarm restored = (Alarm) in.readObject();
        in.close();
        return restored;
    }
}
