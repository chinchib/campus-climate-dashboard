package com.example.campusclimate;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.core.app.ShareCompat;
import androidx.core.content.FileProvider;
import com.google.android.material.color.MaterialColors;
import java.io.File;
import java.io.FileOutputStream;

import com.example.campusclimate.ui.DashboardViewModel;
import com.example.campusclimate.ui.Freshness;
import com.example.campusclimate.ui.GaugeView;
import com.example.campusclimate.ui.WindRoseView;
import com.example.campusclimate.data.SettingsStore;
import com.example.campusclimate.ui.UnitFormat;

import android.content.Intent;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private TextView tvFreshness;
    private SettingsStore settings;
    private TextView tvOffline;
    private long lastTs = 0; // seconds, 0 = nothing received yet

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
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextView tvTemp = findViewById(R.id.tvTemp);
        TextView tvHum = findViewById(R.id.tvHum);
        TextView tvIrr = findViewById(R.id.tvIrr);
        TextView tvWindSpeed = findViewById(R.id.tvWindSpeed);
        TextView tvWindDir = findViewById(R.id.tvWindDir);
        TextView tvPressure = findViewById(R.id.tvPressure);
        tvFreshness = findViewById(R.id.tvFreshness);
        tvOffline = findViewById(R.id.tvOffline);
        GaugeView gaugeIrr = findViewById(R.id.gaugeIrr);
        WindRoseView windRose = findViewById(R.id.windRose);
        settings = new SettingsStore(this);

        DashboardViewModel viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        // TEMPORARY: tap the freshness label to pause/resume the fake data
        tvFreshness.setOnClickListener(v -> viewModel.toggleSimulation());

        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        findViewById(R.id.btnAlerts).setOnClickListener(v ->
                startActivity(new Intent(this, AlertsActivity.class)));

        findViewById(R.id.btnShare).setOnClickListener(v -> shareScreenshot());

        findViewById(R.id.btnShareTop).setOnClickListener(v -> shareScreenshot());

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));


        viewModel.getLatest().observe(this, r -> {
            if (r == null) return;
            lastTs = r.getTs();
            gaugeIrr.setValue((float) r.getIrr());
            windRose.setDirection(r.getWindDir());
            Locale l = Locale.getDefault();
            tvTemp.setText(UnitFormat.temp(r.getTemp(), settings.isFahrenheit(), l));
            tvWindSpeed.setText(UnitFormat.speed(r.getWindSpeed(), settings.isKmh(), l));
            tvHum.setText(String.format(l, "%.0f %%", r.getHum()));
            tvIrr.setText(String.format(l, "%.0f W/m²", r.getIrr()));
            tvWindDir.setText(String.format(l, "%d ° %s", r.getWindDir(), WindRoseView.cardinal(r.getWindDir())));
            tvPressure.setText(String.format(l, "%.1f hPa", r.getPressure()));
            updateFreshness();
        });
    }
    private void shareScreenshot() {
        try {
            // the whole scrollable content, not just what is visible on screen
            View content = ((ViewGroup) findViewById(R.id.main)).getChildAt(0);
            Bitmap bmp = Bitmap.createBitmap(content.getWidth(), content.getHeight(),
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(MaterialColors.getColor(content,
                    com.google.android.material.R.attr.colorSurface, Color.WHITE));
            View shareIcon = findViewById(R.id.btnShareTop);
            shareIcon.setVisibility(View.INVISIBLE);
            try {
                content.draw(canvas);
            } finally {
                shareIcon.setVisibility(View.VISIBLE);
            }

            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new java.io.IOException("Cannot create cache dir");
            }
            File file = new File(dir, "dashboard.png");
            try (FileOutputStream out = new FileOutputStream(file)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }

            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", file);
            new ShareCompat.IntentBuilder(this)
                    .setType("image/png")
                    .setStream(uri)
                    .setChooserTitle("Partager le tableau de bord")
                    .startChooser();
        } catch (Exception e) {
            Toast.makeText(this, "Impossible de créer la capture", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        uiHandler.post(freshnessTick);
    }

    @Override
    protected void onStop() {
        super.onStop();
        uiHandler.removeCallbacks(freshnessTick);
    }

    private void updateFreshness() {
        if (lastTs == 0) return; // nothing received yet
        long age = System.currentTimeMillis() / 1000 - lastTs;
        Freshness f = Freshness.fromAgeSeconds(age);
        switch (f) {
            case FRESH:
                tvFreshness.setText(R.string.status_live);
                tvFreshness.setTextColor(Color.parseColor("#2E7D32"));
                break;
            case STALE:
                tvFreshness.setText(R.string.status_stale);
                tvFreshness.setTextColor(Color.parseColor("#EF6C00"));
                break;
            default:
                tvFreshness.setText(R.string.status_offline);
                tvFreshness.setTextColor(Color.parseColor("#C62828"));
                break;
        }
        tvOffline.setVisibility(f == Freshness.OFFLINE ? View.VISIBLE : View.GONE);
    }
}