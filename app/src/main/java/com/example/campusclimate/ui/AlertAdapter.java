package com.example.campusclimate.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.content.ContextCompat;

import com.example.campusclimate.R;
import com.example.campusclimate.model.AlertEntry;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.VH> {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private List<AlertEntry> items = new ArrayList<>();

    public void submit(List<AlertEntry> list) {
        items = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alert, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AlertEntry a = items.get(position);
        Locale l = Locale.getDefault();
        boolean isTemp = a.getType() == AlertEntry.Type.TEMPERATURE;

        h.tvTitle.setText(isTemp ? "Température élevée" : "Irradiance élevée");
        h.tvIcon.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                isTemp ? R.color.status_stale : R.color.status_offline));
        h.tvDetail.setText(isTemp
                ? String.format(l, "%.1f °C (seuil : %.0f °C)", a.getValue(), a.getThreshold())
                : String.format(l, "%.0f W/m² (seuil : %.0f W/m²)", a.getValue(), a.getThreshold()));
        h.tvTime.setText(Instant.ofEpochSecond(a.getTs())
                .atZone(ZoneId.systemDefault()).format(FMT));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvIcon, tvTitle, tvDetail, tvTime;

        VH(@NonNull View v) {
            super(v);
            tvIcon = v.findViewById(R.id.tvIcon);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvDetail = v.findViewById(R.id.tvDetail);
            tvTime = v.findViewById(R.id.tvTime);
        }
    }
}