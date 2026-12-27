
package com.example.campusclimate;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusclimate.data.local.MeasurementEntity;
import com.example.campusclimate.data.local.MeasurementLocalRepository;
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

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private static final int COLOR_TEMP =
            Color.parseColor("#EF6C00");

    private static final int COLOR_IRR =
            Color.parseColor("#1E88E5");

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter CSV_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LineChart chart;
    private LineChart chartDaily;
    private Button btnDate;

    private MeasurementLocalRepository measurementRepository;

    // CSV file creation launcher
    private final ActivityResultLauncher<String> csvLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("text/csv"),
                    this::writeCsvFile
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.historyRoot), (v, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            bars.left + 16,
                            bars.top + 16,
                            bars.right + 16,
                            bars.bottom + 16
                    );

                    return insets;
                });

        // Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Initialize charts
        chart = findViewById(R.id.chartLive);
        chartDaily = findViewById(R.id.chartDaily);
        btnDate = findViewById(R.id.btnDate);

        // Initialize Room repository
        measurementRepository =
                new MeasurementLocalRepository(getApplicationContext());

        // CSV export button
        findViewById(R.id.btnExportCsv).setOnClickListener(v ->
                exportMeasurementsCsv());

        // Configure charts
        setupChart();
        setupDailyChart();

        // Zoom controls
        findViewById(R.id.btnZoomIn).setOnClickListener(v ->
                zoomX(1.5f));

        findViewById(R.id.btnZoomOut).setOnClickListener(v ->
                zoomX(1f / 1.5f));

        findViewById(R.id.btnZoomReset).setOnClickListener(v ->
                chart.fitScreen());

        // History ViewModel
        HistoryViewModel viewModel =
                new ViewModelProvider(this)
                        .get(HistoryViewModel.class);

        viewModel.getWindow().observe(this, this::updateChart);

        viewModel.getDay().observe(this, this::updateDailyChart);

        viewModel.getSelectedDate().observe(this, date -> {

            btnDate.setText(date.format(DATE_FMT));

            btnDate.setContentDescription(
                    "Choisir la date, actuellement "
                            + date.format(DATE_FMT));
        });

        // Date picker
        btnDate.setOnClickListener(v ->
                showDatePicker(viewModel));
    }

    // =====================================================
    // CSV EXPORT
    // =====================================================

    private void exportMeasurementsCsv() {

        measurementRepository.getAllMeasurements(measurements -> {

            if (measurements == null || measurements.isEmpty()) {

                Toast.makeText(this,
                        "Aucune mesure à exporter",
                        Toast.LENGTH_SHORT).show();

                return;
            }

            csvLauncher.launch(
                    "campus_climate_measurements.csv");
        });
    }

    private void writeCsvFile(Uri uri) {

        if (uri == null) {
            return;
        }

        measurementRepository.getAllMeasurements(measurements -> {

            try {

                OutputStream outputStream =
                        getContentResolver().openOutputStream(uri);

                if (outputStream == null) {
                    throw new IOException(
                            "Impossible d'ouvrir le fichier");
                }

                try (BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(
                                outputStream,
                                StandardCharsets.UTF_8))) {

                    // CSV header
                    writer.write(
                            "timestamp,temperature,humidity,irradiance,"
                                    + "wind_speed,wind_direction,"
                                    + "pressure,uv,source");

                    writer.newLine();

                    // Export measurements
                    for (MeasurementEntity measurement : measurements) {

                        // Convert milliseconds into readable date
                        String timestamp = Instant
                                .ofEpochMilli(measurement.timestamp)
                                .atZone(ZoneId.systemDefault())
                                .format(CSV_DATE_FMT);

                        writer.write(String.format(Locale.US,

                                "%s,%.2f,%.2f,%.2f,%.2f,%d,%.2f,%.2f,%s",

                                timestamp,
                                measurement.temperature,
                                measurement.humidity,
                                measurement.irradiance,
                                measurement.windSpeed,
                                measurement.windDir,
                                measurement.pressure,
                                measurement.uv,
                                measurement.source == null
                                        ? ""
                                        : measurement.source
                        ));

                        writer.newLine();
                    }
                }

                Toast.makeText(this,
                        "Export CSV réussi !",
                        Toast.LENGTH_LONG).show();

            } catch (IOException e) {

                Toast.makeText(this,
                        "Erreur pendant l'export CSV",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // =====================================================
    // DATE PICKER
    // =====================================================

    private void showDatePicker(HistoryViewModel viewModel) {

        long startMs = LocalDate.now()
                .minusDays(29)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli();

        CalendarConstraints constraints =
                new CalendarConstraints.Builder()
                        .setStart(startMs)
                        .setValidator(
                                CompositeDateValidator.allOf(
                                        Arrays.<CalendarConstraints.DateValidator>asList(
                                                DateValidatorPointForward.from(startMs),
                                                DateValidatorPointBackward.now()
                                        )
                                )
                        )
                        .build();

        LocalDate current =
                viewModel.getSelectedDate().getValue();

        long selectionMs = (current != null
                ? current
                : LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli();

        MaterialDatePicker<Long> picker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText("Choisir un jour")
                        .setSelection(selectionMs)
                        .setCalendarConstraints(constraints)
                        .build();

        picker.addOnPositiveButtonClickListener(selection ->

                viewModel.selectDate(
                        Instant.ofEpochMilli(selection)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                )
        );

        picker.show(
                getSupportFragmentManager(),
                "datePicker");
    }

    // =====================================================
    // LIVE CHART: LAST HOUR
    // =====================================================

    private void setupChart() {

        int textColor = MaterialColors.getColor(
                chart,
                com.google.android.material.R.attr.colorOnSurface,
                Color.BLACK);

        chart.setScaleYEnabled(false);

        chart.getDescription().setEnabled(false);
        chart.setNoDataText("Pas de données");
        chart.setNoDataTextColor(textColor);
        chart.getLegend().setTextColor(textColor);

        chart.setContentDescription(
                "Graphique de la température et de l'irradiance "
                        + "sur la dernière heure");

        XAxis x = chart.getXAxis();

        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(textColor);
        x.setAxisMinimum(-60f);
        x.setAxisMaximum(0f);
        x.setGranularity(10f);

        x.setValueFormatter(new ValueFormatter() {

            @Override
            public String getFormattedValue(float value) {

                return value >= 0
                        ? "maint."
                        : (int) value + " min";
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

        for (WeatherReading reading : readings) {

            float minutesAgo =
                    (reading.getTs() - nowS) / 60f;

            if (minutesAgo < -60f) {
                continue;
            }

            temp.add(new Entry(
                    minutesAgo,
                    (float) reading.getTemp()));

            irr.add(new Entry(
                    minutesAgo,
                    (float) reading.getIrr()));
        }

        LineDataSet tempSet =
                new LineDataSet(temp, "Température (°C)");

        tempSet.setAxisDependency(YAxis.AxisDependency.LEFT);
        styleSet(tempSet, COLOR_TEMP);

        LineDataSet irrSet =
                new LineDataSet(irr, "Irradiance (W/m²)");

        irrSet.setAxisDependency(YAxis.AxisDependency.RIGHT);
        styleSet(irrSet, COLOR_IRR);

        chart.setData(new LineData(tempSet, irrSet));
        chart.invalidate();
    }

    private void zoomX(float factor) {

        MPPointF center =
                chart.getViewPortHandler().getContentCenter();

        chart.zoom(factor, 1f, center.x, center.y);
    }

    // =====================================================
    // DAILY CHART: 24 HOURS
    // =====================================================

    private void setupDailyChart() {

        int textColor = MaterialColors.getColor(
                chartDaily,
                com.google.android.material.R.attr.colorOnSurface,
                Color.BLACK);

        chartDaily.getDescription().setEnabled(false);
        chartDaily.setNoDataText("Pas de données pour cette date");
        chartDaily.setNoDataTextColor(textColor);
        chartDaily.getLegend().setTextColor(textColor);
        chartDaily.setScaleYEnabled(false);

        chartDaily.setContentDescription(
                "Courbe d'irradiance solaire sur 24 heures");

        XAxis x = chartDaily.getXAxis();

        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(textColor);
        x.setAxisMinimum(0f);
        x.setAxisMaximum(24f);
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

        LimitLine alert =
                new LimitLine(1100f, "Seuil d'alerte");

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

        for (WeatherReading reading : readings) {

            ZonedDateTime time = Instant
                    .ofEpochSecond(reading.getTs())
                    .atZone(ZoneId.systemDefault());

            float hour = time.getHour()
                    + time.getMinute() / 60f;

            entries.add(new Entry(
                    hour,
                    (float) reading.getIrr()));
        }

        LineDataSet set =
                new LineDataSet(entries, "Irradiance (W/m²)");

        styleSet(set, COLOR_IRR);

        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        set.setDrawFilled(true);
        set.setFillColor(COLOR_IRR);
        set.setFillAlpha(60);

        chartDaily.setData(new LineData(set));
        chartDaily.invalidate();
    }

    // =====================================================
    // COMMON CHART STYLE
    // =====================================================

    private void styleSet(LineDataSet set, int color) {

        set.setColor(color);
        set.setLineWidth(2f);
        set.setDrawCircles(false);
        set.setDrawValues(false);
    }
}
