package com.loris.riseup;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

/**
 * Keyframe color and brightness editor dialog.
 * Provides a full-contrast circular HSV color wheel for picking Hue and Saturation,
 * paired with a separate Brightness slider control.
 */
public class ColorBrightnessPickerDialog extends DialogFragment {

    private static final String ARG_HUE = "hue";
    private static final String ARG_SATURATION = "saturation";
    private static final String ARG_BRIGHTNESS = "brightness";

    private static final int[] PALETTE_SWATCHES = {
            Color.parseColor("#FFB703"), // mustard
            Color.parseColor("#B74593"), // magenta
            Color.parseColor("#C0392B"), // red
            Color.parseColor("#141414"), // ink
            Color.parseColor("#8A857A"), // muted
            Color.parseColor("#D9D3C6"), // mist
            Color.parseColor("#F3EFE6"), // paper
    };

    public interface OnColorBrightnessPickedListener {
        void onColorBrightnessPicked(float hue, float saturation, float brightness);
    }

    private OnColorBrightnessPickedListener listener;
    private View previewSwatch;
    private ColorWheelView colorWheelView;
    private TextView brightnessLabel;
    private SeekBar brightnessSeekBar;

    public ColorBrightnessPickerDialog() { // empty constructor needed
    }

    public static ColorBrightnessPickerDialog newInstance(float hue, float saturation, float brightness) {
        ColorBrightnessPickerDialog dialog = new ColorBrightnessPickerDialog();
        Bundle args = new Bundle();
        args.putFloat(ARG_HUE, hue);
        args.putFloat(ARG_SATURATION, saturation);
        args.putFloat(ARG_BRIGHTNESS, brightness);
        dialog.setArguments(args);
        return dialog;
    }

    public void setOnColorBrightnessPickedListener(OnColorBrightnessPickedListener listener) {
        this.listener = listener;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_color_brightness_picker, container);
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        previewSwatch = view.findViewById(R.id.colorPreviewSwatch);
        colorWheelView = view.findViewById(R.id.colorWheelView);
        brightnessLabel = view.findViewById(R.id.brightnessLabel);
        brightnessSeekBar = view.findViewById(R.id.brightnessSeekBar);

        Bundle args = getArguments();
        float initialHue = args != null ? args.getFloat(ARG_HUE, 0f) : 0f;
        float initialSaturation = args != null ? args.getFloat(ARG_SATURATION, 1f) : 1f;
        float initialBrightness = args != null ? args.getFloat(ARG_BRIGHTNESS, 1f) : 1f;

        colorWheelView.setColor(initialHue, initialSaturation);
        brightnessSeekBar.setProgress(Math.round(initialBrightness * 100f));

        colorWheelView.setOnColorChangedListener((hue, saturation) -> updatePreviewSwatch());

        brightnessSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateBrightnessLabel();
                updatePreviewSwatch();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        LinearLayout paletteRow = view.findViewById(R.id.paletteSwatchRow);
        buildPaletteSwatches(paletteRow);

        updateBrightnessLabel();
        updatePreviewSwatch();

        Button saveButton = view.findViewById(R.id.colorPickerSaveButton);
        Button cancelButton = view.findViewById(R.id.colorPickerCancelButton);
        saveButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onColorBrightnessPicked(getHue(), getSaturation(), getBrightness());
            }
            dismiss();
        });
        cancelButton.setOnClickListener(v -> dismiss());
    }

    private void buildPaletteSwatches(LinearLayout paletteRow) {
        if (getContext() == null || paletteRow == null) return;
        int swatchSizePx = (int) (32 * getResources().getDisplayMetrics().density);
        int marginPx = (int) (8 * getResources().getDisplayMetrics().density);
        for (int color : PALETTE_SWATCHES) {
            View swatch = new View(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(swatchSizePx, swatchSizePx);
            params.setMarginEnd(marginPx);
            swatch.setLayoutParams(params);
            swatch.setBackground(roundedSwatchDrawable(color));
            swatch.setOnClickListener(v -> {
                float[] hsv = new float[3];
                Color.colorToHSV(color, hsv);
                colorWheelView.setColor(hsv[0], hsv[1]);
                brightnessSeekBar.setProgress(Math.round(hsv[2] * 100));
                updateBrightnessLabel();
                updatePreviewSwatch();
            });
            paletteRow.addView(swatch);
        }
    }

    private void updateBrightnessLabel() {
        if (brightnessLabel != null && isAdded()) {
            brightnessLabel.setText(getString(R.string.brightness_percent, brightnessSeekBar.getProgress()));
        }
    }

    private void updatePreviewSwatch() {
        if (previewSwatch == null || getContext() == null) return;
        int[] rgb = HsvRgb.toRgb(getHue(), getSaturation(), getBrightness());
        int color = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
        previewSwatch.setBackground(roundedSwatchDrawable(color));
    }

    private GradientDrawable roundedSwatchDrawable(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        drawable.setColor(color);
        drawable.setStroke((int) (1.5f * getResources().getDisplayMetrics().density), Color.parseColor("#141414"));
        return drawable;
    }

    public float getHue() {
        return colorWheelView != null ? colorWheelView.getHue() : 0f;
    }

    public float getSaturation() {
        return colorWheelView != null ? colorWheelView.getSaturation() : 1f;
    }

    public float getBrightness() {
        return brightnessSeekBar != null ? brightnessSeekBar.getProgress() / 100f : 1f;
    }
}
