package com.loris.riseup;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class NotificationReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Stop alarm logic
        new Thread(() -> {
            try (Socket s = new Socket(AlarmCenter.ServerIP, AlarmCenter.Port);
                 ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream())) {
                oos.writeObject(5); // Stop action code
                // Sending a dummy alarm if required by the protocol. 
                // Since ServerMain.java expects an Alarm object for action 5:
                oos.writeObject(new Alarm("0000", new int[]{0,0,0,0,0,0,0}, "dummy", false, "dummy-id"));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
