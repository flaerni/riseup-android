package com.loris.riseup;

import android.app.DialogFragment;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Date;

public class AlarmCenter extends AppCompatActivity {
    static final int Port = 3334;
    static String ServerIP = "192.168.0.13";
    private volatile static ArrayList<Alarm> alarms = new ArrayList<>();
    ImageButton addAlarmBtn;
    ListView alarmList;
    static AlarmAdapter adapter;
    public static int currentHours;
    public static int currentMinutes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alarm_center);
        addAlarmBtn = findViewById(R.id.addAlarm);
        addAlarmBtn.setBackgroundResource(R.drawable.add_btn_background);
        alarmList = findViewById(R.id.alarmList);
        alarms = new ArrayList<>();
        adapter = new AlarmAdapter(this, alarms, new BtnClickListener() {

            //OnToggleButton after int position for which line
            @Override
            public void onBtnClick(int position) {
                // TODO Auto-generated method stub

                // Call your function which creates and shows the dialog here
            }

        });

        alarmList.setAdapter(adapter);
        alarmList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            }
        });
    }


    @Override
    protected void onStart() {

        super.onStart();
        getCurrentAlarmsAndUpdateView();
    }

    void getCurrentAlarmsAndUpdateView() {
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    oos.writeObject(0);
                    int numAlarms = (Integer) ois.readObject();
                    for (int i = 0; i < numAlarms; i++) {
                        Alarm a = (Alarm) ois.readObject();
                        if (alarms.isEmpty()) {
                            alarms.add(a);
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    adapter.notifyDataSetChanged();
                                }
                            });
                        } else {
                            boolean checkDoubles = true;
                            for (Alarm ck : alarms) {
                                if (ck.compareTo(a) == 0) checkDoubles = false;
                            }
                            if (checkDoubles)
                                alarms.add(a);
                            runOnUiThread(new Runnable() {

                                @Override
                                public void run() {
                                    adapter.notifyDataSetChanged();
                                }
                            });

                        }
                    }
                    Log.d("*******RECEIVED:", alarms.toString());

                    s.close();
                    this.join();
                } catch (UnknownHostException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED:", "UNKOWNHOST");
                    Toast toast = Toast.makeText(AlarmCenter.this, "host not available", Toast.LENGTH_LONG);
                } catch (IOException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED:", "IOEXCEPT");
                } catch (InterruptedException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED: ", "INTERRUPTED");
                    Toast toast = Toast.makeText(AlarmCenter.this, "Connection Interrupted", Toast.LENGTH_LONG);
                } catch (ClassNotFoundException e) {
                    e.printStackTrace();
                }
            }
        };
        thread.start();
    }

    public void btnAddAlarm(View view) {



        DialogFragment newFragment = new AlarmCreatorFragment();
        newFragment.show(getFragmentManager(), "timePicker");

     /*   int hour = 0;
        int min = 0;
        Log.d("*********************", Calendar.getInstance().getTime().toString());
        TimePickerDialog Tp = new TimePickerDialog(this, android.R.style.Theme_Holo_Light_Dialog, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                newAlarm(hourOfDay, minute, true);
            }
        }, hour, min, false);
        Tp.show();*/

    }


    public void newAlarm(int hour, int minutes, final boolean isActive) {
        System.out.println("entryNewAlarm");

        String timestring = "";
        if (hour <= 9) timestring += "0";
        timestring += hour;
        if (minutes <= 9) timestring += "0";
        timestring += minutes;
        final String finTimString = timestring;


        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    oos.writeObject(new Integer(4));
                    System.out.println("NumSent");
                    oos.writeObject(new Alarm(finTimString, new int[]{1, 1, 1, 1, 1, 1, 1}, "Mumford", isActive, Long.toString(new Date().getTime())));

                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    s.close();
                    getCurrentAlarmsAndUpdateView();
                    System.out.println("NowJoin");

                    this.join();
                } catch (IOException | InterruptedException e) {
                    e.printStackTrace();
                }
            }
        };

        thread.start();

    }
}

