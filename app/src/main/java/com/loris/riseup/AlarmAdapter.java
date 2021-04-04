package com.loris.riseup;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.ToggleButton;

import java.util.ArrayList;
import java.util.Arrays;

public class AlarmAdapter extends ArrayAdapter<Alarm> {
    private ListAdapterBtnClickListener mClickListener = null;

    public AlarmAdapter(Context context, ArrayList<Alarm> alarms, ListAdapterBtnClickListener listener) {

        super(context, 0, alarms);
        mClickListener = listener;

    }


    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        // Get the data item for this position
        Alarm alarm = getItem(position);

        // Check if an existing view is being reused, otherwise inflate the view

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.alarm_object, parent, false);
        }

        // Lookup view for data population

        TextView tvTime = convertView.findViewById(R.id.textViewAlarmItemTime);

        TextView tvRecurrance = convertView.findViewById(R.id.textViewAlarmItemRecurrence);

        ToggleButton tbActive = convertView.findViewById(R.id.buttonAlarmItemActivate);
        tbActive.setTag(position); //For passing the list item index
        tbActive.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View v) {
                // TODO Auto-generated method stub
                if(mClickListener != null)
                    mClickListener.onBtnClick((Integer) v.getTag());
            }
        });

        // Populate the data into the template view using the data object

        tvTime.setText(alarm.getTime());

        tvRecurrance.setText(Arrays.toString(alarm.getWeekdays()));

        if (alarm.isActive()) {
            tbActive.setChecked(true);
        }
        // Return the completed view to render on screen
        return convertView;

    }

}

