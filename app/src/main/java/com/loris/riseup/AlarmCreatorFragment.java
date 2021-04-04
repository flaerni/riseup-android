package com.loris.riseup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TimePicker;

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

public class AlarmCreatorFragment extends DialogFragment implements Button.OnClickListener {
    private Button done;
    private Button cancel;
    private TimePicker tp;
    private CheckBox cbMo;
    private CheckBox cbTu;
    private CheckBox cbWe;
    private CheckBox cbTh;
    private CheckBox cbFr;
    private CheckBox cbSa;
    private CheckBox cbSu;


    public interface TimePickerListener {
        public void onSaveBtnClick(int hours, int minutes, int[] weekdays);
    }

    public AlarmCreatorFragment() { // empty constructor needed
    }


    public static AlarmCreatorFragment newInstance(String title) {

        AlarmCreatorFragment frag = new AlarmCreatorFragment();
        Bundle args = new Bundle();
        args.putString("title", title);

        frag.setArguments(args);
        return frag;

    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.alarm_creator_alert, container);
    }


    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        done = (Button) view.findViewById(R.id.alarmSaveButton);
        cancel = (Button) view.findViewById(R.id.alarmCancelButton);
        tp = view.findViewById(R.id.timePicker);
        cbMo = view.findViewById(R.id.cbMonday);
        cbTu = view.findViewById(R.id.cbTuesday);
        cbWe = view.findViewById(R.id.cbWednesday);
        cbTh = view.findViewById(R.id.cbThursday);
        cbFr = view.findViewById(R.id.cbFriday);
        cbSa = view.findViewById(R.id.cbSaturday);
        cbSu = view.findViewById(R.id.cbSunday);

        // Fetch arguments from bundle and set title

        String title = getArguments().getString("title", "Enter Name");

        getDialog().setTitle(title);

        // Show soft keyboard automatically and request focus to field
        done.requestFocus();
        cancel.requestFocus();
        done.setOnClickListener(this);
        getDialog().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        cancel.setOnClickListener(this::closeWindow);

    }

    public void closeWindow(View v){

        dismiss();
        return;
    }

    @Override
    public void onClick(View v) {
        int[] weekdays = new int[]{1, 1, 1, 1, 1, 1, 1};
        if (cbMo.isChecked()) weekdays[0] = 1;
        else weekdays[0] = 0;
        if (cbTu.isChecked()) weekdays[1] = 1;
        else weekdays[1] = 0;
        if (cbWe.isChecked()) weekdays[2] = 1;
        else weekdays[2] = 0;
        if (cbTh.isChecked()) weekdays[3] = 1;
        else weekdays[3] = 0;
        if (cbFr.isChecked()) weekdays[4] = 1;
        else weekdays[4] = 0;
        if (cbSa.isChecked()) weekdays[5] = 1;
        else weekdays[5] = 0;
        if (cbSu.isChecked()) weekdays[6] = 1;
        else weekdays[6] = 0;


        TimePickerListener tpl = (TimePickerListener) getActivity();
        tpl.onSaveBtnClick(tp.getHour(), tp.getMinute(), weekdays);

        dismiss();
        return;

    }

}