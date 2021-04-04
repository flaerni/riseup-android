package com.loris.riseup;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

import java.io.IOException;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Date;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Alarm implements Serializable, Job, Comparable<Alarm> {
    private static final long serialVersionUID = 8753411015449880556L;

    private final int snoozeTimeInMinutes = 10;
    private boolean isActive; // if true Alarm is active as an reoccuring event
    private static volatile boolean notStopped = true; // referring to one WakeUpCall, set false to interrupt execution of lights & Sound

    private String id; //generated from currenttime
    private String time;
    private int[] weekdays = new int[7];
    private String wakeUpSong;
    transient static Runtime rt;
    transient static boolean rtActive = false;


    public Alarm() {
    }

    public Alarm(String wakeUpTime, int[] weekdays, String wakeUpSong, boolean isActive, String id) {
        this.id = id;
        this.isActive = isActive;
        this.time = wakeUpTime;
        this.weekdays = weekdays;
        this.wakeUpSong = wakeUpSong;
        System.out.println("alarm created");
    }


    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        System.out.println("it is time: " + new Date());
        doSunrise();
    }

    private void doSunrise() {
        int r = 0; // pin 22
        int g = 0; // pin 17
        int b = 0; // Pin 24
        try {
            if (!rtActive) {
                rt = Runtime.getRuntime();
                Process pr = rt.exec("sudo pigpiod");
                rtActive = true;
            }
            Process pr = rt.exec("pigs p 22 " + r);
            pr = rt.exec("pigs p 24 " + b);
            pr = rt.exec("pigs p 17 " + g);

            for (int i = 0; i <= 10; i++) {
                // following color change sequence temporary  for testing
                if (notStopped) {
                    r += 25;
                    b += 25;
                    g += 25;
                    if (notStopped) {
                        pr = rt.exec("pigs p 22 " + r);
                        pr = rt.exec("pigs p 24 " + b);
                        pr = rt.exec("pigs p 17 " + g);
                    } else return;
                    Thread.sleep(2000);
                } else return;
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return;
    }


    private String getWeekdays(int[] daysArray) {
        String ret = "";
        if (daysArray[1] == 1) ret += "Mo, ";
        if (daysArray[2] == 1) ret += "Di, ";
        if (daysArray[3] == 1) ret += "Mi, ";
        if (daysArray[4] == 1) ret += "Do, ";
        if (daysArray[5] == 1) ret += "Fr, ";
        if (daysArray[6] == 1) ret += "Sa, ";
        if (daysArray[0] == 1) ret += "So, ";

        ret = ret.substring(0, ret.length() - 2);
        return ret;
    }

    public void snooze() {
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        executor.schedule(this::doSunrise, snoozeTimeInMinutes, TimeUnit.MINUTES);
        notStopped = false;
        try {
            Thread.sleep(5000);
            notStopped = true;
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

    }

    public void stopRinging() {
        notStopped = false;
        try {
            Thread.sleep(5000);
            notStopped = true;
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }


    public boolean isNotStopped() {
        return notStopped;
    }

    public void setNotStopped(boolean notStopped) {
        this.notStopped = notStopped;
    }

    public int[] getWeekdays() {
        return weekdays;
    }

    public void setWeekdays(int[] weekdays) {
        this.weekdays = weekdays;
    }

    public String getWakeUpSong() {
        return wakeUpSong;
    }

    public void setWakeUpSong(String wakeUpSong) {
        this.wakeUpSong = wakeUpSong;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String id) {
        this.time = time;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }


    public static void showOffLights() {
        int r = 0; // pin 22
        int g = 0; // pin 17
        int b = 0; // Pin 24
        try {
            if (!rtActive) {
                rt = Runtime.getRuntime();
                Process pr = rt.exec("sudo pigpiod");
                rtActive = true;
            }
            Process pr = rt.exec("pigs p 22 " + r);
            pr = rt.exec("pigs p 24 " + b);
            pr = rt.exec("pigs p 17 " + g);
            Random rand = new Random();
            for (int i = 0; i <= 30; i++) {
                // following color change sequence temporary  for testing
                if (notStopped) {
                    r = rand.nextInt(256);
                    g = rand.nextInt(256);
                    b = rand.nextInt(256);
                    if (notStopped) {
                        pr = rt.exec("pigs p 22 " + r);
                        pr = rt.exec("pigs p 24 " + b);
                        pr = rt.exec("pigs p 17 " + g);
                    } else {
                        pr = rt.exec("pigs p 22 0");
                        pr = rt.exec("pigs p 24 0");
                        pr = rt.exec("pigs p 17 0");
                        pr.destroy();
                        return;
                    }
                    Thread.sleep(500);
                } else {
                    pr = rt.exec("pigs p 22 0");
                    pr = rt.exec("pigs p 24 0");
                    pr = rt.exec("pigs p 17 0");
                    pr.destroy();
                    return;
                }
            }
            pr.destroy();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return;
    }


    @Override
    public String toString() {
        return "Alarm time: " + time.substring(0, 2) + ":" + time.substring(2, 4) + " | Weekdays: " + getWeekdays(weekdays) + " | Song: " + wakeUpSong + " | Active: " + isActive + " | ID: " + id;
    }


    @Override
    public int compareTo(Alarm o) {
        if (o.time.equals(this.time) && o.isActive == this.isActive && Arrays.equals(o.weekdays, this.weekdays) || this.id.equals(o.getId()))
            return 0;
        else if (Integer.parseInt(this.time) >= Integer.parseInt(o.time)) return 1;
        else return -1;
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof Alarm) {
            Alarm a = (Alarm) o;
            if (a.getId().equals(this.id)) return true;
        }
        return false;
    }

}
