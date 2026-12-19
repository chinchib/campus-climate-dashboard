package com.example.campusclimate;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusclimate.model.WeatherReading;
import com.example.campusclimate.ui.HistoryViewModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.color.MaterialColors;
import com.github.mikephil.charting.utils.MPPointF;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private static final int COLOR_TEMP = Color.parseColor("#EF6C00");
    private static final int COLOR_IRR = Color.parseColor("#1E88E5");
    private LineChart chart;
    private void zoomX(float factor) {
        MPPointF c = chart.getViewPortHandler().getContentCenter();
        chart.zoom(factor, 1f, c.x, c.y);
    }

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

        chart = findViewById(R.id.chartLive);
        findViewById(R.id.btnZoomIn).setOnClickListener(v -> zoomX(1.5f));
        findViewById(R.id.btnZoomOut).setOnClickListener(v -> zoomX(1f / 1.5f));
        findViewById(R.id.btnZoomReset).setOnClickListener(v -> chart.fitScreen());
        setupChart();
        chart.setScaleYEnabled(false);

        HistoryViewModel viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        viewModel.getWindow().observe(this, this::updateChart);
    }

    private void setupChart() {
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
        x.setAxisMinimum(-60f);   // fixed 1-hour window: the data slides inside it
        x.setAxisMaximum(0f);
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

    private void updateChart(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) {
            chart.clear();
            return;
        }
        long nowS = System.currentTimeMillis() / 1000;
        List<Entry> temp = new ArrayList<>();
        List<Entry> irr = new ArrayList<>();
        for (WeatherReading r : readings) {
            float minutesAgo = (r.getTs() - nowS) / 60f; // negative = in the past
            if (minutesAgo < -60f) continue;
            temp.add(new Entry(minutesAgo, (float) r.getTemp()));
            irr.add(new Entry(minutesAgo, (float) r.getIrr()));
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