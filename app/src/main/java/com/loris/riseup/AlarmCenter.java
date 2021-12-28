package com.loris.riseup;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.FragmentManager;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Date;

public class AlarmCenter extends AppCompatActivity implements AlarmCreatorFragment.TimePickerListener, AlarmCreatorFragment.TimePickerChangeListener {
    static final int Port = 3334;
    static String ServerIP = "192.168.0.16"; // Raspi is 0.16
    private volatile static ArrayList<Alarm> alarms = new ArrayList<>();
    ImageButton addAlarmBtn;
    ImageButton testStuff;
    ListView alarmList;
    static AlarmAdapter adapter;
    public static int currentHours;
    public static int currentMinutes;
    public static int[] weekdays = new int[]{1, 1, 1, 1, 1, 1, 1};

    private NotificationManagerCompat notificationManagerCompat;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alarm_center);
        notificationManagerCompat = NotificationManagerCompat.from(this);
        addAlarmBtn = findViewById(R.id.addAlarm);
        addAlarmBtn.setImageResource(R.drawable.add_btn_background);
        testStuff = findViewById(R.id.testStuff);
        testStuff.setImageResource(R.drawable.light_show);
        alarmList = findViewById(R.id.alarmList);
        alarms = new ArrayList<>();
        adapter = new AlarmAdapter(this, alarms, new ListAdapterBtnClickListener() {

            //OnToggleButton after int position for which line
            @Override
            public void onBtnClick(int position) {
                Alarm a = alarms.get(position);
                System.out.println("**Time of alarm modified: " + a.getTime());
                if (a.isActive()) a.setActive(false);
                else a.setActive(true);

                Thread thread = new Thread() {
                    @Override
                    public void run() {
                        try {
                            Socket s = new Socket(ServerIP, Port);
                            ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                            ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                            oos.writeObject(new Integer(2));
                            System.out.println("NumSent");
                            oos.writeObject(a);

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

        }, new ListAdapterTxtClickListener() {

            //onTextField after int position for which line
            @Override
            public void onBtnClick(int position) {
                Alarm a = alarms.get(position);
                FragmentManager fm = getSupportFragmentManager();
                AlarmCreatorFragment alarmCreatorFragment = AlarmCreatorFragment.newInstance("Some Title");
                alarmCreatorFragment.setChangeAlarm(a);
                alarmCreatorFragment.show(fm, "fragment_alarm_creator");

            }
        });

        alarmList.setAdapter(adapter);
//        alarmList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
//            @Override
//            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
//            }
//        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        getCurrentAlarmsAndUpdateView();
    }

    void getCurrentAlarmsAndUpdateView() {
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    alarms.clear();
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    oos.writeObject(0);
                    int numAlarms = (Integer) ois.readObject();
                    for (int i = 0; i < numAlarms; i++) {
                        Alarm a = (Alarm) ois.readObject();
                        alarms.add(a);
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            adapter.notifyDataSetChanged();
                        }
                    });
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

        FragmentManager fm = getSupportFragmentManager();
        AlarmCreatorFragment alarmCreatorFragment = AlarmCreatorFragment.newInstance("Some Title");
        alarmCreatorFragment.show(fm, "fragment_alarm_creator");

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


    public void newAlarm(int hour, int minutes, final boolean isActive, int[] weekdays) {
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

    public void deleteAlarm(Alarm a) {
        System.out.println("deleteAlarmActivity");

        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    oos.writeObject(new Integer(1));
                    System.out.println("NumSent");
                    oos.writeObject(a);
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


    public void showOff(View view) {
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    oos.writeObject(new Integer(3));
                    System.out.println("NumSent");
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    s.close();
                    System.out.println("NowJoin");

                    this.join();
                } catch (IOException | InterruptedException e) {
                    e.printStackTrace();
                }
            }
        };

        thread.start();

        Intent activityIntent = new Intent(this, AlarmCenter.class);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, activityIntent, 0);

        Intent snoozeIntent = new Intent(this, NotificationReceiver.class);
        PendingIntent actionIntent = PendingIntent.getBroadcast(this, 0, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new NotificationCompat.Builder(this, RiseUpCall.CHANNEL_1_ID)
                .setSmallIcon(R.drawable.notification_vector)
                .setContentTitle("Currently, the Sun is rising")
                .setContentText("Click button below to stop it :)")
                .setColor(Color.GREEN)
                .setPriority(NotificationManager.IMPORTANCE_HIGH)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .addAction(R.mipmap.ic_launcher, "Turn Lights Off", actionIntent)
                .build();
        notificationManagerCompat.notify(1, notification);
    }

    @Override
    public void onSaveBtnClick(int hours, int minutes, int[] weekdays) {
        newAlarm(hours, minutes, true, weekdays);

    }

    @Override
    public void onChangeAlarmCase(Alarm a) {
        deleteAlarm(a);
    }
}


