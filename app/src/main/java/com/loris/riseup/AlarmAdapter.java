package com.loris.riseup;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import java.util.ArrayList;

public class AlarmAdapter extends ArrayAdapter<Alarm> {
    private static final String[] DAY_LABELS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private static final String[] DAY_PLURALS = {"Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays"};

    private ListAdapterBtnClickListener mClickListener = null;
    private ListAdapterTxtClickListener txtClickListener = null;

    public AlarmAdapter(Context context, ArrayList<Alarm> alarms, ListAdapterBtnClickListener listener, ListAdapterTxtClickListener tlistener) {

        super(context, R.layout.alarm_object, alarms);
        mClickListener = listener;
        txtClickListener = tlistener;

    }

    /**
     * Summarises this client's own weekdays array (indexed Mon=0...Sun=6, matching
     * AlarmCreatorFragment's checkbox order) for the overview. Simple, recognisable
     * patterns get a friendly phrase ("Every day", "Weekdays", "Weekends", "Tuesdays");
     * any other combination falls back to the plain "Mon, Wed, Fri" list.
     * Not the same index order as Alarm.java's server-facing helper (Sun=0) - see WeekdayEncodingTest.
     */
    static String formatWeekdays(int[] weekdays) {
        int count = 0;
        int onlyDay = -1;
        for (int i = 0; i < weekdays.length && i < DAY_LABELS.length; i++) {
            if (weekdays[i] == 1) {
                count++;
                onlyDay = i;
            }
        }

        if (count == 0) return "";
        if (count == 7) return "Every day";
        if (count == 1) return DAY_PLURALS[onlyDay];
        // Mon-Fri all on, weekend off
        if (count == 5 && weekdays.length >= 7 && weekdays[5] == 0 && weekdays[6] == 0) return "Weekdays";
        // Sat + Sun only
        if (count == 2 && weekdays.length >= 7 && weekdays[5] == 1 && weekdays[6] == 1) return "Weekends";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < weekdays.length && i < DAY_LABELS.length; i++) {
            if (weekdays[i] == 1) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(DAY_LABELS[i]);
            }
        }
        return sb.toString();
    }

    /** Formats the raw wire time string ("0730") into "07:30" for display only. */
    static String formatTime(String rawTime) {
        if (rawTime == null || rawTime.length() != 4) return rawTime;
        return rawTime.substring(0, 2) + ":" + rawTime.substring(2);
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

        TextView tvSequenceBadge = convertView.findViewById(R.id.textViewAlarmItemSequenceBadge);

        SwitchCompat tbActive = convertView.findViewById(R.id.buttonAlarmItemActivate);
        tbActive.setTag(position); //For passing the list item index
        tbActive.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View v) {
                if (mClickListener != null)
                    mClickListener.onBtnClick((Integer) v.getTag());
            }
        });

        // Rig text area for clicks
        LinearLayout txtArea = convertView.findViewById(R.id.llTextParent);
        txtArea.setTag(position); //For passing the list item index
        txtArea.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View v) {
                if (txtClickListener != null)
                    txtClickListener.onBtnClick((Integer) v.getTag());
            }
        });

        // Populate the data into the template view using the data object

        tvTime.setText(formatTime(alarm.getTime()));

        tvRecurrance.setText(formatWeekdays(alarm.getWeekdays()));

        tvSequenceBadge.setVisibility(alarm.getSequence() != null ? View.VISIBLE : View.GONE);

        tbActive.setChecked(alarm.isActive());
        // Inactive alarms read as "off": faded card, matching the Riso on/off contrast.
        convertView.setAlpha(alarm.isActive() ? 1f : 0.45f);
        // Return the completed view to render on screen
        return convertView;

    }

}
