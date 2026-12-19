package com.example.campusclimate.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import com.google.android.material.color.MaterialColors;

import java.util.Locale;

public class WindRoseView extends View {
    private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint northPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();

    private float displayedAngle = 0f; // can grow past 360, normalised when drawing
    private ValueAnimator animator;

    public WindRoseView(Context context) {
        super(context);
        init();
    }

    public WindRoseView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    /** 8-point compass name in French (N, NE, E, SE, S, SO, O, NO). */
    public static String cardinal(float degrees) {
        float d = ((degrees % 360) + 360) % 360;
        return CARDINALS[Math.round(d / 45f) % 8];
    }

    private void init() {
        int textColor = MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(Color.parseColor("#66888888"));

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setColor(Color.parseColor("#88888888"));

        labelPaint.setColor(textColor);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        northPaint.setColor(Color.parseColor("#C62828"));
        northPaint.setTextAlign(Paint.Align.CENTER);
        northPaint.setFakeBoldText(true);

        headPaint.setColor(Color.parseColor("#C62828"));
        headPaint.setStyle(Paint.Style.FILL);

        tailPaint.setColor(Color.parseColor("#888888"));
        tailPaint.setStyle(Paint.Style.FILL);

        hubPaint.setColor(textColor);
        hubPaint.setStyle(Paint.Style.FILL);

        setContentDescription("Rose des vents : aucune donnée");
    }

    /** Direction the wind comes FROM, in degrees (0 = North, 90 = East). */
    public void setDirection(float degrees) {
        float target = ((degrees % 360) + 360) % 360;
        float current = ((displayedAngle % 360) + 360) % 360;
        float delta = ((target - current + 540) % 360) - 180; // shortest way round
        float end = displayedAngle + delta;

        setContentDescription(String.format(Locale.getDefault(),
                "Rose des vents : vent de direction %s, %.0f degrés", cardinal(target), target));

        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(displayedAngle, end);
        animator.setDuration(600);
        animator.addUpdateListener(a -> {
            displayedAngle = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = size / 2f - size * 0.04f;

        ringPaint.setStrokeWidth(size * 0.015f);
        tickPaint.setStrokeWidth(size * 0.01f);
        labelPaint.setTextSize(size * 0.10f);
        northPaint.setTextSize(size * 0.10f);

        // outer ring
        canvas.drawCircle(cx, cy, radius, ringPaint);

        // ticks every 45 degrees
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            float sx = (float) Math.sin(a);
            float sy = (float) -Math.cos(a);
            canvas.drawLine(cx + sx * radius * 0.92f, cy + sy * radius * 0.92f,
                    cx + sx * radius, cy + sy * radius, tickPaint);
        }

        // N / E / S / O labels
        float labelR = radius * 0.78f;
        float offset = labelPaint.getTextSize() * 0.35f;
        canvas.drawText("N", cx, cy - labelR + offset, northPaint);
        canvas.drawText("E", cx + labelR, cy + offset, labelPaint);
        canvas.drawText("S", cx, cy + labelR + offset, labelPaint);
        canvas.drawText("O", cx - labelR, cy + offset, labelPaint);

        // rotating arrow (red head points to where the wind comes from)
        canvas.save();
        canvas.rotate(displayedAngle, cx, cy);
        float len = radius * 0.58f;
        float w = radius * 0.13f;

        arrow.reset();
        arrow.moveTo(cx, cy - len);
        arrow.lineTo(cx - w, cy);
        arrow.lineTo(cx + w, cy);
        arrow.close();
        canvas.drawPath(arrow, headPaint);

        arrow.reset();
        arrow.moveTo(cx, cy + len * 0.6f);
        arrow.lineTo(cx - w, cy);
        arrow.lineTo(cx + w, cy);
        arrow.close();
        canvas.drawPath(arrow, tailPaint);
        canvas.restore();

        // hub
        canvas.drawCircle(cx, cy, radius * 0.05f, hubPaint);
    }
}