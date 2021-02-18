package com.loris.riseup;

import android.app.Dialog;
import android.app.DialogFragment;
import android.os.Bundle;
import android.widget.TimePicker;
import android.widget.TimePicker.OnTimeChangedListener;

import java.util.Calendar;

public class AlarmCreatorFragment extends DialogFragment implements OnTimeChangedListener {

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        // Use the current time as the default values for the picker
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int monthOfYear = c.get(Calendar.MONTH);
        int dayOfMonth = c.get(Calendar.DAY_OF_MONTH);
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);

        AlarmCreator myDialog = new AlarmCreator(getActivity());
        myDialog.setTimeListener(this);
        return myDialog;
    }

    @Override
    public void onTimeChanged(TimePicker view, int hourOfDay, int minute) {


    }
}