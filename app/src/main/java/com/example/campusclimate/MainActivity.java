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

import com.example.campusclimate.ui.DashboardViewModel;
import com.example.campusclimate.ui.Freshness;
import com.example.campusclimate.ui.GaugeView;
import com.example.campusclimate.ui.WindRoseView;

import android.content.Intent;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private TextView tvFreshness;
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

        DashboardViewModel viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        // TEMPORARY: tap the freshness label to pause/resume the fake data
        tvFreshness.setOnClickListener(v -> viewModel.toggleSimulation());

        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        findViewById(R.id.btnAlerts).setOnClickListener(v ->
                startActivity(new Intent(this, AlertsActivity.class)));

        viewModel.getLatest().observe(this, r -> {
            if (r == null) return;
            lastTs = r.getTs();
            gaugeIrr.setValue((float) r.getIrr());
            windRose.setDirection(r.getWindDir());
            Locale l = Locale.getDefault();
            tvTemp.setText(String.format(l, "%.1f °C", r.getTemp()));
            tvHum.setText(String.format(l, "%.0f %%", r.getHum()));
            tvIrr.setText(String.format(l, "%.0f W/m²", r.getIrr()));
            tvWindSpeed.setText(String.format(l, "%.1f m/s", r.getWindSpeed()));
            tvWindDir.setText(String.format(l, "%d ° %s", r.getWindDir(), WindRoseView.cardinal(r.getWindDir())));
            tvPressure.setText(String.format(l, "%.1f hPa", r.getPressure()));
            updateFreshness();
        });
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