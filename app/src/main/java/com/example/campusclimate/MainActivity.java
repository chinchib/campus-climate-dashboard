package com.example.campusclimate;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusclimate.ui.DashboardViewModel;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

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

        DashboardViewModel viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
        viewModel.getLatest().observe(this, r -> {
            if (r == null) return;
            Locale l = Locale.getDefault();
            tvTemp.setText(String.format(l, "%.1f °C", r.getTemp()));
            tvHum.setText(String.format(l, "%.0f %%", r.getHum()));
            tvIrr.setText(String.format(l, "%.0f W/m²", r.getIrr()));
            tvWindSpeed.setText(String.format(l, "%.1f m/s", r.getWindSpeed()));
            tvWindDir.setText(String.format(l, "%d °", r.getWindDir()));
            tvPressure.setText(String.format(l, "%.1f hPa", r.getPressure()));
        });
    }
}