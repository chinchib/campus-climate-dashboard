package com.example.campusclimate;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HistoryActivity extends AppCompatActivity {

    private static final int COLOR_TEMP = Color.parseColor("#EF6C00");
    private static final int COLOR_IRR = Color.parseColor("#1E88E5");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.historyRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + 16, bars.top + 16, bars.right + 16, bars.bottom + 16);
            return insets;
        });

        LineChart chart = findViewById(R.id.chartLive);
        setupChart(chart);
        showFakeData(chart);
    }

    private void setupChart(LineChart chart) {
        int textColor = MaterialColors.getColor(chart,
                com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        chart.getDescription().setEnabled(false);
        chart.setNoDataText("Pas de données");
        chart.setNoDataTextColor(textColor);
        chart.getLegend().setTextColor(textColor);
        chart.setContentDescription("Graphique de la température et de l'irradiance sur la dernière heure");

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(textColor);
        x.setGranularity(10f);
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value >= 0 ? "maint." : (int) value + " min";
            }
        });

        YAxis left = chart.getAxisLeft();
        left.setTextColor(COLOR_TEMP);
        YAxis right = chart.getAxisRight();
        right.setTextColor(COLOR_IRR);
        right.setAxisMinimum(0f);
    }

    /** TEMPORARY: 60 fake points (1 per minute). Will be replaced by Room data. */
    private void showFakeData(LineChart chart) {
        Random random = new Random();
        List<Entry> temp = new ArrayList<>();
        List<Entry> irr = new ArrayList<>();
        for (int i = -59; i <= 0; i++) {
            temp.add(new Entry(i, (float) (22 + 3 * Math.sin(i / 10.0) + random.nextGaussian() * 0.3)));
            irr.add(new Entry(i, (float) Math.max(0, 600 + 300 * Math.sin(i / 15.0) + random.nextGaussian() * 15)));
        }

        LineDataSet tempSet = new LineDataSet(temp, "Température (°C)");
        tempSet.setAxisDependency(YAxis.AxisDependency.LEFT);
        styleSet(tempSet, COLOR_TEMP);

        LineDataSet irrSet = new LineDataSet(irr, "Irradiance (W/m²)");
        irrSet.setAxisDependency(YAxis.AxisDependency.RIGHT);
        styleSet(irrSet, COLOR_IRR);

        chart.setData(new LineData(tempSet, irrSet));
        chart.invalidate();
    }

    private void styleSet(LineDataSet set, int color) {
        set.setColor(color);
        set.setLineWidth(2f);
        set.setDrawCircles(false);
        set.setDrawValues(false);
    }
}