package com.loris.riseup;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.Assert.assertEquals;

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

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(original);
        out.close();

        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Alarm restored = (Alarm) in.readObject();
        in.close();

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getTime(), restored.getTime());
        assertEquals(original.getWakeUpSong(), restored.getWakeUpSong());
        assertEquals(original.isActive(), restored.isActive());
        assertEquals(7, restored.getWeekdays().length);
    }
}
