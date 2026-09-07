package com.loris.riseup;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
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
    static String ServerIP = "powrflats.lorisvelos.ch"; // Cyon DNS A record -> home public IP; forward TCP 3334 on the router
    private volatile static ArrayList<Alarm> alarms = new ArrayList<>();
    ImageButton addAlarmBtn;
    ImageButton testStuff;
    ImageButton btnNightLight;
    ListView alarmList;
    View statusDot;
    TextView statusText;
    static AlarmAdapter adapter;
    public static int currentHours;
    public static int currentMinutes;
    public static int[] weekdays = new int[]{1, 1, 1, 1, 1, 1, 1};

    static final String PREFS_NAME = "RiseUpPrefs";
    static final String PREF_NL_HUE = "night_light_hue";
    static final String PREF_NL_SATURATION = "night_light_saturation";
    static final String PREF_NL_BRIGHTNESS = "night_light_brightness";
    static final float DEFAULT_NL_HUE = 30f;
    static final float DEFAULT_NL_SATURATION = 0.9f;
    static final float DEFAULT_NL_BRIGHTNESS = 0.2f;

    private NotificationManagerCompat notificationManagerCompat;

    /** Builds the wire time string ("0730") from hour/minute, as expected by the server. */
    static String formatWireTime(int hour, int minutes) {
        String timestring = "";
        if (hour <= 9) timestring += "0";
        timestring += hour;
        if (minutes <= 9) timestring += "0";
        timestring += minutes;
        return timestring;
    }

    /** Writes an action code with no payload, e.g. list (0), test-lights (3), or toggle night light (7). */
    static void writeAction(ObjectOutputStream oos, int actionCode) throws IOException {
        oos.writeObject(actionCode);
        oos.flush();
    }

    /** Writes an action code followed by its Alarm payload, e.g. toggle (2), delete (1), create (4). */
    static void writeActionWithAlarm(ObjectOutputStream oos, int actionCode, Alarm alarm) throws IOException {
        oos.writeObject(actionCode);
        oos.writeObject(alarm);
        oos.flush();
    }

    /** Writes an action code followed by its NightLightSettings payload, e.g. set night light settings (8). */
    static void writeActionWithNightLightSettings(ObjectOutputStream oos, int actionCode, NightLightSettings settings) throws IOException {
        oos.writeObject(actionCode);
        oos.writeObject(settings);
        oos.flush();
    }

    View stopAlarmOverlay;
    Button btnStopAlarm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alarm_center);
        stopAlarmOverlay = findViewById(R.id.stopAlarmOverlay);
        btnStopAlarm = findViewById(R.id.btnStopAlarm);
        btnStopAlarm.setOnClickListener(v -> stopAlarm());
        // ... (rest of onCreate)
        notificationManagerCompat = NotificationManagerCompat.from(this);
        addAlarmBtn = findViewById(R.id.addAlarm);
        addAlarmBtn.setImageResource(R.drawable.add_btn_background);
        testStuff = findViewById(R.id.testStuff);
        testStuff.setImageResource(R.drawable.light_show);
        btnNightLight = findViewById(R.id.btnNightLight);
        if (btnNightLight != null) {
            btnNightLight.setImageResource(R.drawable.ic_night_light);
            setupNightLightButton(btnNightLight);
        }
        statusDot = findViewById(R.id.statusDot);
        statusText = findViewById(R.id.statusText);
        alarmList = findViewById(R.id.alarmList);
        alarms = new ArrayList<>();
        adapter = new AlarmAdapter(this, alarms, new ListAdapterBtnClickListener() {
            // ... (rest of adapter setup)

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
                            writeActionWithAlarm(oos, 2, a);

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
                AlarmCreatorFragment alarmCreatorFragment = AlarmCreatorFragment.newInstance("Edit Alarm");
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


    public void stopAlarm() {
        stopAlarmOverlay.setVisibility(View.GONE);
        new Thread(() -> {
            try (Socket s = new Socket(ServerIP, Port);
                 ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream())) {
                oos.writeObject(5); // Stop action
                oos.writeObject(new Alarm("0000", new int[]{0,0,0,0,0,0,0}, "dummy", false, "dummy-id"));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void showStopOverlay() {
        stopAlarmOverlay.setVisibility(View.VISIBLE);
        Animation animation = new AlphaAnimation(1, 0); // Change alpha from fully visible to invisible
        animation.setDuration(500); // duration - half a second
        animation.setInterpolator(new LinearInterpolator()); // do not alter animation rate
        animation.setRepeatCount(Animation.INFINITE); // Repeat animation infinitely
        animation.setRepeatMode(Animation.REVERSE); // Reverse animation at the end so the button will fade back in
        btnStopAlarm.startAnimation(animation);
    }

    @Override
    protected void onResume() {
        super.onResume();
        getCurrentAlarmsAndUpdateView();
        // Here you might need a way to check if an alarm is currently ringing to show the overlay.
        // For now, I'll keep it simple as requested.
    }

    /** Connection indicator states shown in the header. */
    static final int STATUS_CONNECTING = 0;
    static final int STATUS_CONNECTED = 1;
    static final int STATUS_DISCONNECTED = 2;

    /** Updates the header dot + label to reflect the last server contact. Safe to call off the UI thread. */
    void setConnectionStatus(final int status) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (statusDot == null || statusText == null) return;
                int colorRes;
                int labelRes;
                switch (status) {
                    case STATUS_CONNECTED:
                        colorRes = R.color.status_online;
                        labelRes = R.string.status_connected;
                        break;
                    case STATUS_DISCONNECTED:
                        colorRes = R.color.status_offline;
                        labelRes = R.string.status_disconnected;
                        break;
                    default:
                        colorRes = R.color.muted;
                        labelRes = R.string.status_connecting;
                        break;
                }
                int color = ContextCompat.getColor(AlarmCenter.this, colorRes);
                statusDot.setBackgroundTintList(ColorStateList.valueOf(color));
                statusText.setText(labelRes);
                statusText.setTextColor(color);
                statusText.setContentDescription(getString(labelRes));
            }
        });
    }

    void getCurrentAlarmsAndUpdateView() {
        setConnectionStatus(STATUS_CONNECTING);
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    alarms.clear();
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    writeAction(oos, 0);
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
                    setConnectionStatus(STATUS_CONNECTED);
                    this.join();
                } catch (UnknownHostException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED:", "UNKOWNHOST");
                    setConnectionStatus(STATUS_DISCONNECTED);
                    Toast toast = Toast.makeText(AlarmCenter.this, "host not available", Toast.LENGTH_LONG);
                } catch (IOException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED:", "IOEXCEPT");
                    setConnectionStatus(STATUS_DISCONNECTED);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                    Log.d("*******NOTRECEIVED: ", "INTERRUPTED");
                    setConnectionStatus(STATUS_DISCONNECTED);
                    Toast toast = Toast.makeText(AlarmCenter.this, "Connection Interrupted", Toast.LENGTH_LONG);
                } catch (ClassNotFoundException e) {
                    e.printStackTrace();
                    setConnectionStatus(STATUS_DISCONNECTED);
                }
            }
        };
        thread.start();
    }

    public void btnAddAlarm(View view) {

        FragmentManager fm = getSupportFragmentManager();
        AlarmCreatorFragment alarmCreatorFragment = AlarmCreatorFragment.newInstance("New Alarm");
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


    public void newAlarm(int hour, int minutes, final boolean isActive, int[] weekdays, final Sequence sequence) {
        System.out.println("entryNewAlarm");

        final String finTimString = formatWireTime(hour, minutes);
        
        // Schedule local notification/overlay
        scheduleLocalAlarm(hour, minutes);

        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
                    Alarm alarm = new Alarm(finTimString, weekdays, "Mumford", isActive, Long.toString(new Date().getTime()));
                    alarm.setSequence(sequence);
                    writeActionWithAlarm(oos, 4, alarm);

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

    private void scheduleLocalAlarm(int hour, int minutes) {
        android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, LocalAlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, hour);
        calendar.set(java.util.Calendar.MINUTE, minutes);
        calendar.set(java.util.Calendar.SECOND, 0);

        if (calendar.before(java.util.Calendar.getInstance())) {
            calendar.add(java.util.Calendar.DATE, 1);
        }

        if (alarmManager != null) {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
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
                    writeActionWithAlarm(oos, 1, a);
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
                    writeAction(oos, 3);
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
        // FIXME: We don't have the alarm object here easily. 
        // For now, pass a dummy/empty alarm or null, and handle it in NotificationReceiver.
        // Or better, pass an identifier if the server can stop by ID.
        PendingIntent actionIntent = PendingIntent.getBroadcast(this, 0, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new NotificationCompat.Builder(this, RiseUpCall.CHANNEL_1_ID)
                .setSmallIcon(R.drawable.notification_vector)
                .setContentTitle("Currently, the Sun is rising")
                .setContentText("Click button below to stop it :)")
                .setColor(ContextCompat.getColor(this, R.color.magenta))
                .setPriority(NotificationManager.IMPORTANCE_HIGH)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .addAction(R.mipmap.ic_launcher, "Turn Lights Off", actionIntent)
                .build();
        notificationManagerCompat.notify(1, notification);
    }

    private void setupNightLightButton(ImageButton button) {
        Handler longPressHandler = new Handler(Looper.getMainLooper());
        final boolean[] isLongPress = new boolean[]{false};
        final float[] startCoordinates = new float[2];
        final int LONG_PRESS_TIMEOUT_MS = 1000;

        Runnable longPressRunnable = () -> {
            isLongPress[0] = true;
            button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            openNightLightSettings(button);
        };

        button.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    isLongPress[0] = false;
                    startCoordinates[0] = event.getX();
                    startCoordinates[1] = event.getY();
                    v.setPressed(true);
                    longPressHandler.postDelayed(longPressRunnable, LONG_PRESS_TIMEOUT_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = Math.abs(event.getX() - startCoordinates[0]);
                    float dy = Math.abs(event.getY() - startCoordinates[1]);
                    int slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                    if (dx > slop || dy > slop) {
                        longPressHandler.removeCallbacks(longPressRunnable);
                        v.setPressed(false);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    v.setPressed(false);
                    longPressHandler.removeCallbacks(longPressRunnable);
                    if (!isLongPress[0]) {
                        v.playSoundEffect(SoundEffectConstants.CLICK);
                        toggleNightLight();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    longPressHandler.removeCallbacks(longPressRunnable);
                    return true;
            }
            return false;
        });
    }

    public void toggleNightLight(View view) {
        toggleNightLight();
    }

    public void toggleNightLight() {
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    writeAction(oos, 7);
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
    }

    public void openNightLightSettings(View view) {
        NightLightSettings current = loadNightLightSettings();
        NightLightSettingsFragment fragment = NightLightSettingsFragment.newInstance(current);
        fragment.setOnNightLightSettingsSavedListener(settings -> {
            saveNightLightSettingsLocally(settings);
            updateNightLightSettings(settings);
        });
        fragment.show(getSupportFragmentManager(), "fragment_night_light_settings");
    }

    public void updateNightLightSettings(NightLightSettings settings) {
        setNightLightSettings(settings);
    }

    public void setNightLightSettings(NightLightSettings settings) {
        Thread thread = new Thread() {
            @Override
            public void run() {
                try {
                    Socket s = new Socket(ServerIP, Port);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    writeActionWithNightLightSettings(oos, 8, settings);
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
    }

    NightLightSettings loadNightLightSettings() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        float hue = prefs.getFloat(PREF_NL_HUE, DEFAULT_NL_HUE);
        float sat = prefs.getFloat(PREF_NL_SATURATION, DEFAULT_NL_SATURATION);
        float bri = prefs.getFloat(PREF_NL_BRIGHTNESS, DEFAULT_NL_BRIGHTNESS);
        return new NightLightSettings(hue, sat, bri);
    }

    void saveNightLightSettingsLocally(NightLightSettings settings) {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putFloat(PREF_NL_HUE, settings.getHue())
                .putFloat(PREF_NL_SATURATION, settings.getSaturation())
                .putFloat(PREF_NL_BRIGHTNESS, settings.getBrightness())
                .apply();
    }

    @Override
    public void onSaveBtnClick(int hours, int minutes, int[] weekdays, Sequence sequence) {
        newAlarm(hours, minutes, true, weekdays, sequence);

    }

    @Override
    public void onChangeAlarmCase(Alarm a) {
        deleteAlarm(a);
    }
}


