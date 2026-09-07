package com.loris.riseup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Full sequence editor dialog: composes SequenceTimelineView (progression chart + full-contrast
 * gradient preview), BezierEditorView (per-segment easing), and ColorBrightnessPickerDialog
 * (full-contrast color wheel + separate brightness slider).
 * Works on a mutable in-memory copy of the keyframe list; nothing is written back to the
 * caller until Save is pressed.
 */
public class SequenceEditorFragment extends DialogFragment {

    private static final String ARG_SEQUENCE = "sequence";
    private static final long DEFAULT_SEGMENT_GAP_MS = 5 * 60 * 1000L;

    public interface OnSequenceSavedListener {
        void onSequenceSaved(Sequence sequence);
    }

    private List<Keyframe> workingKeyframes;
    private int selectedKeyframeIndex = -1;
    private int selectedSegmentIndex = -1;

    private SequenceTimelineView timelineView;
    private BezierEditorView bezierEditorView;
    private TextView easingLabel;

    private OnSequenceSavedListener listener;

    public SequenceEditorFragment() { // empty constructor needed
    }

    public static SequenceEditorFragment newInstance(@Nullable Sequence initialSequence) {
        SequenceEditorFragment fragment = new SequenceEditorFragment();
        Bundle args = new Bundle();
        if (initialSequence != null) {
            args.putSerializable(ARG_SEQUENCE, new ArrayList<>(initialSequence.getKeyframes()));
        }
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnSequenceSavedListener(OnSequenceSavedListener listener) {
        this.listener = listener;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_sequence_editor, container);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<Keyframe> initial = (List<Keyframe>) getArguments().getSerializable(ARG_SEQUENCE);
        workingKeyframes = initial != null ? new ArrayList<>(initial) : defaultKeyframes();

        timelineView = view.findViewById(R.id.sequenceTimelineView);
        bezierEditorView = view.findViewById(R.id.bezierEditorView);
        easingLabel = view.findViewById(R.id.easingLabel);

        RadioGroup curveToggleGroup = view.findViewById(R.id.curveToggleGroup);
        if (curveToggleGroup != null) {
            curveToggleGroup.setOnCheckedChangeListener((group, checkedId) -> {
                if (checkedId == R.id.curveToggleBrightness) {
                    timelineView.setCurveMode(SequenceTimelineView.CurveMode.BRIGHTNESS);
                } else if (checkedId == R.id.curveToggleSaturation) {
                    timelineView.setCurveMode(SequenceTimelineView.CurveMode.SATURATION);
                }
            });
        }

        timelineView.setKeyframes(workingKeyframes);
        timelineView.setOnKeyframeTappedListener(index -> {
            selectedKeyframeIndex = index;
            Keyframe keyframe = workingKeyframes.get(index);
            ColorBrightnessPickerDialog picker = ColorBrightnessPickerDialog.newInstance(
                    keyframe.getHue(), keyframe.getSaturation(), keyframe.getBrightness());
            picker.setOnColorBrightnessPickedListener((hue, saturation, brightness) -> {
                keyframe.setHue(hue);
                keyframe.setSaturation(saturation);
                keyframe.setBrightness(brightness);
                timelineView.invalidate();
            });
            picker.show(getChildFragmentManager(), "fragment_color_picker");
        });
        timelineView.setOnSegmentTappedListener(index -> {
            selectedSegmentIndex = index;
            Keyframe segmentStart = workingKeyframes.get(index);
            bezierEditorView.setEasing(segmentStart.getEaseX1(), segmentStart.getEaseY1(),
                    segmentStart.getEaseX2(), segmentStart.getEaseY2());
            bezierEditorView.setVisibility(View.VISIBLE);
            if (easingLabel != null) {
                easingLabel.setVisibility(View.VISIBLE);
            }
        });

        bezierEditorView.setOnEasingChangedListener((x1, y1, x2, y2) -> {
            if (selectedSegmentIndex != -1) {
                Keyframe segmentStart = workingKeyframes.get(selectedSegmentIndex);
                segmentStart.setEaseX1(x1);
                segmentStart.setEaseY1(y1);
                segmentStart.setEaseX2(x2);
                segmentStart.setEaseY2(y2);
                timelineView.invalidate();
            }
        });

        Button addButton = view.findViewById(R.id.addKeyframeButton);
        Button removeButton = view.findViewById(R.id.removeKeyframeButton);
        addButton.setOnClickListener(v -> addKeyframe());
        removeButton.setOnClickListener(v -> removeSelectedKeyframe());

        Button saveButton = view.findViewById(R.id.sequenceSaveButton);
        Button cancelButton = view.findViewById(R.id.sequenceCancelButton);
        saveButton.setOnClickListener(v -> save());
        cancelButton.setOnClickListener(v -> dismiss());
    }

    private void addKeyframe() {
        if (workingKeyframes.size() >= Sequence.MAX_KEYFRAMES) {
            Toast.makeText(getContext(), "Sequence already has the maximum of "
                    + Sequence.MAX_KEYFRAMES + " keyframes", Toast.LENGTH_SHORT).show();
            return;
        }
        Keyframe last = workingKeyframes.get(workingKeyframes.size() - 1);
        long newOffsetMs = Math.min(last.getOffsetMs() + DEFAULT_SEGMENT_GAP_MS, Sequence.MAX_TOTAL_DURATION_MS);
        if (newOffsetMs <= last.getOffsetMs()) {
            Toast.makeText(getContext(), "Sequence is already at the maximum duration", Toast.LENGTH_SHORT).show();
            return;
        }
        Keyframe newKeyframe = new Keyframe(newOffsetMs, last.getHue(), last.getSaturation(), last.getBrightness(),
                0.25f, 0.1f, 0.75f, 0.9f);
        workingKeyframes.add(newKeyframe);
        timelineView.invalidate();
    }

    private void removeSelectedKeyframe() {
        if (selectedKeyframeIndex <= 0 || selectedKeyframeIndex >= workingKeyframes.size()) {
            Toast.makeText(getContext(), "Tap a keyframe first to select it for removal", Toast.LENGTH_SHORT).show();
            return;
        }
        if (workingKeyframes.size() <= 2) {
            Toast.makeText(getContext(), "A sequence needs at least 2 keyframes", Toast.LENGTH_SHORT).show();
            return;
        }
        workingKeyframes.remove(selectedKeyframeIndex);
        selectedKeyframeIndex = -1;
        selectedSegmentIndex = -1;
        bezierEditorView.setVisibility(View.GONE);
        if (easingLabel != null) {
            easingLabel.setVisibility(View.GONE);
        }
        timelineView.invalidate();
    }

    private void save() {
        Sequence sequence = new Sequence(workingKeyframes);
        try {
            sequence.validate();
        } catch (IllegalArgumentException e) {
            Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (listener != null) {
            listener.onSequenceSaved(sequence);
        }
        dismiss();
    }

    private static List<Keyframe> defaultKeyframes() {
        List<Keyframe> keyframes = new ArrayList<>();
        keyframes.add(new Keyframe(0, 20f, 1f, 0f, 0.25f, 0.1f, 0.75f, 0.9f));
        keyframes.add(new Keyframe(DEFAULT_SEGMENT_GAP_MS, 45f, 0.8f, 1f, 0.25f, 0.1f, 0.75f, 0.9f));
        return keyframes;
    }
}
