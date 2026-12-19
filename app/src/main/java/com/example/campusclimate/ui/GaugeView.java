package com.example.campusclimate.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.google.android.material.color.MaterialColors;

import java.util.Locale;

public class GaugeView extends View {
    private static final float MAX_VALUE = 1200f;
    private static final float START_ANGLE = 135f;
    private static final float SWEEP_ANGLE = 270f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private float displayedValue = 0f;
    private ValueAnimator animator;

    public GaugeView(Context context) {
        super(context);
        init();
    }

    public GaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        int textColor = MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Color.parseColor("#33888888"));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setColor(textColor);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);

        unitPaint.setColor(textColor);
        unitPaint.setTextAlign(Paint.Align.CENTER);

        setContentDescription("Irradiance solaire : aucune donnée");
    }

    /** Sets the value (0 to 1200 W/m²) with a smooth animation. */
    public void setValue(float value) {
        float target = Math.max(0f, Math.min(MAX_VALUE, value));
        setContentDescription(String.format(Locale.getDefault(),
                "Irradiance solaire : %.0f watts par mètre carré", target));
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(displayedValue, target);
        animator.setDuration(500);
        animator.addUpdateListener(a -> {
            displayedValue = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        float stroke = size * 0.10f;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = (size - stroke) / 2f;

        trackPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeWidth(stroke);
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius);

        // background track
        canvas.drawArc(oval, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        // value arc: green, orange from 800, red from 1100 (alert threshold)
        if (displayedValue >= 1100f) arcPaint.setColor(Color.parseColor("#C62828"));
        else if (displayedValue >= 800f) arcPaint.setColor(Color.parseColor("#EF6C00"));
        else arcPaint.setColor(Color.parseColor("#2E7D32"));
        float sweep = SWEEP_ANGLE * (displayedValue / MAX_VALUE);
        canvas.drawArc(oval, START_ANGLE, sweep, false, arcPaint);

        // text in the center
        valuePaint.setTextSize(size * 0.20f);
        unitPaint.setTextSize(size * 0.08f);
        canvas.drawText(String.format(Locale.getDefault(), "%.0f", displayedValue),
                cx, cy + size * 0.04f, valuePaint);
        canvas.drawText("W/m²", cx, cy + size * 0.16f, unitPaint);
    }
}