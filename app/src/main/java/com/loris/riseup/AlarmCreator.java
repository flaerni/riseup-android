package com.loris.riseup;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.TimePicker;
import android.widget.TimePicker.OnTimeChangedListener;

public class AlarmCreator extends Dialog implements android.view.View.OnClickListener {

    private TimePicker mTime;

    public AlarmCreator(Context context) {
        super(context);
        setContentView(R.layout.alarm_creator_alert);

        mTime = (TimePicker) findViewById(R.id.timePicker);

        Button done = (Button) findViewById(R.id.alarmSaveButton);
        done.setOnClickListener(this);

        Button cancel = (Button) findViewById(R.id.alarmCancelButton);
        cancel.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.alarmSaveButton:
                AlarmCenter.currentMinutes = mTime.getMinute();
                AlarmCenter.currentHours = mTime.getHour();

            case R.id.alarmCancelButton:
                dismiss();
        }

    }

    public void setTimeListener(OnTimeChangedListener time) {
        mTime.setOnTimeChangedListener(time);
    }

}