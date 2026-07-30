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

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

/**
 * Hand-rolled hue/saturation/brightness picker (three sliders, not a 2D square) so brightness
 * reads as its own authored, curve-able value rather than a corner of a picker — see the
 * "Custom light sequences" plan notes. Uses android.graphics.Color's HSV helpers purely for
 * this picker's own live preview; the sequence engine's actual output uses the duplicated
 * HsvRgb class so the preview strip matches the server bit-for-bit.
 */
public class ColorBrightnessPickerDialog extends DialogFragment {

    private static final String ARG_HUE = "hue";
    private static final String ARG_SATURATION = "saturation";
    private static final String ARG_BRIGHTNESS = "brightness";

    private static final int[] PALETTE_SWATCHES = {
            Color.parseColor("#B74593"), // magenta
            Color.parseColor("#FFB703"), // mustard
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
    private SeekBar hueSeekBar;
    private SeekBar saturationSeekBar;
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
        hueSeekBar = view.findViewById(R.id.hueSeekBar);
        saturationSeekBar = view.findViewById(R.id.saturationSeekBar);
        brightnessSeekBar = view.findViewById(R.id.brightnessSeekBar);

        Bundle args = getArguments();
        hueSeekBar.setProgress(Math.round(args.getFloat(ARG_HUE, 0f)));
        saturationSeekBar.setProgress(Math.round(args.getFloat(ARG_SATURATION, 1f) * 100));
        brightnessSeekBar.setProgress(Math.round(args.getFloat(ARG_BRIGHTNESS, 1f) * 100));

        SeekBar.OnSeekBarChangeListener updatePreview = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updatePreviewSwatch();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        hueSeekBar.setOnSeekBarChangeListener(updatePreview);
        saturationSeekBar.setOnSeekBarChangeListener(updatePreview);
        brightnessSeekBar.setOnSeekBarChangeListener(updatePreview);

        LinearLayout paletteRow = view.findViewById(R.id.paletteSwatchRow);
        buildPaletteSwatches(paletteRow);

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
                hueSeekBar.setProgress(Math.round(hsv[0]));
                saturationSeekBar.setProgress(Math.round(hsv[1] * 100));
                brightnessSeekBar.setProgress(Math.round(hsv[2] * 100));
                updatePreviewSwatch();
            });
            paletteRow.addView(swatch);
        }
    }

    private void updatePreviewSwatch() {
        int[] rgb = HsvRgb.toRgb(getHue(), getSaturation(), getBrightness());
        int color = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
        previewSwatch.setBackground(roundedSwatchDrawable(color));
    }

    private GradientDrawable roundedSwatchDrawable(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        drawable.setColor(color);
        return drawable;
    }

    private float getHue() {
        return hueSeekBar.getProgress();
    }

    private float getSaturation() {
        return saturationSeekBar.getProgress() / 100f;
    }

    private float getBrightness() {
        return brightnessSeekBar.getProgress() / 100f;
    }
}
