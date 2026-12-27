package com.example.campusclimate;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusclimate.data.SettingsStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SettingsActivity extends AppCompatActivity {

    private SettingsStore store;
    private TextInputEditText etBroker, etTemp, etIrr;
    private TextInputLayout tilTemp, tilIrr;
    private MaterialButtonToggleGroup groupTemp, groupSpeed, groupTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + 16, bars.top + 16, bars.right + 16, bars.bottom + 16);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        store = new SettingsStore(this);
        etBroker = findViewById(R.id.etBroker);
        etTemp = findViewById(R.id.etTempThreshold);
        etIrr = findViewById(R.id.etIrrThreshold);
        tilTemp = findViewById(R.id.tilTemp);
        tilIrr = findViewById(R.id.tilIrr);
        groupTemp = findViewById(R.id.groupTemp);
        groupSpeed = findViewById(R.id.groupSpeed);
        groupTheme = findViewById(R.id.groupTheme);

        load();
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void load() {
        etBroker.setText(store.getBrokerUrl());
        etTemp.setText(fmt(store.getTempThreshold()));
        etIrr.setText(fmt(store.getIrrThreshold()));
        groupTemp.check(store.isFahrenheit() ? R.id.btnF : R.id.btnC);
        groupSpeed.check(store.isKmh() ? R.id.btnKmh : R.id.btnMs);
        switch (store.getTheme()) {
            case SettingsStore.THEME_LIGHT:
                groupTheme.check(R.id.btnThemeLight);
                break;
            case SettingsStore.THEME_DARK:
                groupTheme.check(R.id.btnThemeDark);
                break;
            default:
                groupTheme.check(R.id.btnThemeSystem);
        }
    }

    private void save() {
        Float temp = parsePositive(etTemp, tilTemp);
        Float irr = parsePositive(etIrr, tilIrr);
        if (temp == null || irr == null) return; // error already shown on the field

        String broker = etBroker.getText() == null ? "" : etBroker.getText().toString().trim();
        if (!broker.isEmpty() && !broker.matches("(tcp|ssl|ws|wss)://[^/\\s]+.*")) {
            etBroker.setError("URL MQTT invalide (ex. tcp://broker.hivemq.com:1883)");
            return;
        }
        boolean brokerChanged = !broker.equals(store.getBrokerUrl());
        store.setBrokerUrl(broker);
        if (brokerChanged) com.example.campusclimate.service.MqttService.restart(this);
        store.setTempThreshold(temp);
        store.setIrrThreshold(irr);
        store.setFahrenheit(groupTemp.getCheckedButtonId() == R.id.btnF);
        store.setKmh(groupSpeed.getCheckedButtonId() == R.id.btnKmh);

        int themeId = groupTheme.getCheckedButtonId();
        String theme = themeId == R.id.btnThemeLight ? SettingsStore.THEME_LIGHT
                : themeId == R.id.btnThemeDark ? SettingsStore.THEME_DARK
                : SettingsStore.THEME_SYSTEM;
        store.setTheme(theme);

        Toast.makeText(this, "Paramètres enregistrés", Toast.LENGTH_SHORT).show();
        SettingsStore.applyTheme(theme); // recreates the screens if the theme changed
        finish();
    }

    private Float parsePositive(TextInputEditText et, TextInputLayout til) {
        try {
            String s = et.getText() == null ? "" : et.getText().toString().trim().replace(',', '.');
            float v = Float.parseFloat(s);
            if (!Float.isFinite(v) || v <= 0) throw new NumberFormatException();
            til.setError(null);
            return v;
        } catch (NumberFormatException e) {
            til.setError("Valeur invalide");
            return null;
        }
    }

    private static String fmt(float v) {
        return v == (long) v ? String.valueOf((long) v) : String.valueOf(v);
    }
}