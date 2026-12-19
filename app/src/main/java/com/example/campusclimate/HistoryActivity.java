package com.example.campusclimate;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusclimate.model.WeatherReading;
import com.example.campusclimate.ui.HistoryViewModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.MPPointF;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.CompositeDateValidator;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.appbar.MaterialToolbar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private static final int COLOR_TEMP = Color.parseColor("#EF6C00");
    private static final int COLOR_IRR = Color.parseColor("#1E88E5");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private LineChart chart;
    private LineChart chartDaily;
    private Button btnDate;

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
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        chart = findViewById(R.id.chartLive);
        chartDaily = findViewById(R.id.chartDaily);
        btnDate = findViewById(R.id.btnDate);
        setupChart();
        setupDailyChart();

        findViewById(R.id.btnZoomIn).setOnClickListener(v -> zoomX(1.5f));
        findViewById(R.id.btnZoomOut).setOnClickListener(v -> zoomX(1f / 1.5f));
        findViewById(R.id.btnZoomReset).setOnClickListener(v -> chart.fitScreen());

        HistoryViewModel viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        viewModel.getWindow().observe(this, this::updateChart);
        viewModel.getDay().observe(this, this::updateDailyChart);
        viewModel.getSelectedDate().observe(this, d -> {
            btnDate.setText(d.format(DATE_FMT));
            btnDate.setContentDescription("Choisir la date, actuellement " + d.format(DATE_FMT));
        });

        btnDate.setOnClickListener(v -> showDatePicker(viewModel));
    }

    // ---------- date picker (last 30 days) ----------

    private void showDatePicker(HistoryViewModel viewModel) {
        long startMs = LocalDate.now().minusDays(29)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setStart(startMs)
                .setValidator(CompositeDateValidator.allOf(
                        Arrays.<CalendarConstraints.DateValidator>asList(
                                DateValidatorPointForward.from(startMs),
                                DateValidatorPointBackward.now())))
                .build();

        LocalDate current = viewModel.getSelectedDate().getValue();
        long selectionMs = (current != null ? current : LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Choisir un jour")
                .setSelection(selectionMs)
                .setCalendarConstraints(constraints)
                .build();

        picker.addOnPositiveButtonClickListener(sel ->
                viewModel.selectDate(Instant.ofEpochMilli(sel).atZone(ZoneOffset.UTC).toLocalDate()));

        picker.show(getSupportFragmentManager(), "datePicker");
    }

    // ---------- live 1h chart ----------

    private void setupChart() {
        int textColor = MaterialColors.getColor(chart,
                com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        chart.setScaleYEnabled(false);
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
        left.setTextColor(textColor);
        YAxis right = chart.getAxisRight();
        right.setTextColor(textColor);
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

    private void zoomX(float factor) {
        MPPointF c = chart.getViewPortHandler().getContentCenter();
        chart.zoom(factor, 1f, c.x, c.y);
    }

    // ---------- daily chart ----------

    private void setupDailyChart() {
        int textColor = MaterialColors.getColor(chartDaily,
                com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        chartDaily.getDescription().setEnabled(false);
        chartDaily.setNoDataText("Pas de données pour cette date");
        chartDaily.setNoDataTextColor(textColor);
        chartDaily.getLegend().setTextColor(textColor);
        chartDaily.setScaleYEnabled(false);
        chartDaily.setContentDescription("Courbe d'irradiance solaire de la journée, de 6 heures à 20 heures");

        XAxis x = chartDaily.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(textColor);
        x.setAxisMinimum(6f);
        x.setAxisMaximum(20f);
        x.setGranularity(2f);
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return (int) value + "h";
            }
        });

        YAxis left = chartDaily.getAxisLeft();
        left.setTextColor(textColor);
        left.setAxisMinimum(0f);
        left.setAxisMaximum(1200f);
        LimitLine alert = new LimitLine(1100f, "Seuil d'alerte");
        alert.setLineColor(Color.parseColor("#C62828"));
        alert.setTextColor(textColor);
        alert.setLineWidth(1f);
        left.addLimitLine(alert);

        chartDaily.getAxisRight().setEnabled(false);
    }

    private void updateDailyChart(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) {
            chartDaily.clear();
            return;
        }
        List<Entry> entries = new ArrayList<>();
        for (WeatherReading r : readings) {
            ZonedDateTime t = Instant.ofEpochSecond(r.getTs()).atZone(ZoneId.systemDefault());
            float hour = t.getHour() + t.getMinute() / 60f;
            entries.add(new Entry(hour, (float) r.getIrr()));
        }
        LineDataSet set = new LineDataSet(entries, "Irradiance (W/m²)");
        styleSet(set, COLOR_IRR);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        set.setDrawFilled(true);
        set.setFillColor(COLOR_IRR);
        set.setFillAlpha(60);

        chartDaily.setData(new LineData(set));
        chartDaily.invalidate();
    }

    private void styleSet(LineDataSet set, int color) {
        set.setColor(color);
        set.setLineWidth(2f);
        set.setDrawCircles(false);
        set.setDrawValues(false);
    }
}