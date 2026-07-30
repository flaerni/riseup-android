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
    private Button delete;
    private Button customizeSequence;
    private TimePicker tp;
    private CheckBox cbMo;
    private CheckBox cbTu;
    private CheckBox cbWe;
    private CheckBox cbTh;
    private CheckBox cbFr;
    private CheckBox cbSa;
    private CheckBox cbSu;
    private Alarm alarmInQuestion;
    private Sequence sequence;


    public interface TimePickerListener {
        public void onSaveBtnClick(int hours, int minutes, int[] weekdays, Sequence sequence);
    }

    public interface TimePickerChangeListener {
        public void onChangeAlarmCase(Alarm a);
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
        delete = (Button) view.findViewById(R.id.alarmDeleteButton);
        delete.setVisibility(View.GONE);
        customizeSequence = (Button) view.findViewById(R.id.customizeSequenceButton);
        tp = view.findViewById(R.id.timePicker);
        cbMo = view.findViewById(R.id.cbMonday);
        cbMo.setChecked(true);
        cbTu = view.findViewById(R.id.cbTuesday);
        cbTu.setChecked(true);
        cbWe = view.findViewById(R.id.cbWednesday);
        cbWe.setChecked(true);
        cbTh = view.findViewById(R.id.cbThursday);
        cbTh.setChecked(true);
        cbFr = view.findViewById(R.id.cbFriday);
        cbFr.setChecked(true);
        cbSa = view.findViewById(R.id.cbSaturday);
        cbSa.setChecked(true);
        cbSu = view.findViewById(R.id.cbSunday);
        cbSu.setChecked(true);

        // Fill data if change Alarm
        if (alarmInQuestion != null) {
            delete.setVisibility(View.VISIBLE);
            tp.setHour(Integer.parseInt(alarmInQuestion.getTime().substring(0, 2)));
            tp.setMinute(Integer.parseInt(alarmInQuestion.getTime().substring(2)));
            if (alarmInQuestion.getWeekdays()[0] == 1) cbMo.setChecked(true);
            else cbMo.setChecked(false);
            if (alarmInQuestion.getWeekdays()[1] == 1) cbTu.setChecked(true);
            else cbTu.setChecked(false);
            if (alarmInQuestion.getWeekdays()[2] == 1) cbWe.setChecked(true);
            else cbWe.setChecked(false);
            if (alarmInQuestion.getWeekdays()[3] == 1) cbTh.setChecked(true);
            else cbTh.setChecked(false);
            if (alarmInQuestion.getWeekdays()[4] == 1) cbFr.setChecked(true);
            else cbFr.setChecked(false);
            if (alarmInQuestion.getWeekdays()[5] == 1) cbSa.setChecked(true);
            else cbSa.setChecked(false);
            if (alarmInQuestion.getWeekdays()[6] == 1) cbSu.setChecked(true);
            else cbSu.setChecked(false);

            sequence = alarmInQuestion.getSequence();
        }

        // Fetch arguments from bundle and set title

        String title = getArguments().getString("title", "Enter Name");

        getDialog().setTitle(title);

        // Show soft keyboard automatically and request focus to field
        done.requestFocus();
        cancel.requestFocus();
        done.setOnClickListener(this);
        getDialog().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        cancel.setOnClickListener(this::closeWindow);
        delete.setOnClickListener(this::deleteAlarm);
        customizeSequence.setOnClickListener(this::openSequenceEditor);
    }

    public void openSequenceEditor(View v) {
        SequenceEditorFragment fragment = SequenceEditorFragment.newInstance(sequence);
        fragment.setOnSequenceSavedListener(savedSequence -> sequence = savedSequence);
        fragment.show(getChildFragmentManager(), "fragment_sequence_editor");
    }

    public void closeWindow(View v) {
      dismiss();
        return;
    }

    public void deleteAlarm(View v) {
        TimePickerChangeListener tpcl = (TimePickerChangeListener) getActivity();
        tpcl.onChangeAlarmCase(alarmInQuestion);
        dismiss();
        return;
    }

    public void setChangeAlarm(Alarm a) {
        this.alarmInQuestion = a;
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

        if (alarmInQuestion != null) {
            TimePickerChangeListener tpcl = (TimePickerChangeListener) getActivity();
            tpcl.onChangeAlarmCase(alarmInQuestion);
        }


        TimePickerListener tpl = (TimePickerListener) getActivity();
        tpl.onSaveBtnClick(tp.getHour(), tp.getMinute(), weekdays, sequence);

        dismiss();
        return;

    }

}