
package com.example.campusclimate.data;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.campusclimate.R;
import com.example.campusclimate.model.AlertEntry;

public class NotificationHelper {

    private static final String CHANNEL_ID = "climate_alerts";

    private final Context context;

    public NotificationHelper(Context context) {
        this.context = context.getApplicationContext();
        createNotificationChannel();
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alertes climatiques",
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(
                    "Notifications de dépassement des seuils climatiques"
            );

            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public void showAlert(
            AlertEntry.Type type,
            double value,
            double threshold) {

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        boolean isTemperature = type == AlertEntry.Type.TEMPERATURE;

        String title = isTemperature
                ? "Température élevée !"
                : "Irradiance élevée !";

        String message = isTemperature
                ? String.format(
                java.util.Locale.getDefault(),
                "%.1f °C dépassent le seuil de %.1f °C",
                value, threshold)
                : String.format(
                java.util.Locale.getDefault(),
                "%.1f W/m² dépassent le seuil de %.1f W/m²",
                value, threshold);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText(message))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(
                isTemperature ? 1001 : 1002,
                builder.build()
        );
    }
}
