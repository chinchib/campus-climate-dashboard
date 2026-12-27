
package com.example.campusclimate;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ShareCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusclimate.data.SettingsStore;
import com.example.campusclimate.model.WeatherReading;
import com.example.campusclimate.ui.DashboardViewModel;
import com.example.campusclimate.ui.Freshness;
import com.example.campusclimate.ui.GaugeView;
import com.example.campusclimate.ui.UnitFormat;
import com.example.campusclimate.ui.WindRoseView;
import com.google.android.material.color.MaterialColors;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final Handler uiHandler =
            new Handler(Looper.getMainLooper());

    private TextView tvFreshness, tvOffline, tvTemp, tvHum,
            tvWindSpeed, tvWindDir, tvPressure;

    private GaugeView gaugeIrr;
    private WindRoseView windRose;
    private SettingsStore settings;
    private WeatherReading lastReading;
    private long lastTs = 0;

    // Notification permission request
    private final ActivityResultLauncher<String>
            notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            Toast.makeText(
                                    MainActivity.this,
                                    "Notifications activées",
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Toast.makeText(
                                    MainActivity.this,
                                    "Notifications désactivées",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    // Update data freshness every second
    private final Runnable freshnessTick = new Runnable() {
        @Override
        public void run() {
            updateFreshness();
            uiHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
            );
        }

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        settings = new SettingsStore(this);

        tvTemp = findViewById(R.id.tvTemp);
        tvHum = findViewById(R.id.tvHum);
        tvWindSpeed = findViewById(R.id.tvWindSpeed);
        tvWindDir = findViewById(R.id.tvWindDir);
        tvPressure = findViewById(R.id.tvPressure);
        tvFreshness = findViewById(R.id.tvFreshness);
        tvOffline = findViewById(R.id.tvOffline);

        gaugeIrr = findViewById(R.id.gaugeIrr);
        windRose = findViewById(R.id.windRose);

        // Avoid announcing wind direction twice with TalkBack
        tvWindDir.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        );

        DashboardViewModel viewModel =
                new ViewModelProvider(this)
                        .get(DashboardViewModel.class);

        // Temporary simulation control
        tvFreshness.setOnClickListener(
                v -> viewModel.toggleSimulation()
        );

        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class))
        );

        findViewById(R.id.btnAlerts).setOnClickListener(v ->
                startActivity(new Intent(this, AlertsActivity.class))
        );

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class))
        );

        findViewById(R.id.btnShareTop).setOnClickListener(v ->
                shareScreenshot()
        );

        viewModel.getLatest().observe(this, r -> {
            if (r == null) return;

            lastReading = r;
            lastTs = r.getTs();

            gaugeIrr.setValue((float) r.getIrr());
            windRose.setDirection(r.getWindDir());

            renderTexts(r);
            updateFreshness();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        uiHandler.post(freshnessTick);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Units may have changed in Settings
        if (lastReading != null) {
            renderTexts(lastReading);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        uiHandler.removeCallbacks(freshnessTick);
    }

    private void renderTexts(WeatherReading r) {

        Locale l = Locale.getDefault();

        boolean fahrenheit = settings.isFahrenheit();
        boolean kmh = settings.isKmh();

        tvTemp.setText(
                UnitFormat.temp(r.getTemp(), fahrenheit, l)
        );

        tvHum.setText(
                String.format(l, "%.0f %%", r.getHum())
        );

        tvWindSpeed.setText(
                UnitFormat.speed(r.getWindSpeed(), kmh, l)
        );

        tvWindDir.setText(
                String.format(
                        l,
                        "%d ° %s",
                        r.getWindDir(),
                        WindRoseView.cardinal(r.getWindDir())
                )
        );

        tvPressure.setText(
                String.format(l, "%.1f hPa", r.getPressure())
        );

        describe(
                tvTemp,
                String.format(
                        l,
                        "Température : %.1f %s",
                        fahrenheit
                                ? r.getTemp() * 9.0 / 5.0 + 32
                                : r.getTemp(),
                        fahrenheit
                                ? "degrés Fahrenheit"
                                : "degrés Celsius"
                )
        );

        describe(
                tvHum,
                String.format(l, "Humidité : %.0f pour cent", r.getHum())
        );

        describe(
                tvWindSpeed,
                String.format(
                        l,
                        "Vitesse du vent : %.1f %s",
                        kmh ? r.getWindSpeed() * 3.6 : r.getWindSpeed(),
                        kmh
                                ? "kilomètres par heure"
                                : "mètres par seconde"
                )
        );

        describe(
                tvPressure,
                String.format(
                        l,
                        "Pression atmosphérique : %.1f hectopascals",
                        r.getPressure()
                )
        );
    }

    /** Makes the whole card one TalkBack item. */
    private void describe(TextView value, String spoken) {

        View column = (View) value.getParent();
        View card = (View) column.getParent();

        column.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        );

        card.setFocusable(true);
        card.setContentDescription(spoken);
    }

    private void updateFreshness() {

        if (lastTs == 0) return;

        long age = System.currentTimeMillis() / 1000 - lastTs;

        Freshness f = Freshness.fromAgeSeconds(age);

        int colorRes;
        String label;
        String spoken;

        switch (f) {

            case FRESH:
                colorRes = R.color.status_live;
                label = "● En direct";
                spoken = "Statut des données : en direct";
                break;

            case STALE:
                colorRes = R.color.status_stale;
                label = "● Données anciennes";
                spoken = "Statut des données : anciennes";
                break;

            default:
                colorRes = R.color.status_offline;
                label = "● Hors ligne";
                spoken = "Statut des données : hors ligne";
                break;
        }

        tvFreshness.setText(label);

        tvFreshness.setTextColor(
                ContextCompat.getColor(this, colorRes)
        );

        tvFreshness.setContentDescription(spoken);

        tvOffline.setVisibility(
                f == Freshness.OFFLINE
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    private void shareScreenshot() {

        View shareIcon = findViewById(R.id.btnShareTop);

        try {

            // Capture the whole scrollable content
            View content = ((ViewGroup) findViewById(R.id.main))
                    .getChildAt(0);

            Bitmap bmp = Bitmap.createBitmap(
                    content.getWidth(),
                    content.getHeight(),
                    Bitmap.Config.ARGB_8888
            );

            Canvas canvas = new Canvas(bmp);

            canvas.drawColor(
                    MaterialColors.getColor(
                            content,
                            com.google.android.material.R.attr.colorSurface,
                            Color.WHITE
                    )
            );

            shareIcon.setVisibility(View.INVISIBLE);

            try {
                content.draw(canvas);
            } finally {
                shareIcon.setVisibility(View.VISIBLE);
            }

            File dir = new File(getCacheDir(), "shared");

            if (!dir.exists() && !dir.mkdirs()) {
                throw new java.io.IOException(
                        "Cannot create cache dir"
                );
            }

            File file = new File(dir, "dashboard.png");

            try (FileOutputStream out = new FileOutputStream(file)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }

            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );

            new ShareCompat.IntentBuilder(this)
                    .setType("image/png")
                    .setStream(uri)
                    .setChooserTitle("Partager le tableau de bord")
                    .startChooser();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Impossible de créer la capture",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
