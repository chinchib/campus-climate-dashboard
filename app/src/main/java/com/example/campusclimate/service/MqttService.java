package com.example.campusclimate.service;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.campusclimate.BuildConfig;
import com.example.campusclimate.MainActivity;
import com.example.campusclimate.data.SettingsStore;
import com.example.campusclimate.data.WeatherRepository;
import com.example.campusclimate.data.remote.OpenMeteoApi;
import com.example.campusclimate.data.remote.OpenMeteoResponse;
import com.example.campusclimate.data.remote.ReadingParser;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Foreground service that owns all network work:
 *  - MQTT (plain Paho Java client 1.2.5: the Paho Android Service 1.1.1
 *    crashes on Android 12+ with targetSdk 33);
 *  - Open-Meteo polling every 10 minutes.
 * Nothing runs on the UI thread, and every failure is caught.
 */
public class MqttService extends Service {

    private static final String TAG = "MqttService";
    private static final String CHANNEL_ID = "station_channel";
    private static final int NOTIF_ID = 1001;
    private static final long RETRY_DELAY_S = 15;
    private static final long METEO_PERIOD_MIN = 10;

    private final WeatherRepository repo = WeatherRepository.get();
    private ScheduledExecutorService scheduler;
    private OpenMeteoApi meteoApi;
    private volatile MqttClient client;
    private volatile boolean running;

    /** Call from MainActivity.onCreate. */
    public static void start(Context ctx) {
        ContextCompat.startForegroundService(ctx, new Intent(ctx, MqttService.class));
    }

    /** Call after the broker URL is changed in Settings. */
    public static void restart(Context ctx) {
        ctx.stopService(new Intent(ctx, MqttService.class));
        start(ctx);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NOTIF_ID, buildNotification("Connexion à la station…"));

        running = true;
        scheduler = Executors.newScheduledThreadPool(2);
        meteoApi = OpenMeteoApi.create();

        scheduler.execute(this::connectMqtt);
        scheduler.scheduleWithFixedDelay(this::pollMeteo, 0, METEO_PERIOD_MIN, TimeUnit.MINUTES);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (scheduler != null) scheduler.shutdownNow();
        closeClientQuietly();
        repo.setBrokerConnected(false);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ----- MQTT -----

    private String resolveBrokerUrl() {
        String url = null;
        try {
            url = new SettingsStore(this).getBrokerUrl();
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not read broker URL from settings", e);
        }
        if (url == null || url.trim().isEmpty()) url = BuildConfig.BROKER_URL;
        if (url == null) return "";
        url = url.trim();
        if (url.isEmpty()) return "";
        // Older saved settings may contain only a host or host:port.
        if (!url.contains("://")) {
            url = "tcp://" + url;
            try {
                java.net.URI uri = new java.net.URI(url);
                if (uri.getHost() == null || uri.getUserInfo() != null
                        || (uri.getPath() != null && !uri.getPath().isEmpty())
                        || uri.getQuery() != null || uri.getFragment() != null) return "";
                if (uri.getPort() == -1) url += ":1883";
            } catch (java.net.URISyntaxException e) {
                Log.w(TAG, "Invalid saved MQTT broker address", e);
                return "";
            }
        }
        return url;
    }

    private void connectMqtt() {
        if (!running) return;
        final String url = resolveBrokerUrl();
        final String topic = BuildConfig.MQTT_TOPIC == null ? "" : BuildConfig.MQTT_TOPIC.trim();

        if (url.isEmpty() || topic.isEmpty()) {
            Log.w(TAG, "No broker URL or topic configured: staying offline");
            updateNotification("Aucun broker configuré — hors ligne");
            scheduleRetry();
            return;
        }

        try {
            MqttClient c = new MqttClient(url, "campusclimate-" + UUID.randomUUID(),
                    new MemoryPersistence());
            c.setCallback(new MqttCallbackExtended() {
                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    // Called for the first connect AND every automatic reconnect.
                    submit(() -> subscribe(topic));
                }

                @Override
                public void connectionLost(Throwable cause) {
                    Log.w(TAG, "Connection lost", cause);
                    repo.setBrokerConnected(false);
                    updateNotification("Connexion perdue — reconnexion…");
                }

                @Override
                public void messageArrived(String t, MqttMessage message) {
                    // Must never throw: an exception here makes Paho drop the connection.
                    try {
                        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                        Log.d(TAG, "Received: " + payload);
                        com.example.campusclimate.data.remote.StationPacket packet = ReadingParser.parse(payload);
                        if (packet == null) Log.w(TAG, "Invalid station payload");
                        else repo.onStationPacket(packet);
                    } catch (RuntimeException e) {
                        Log.w(TAG, "Bad packet ignored", e);
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) { }
            });

            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(20);

            client = c;
            Log.i(TAG, "Connecting to MQTT broker");
            c.connect(options);
        } catch (MqttException | RuntimeException e) {
            Log.w(TAG, "MQTT connect failed: " + url, e);
            closeClientQuietly();
            repo.setBrokerConnected(false);
            updateNotification("Broker injoignable — nouvel essai dans " + RETRY_DELAY_S + " s");
            scheduleRetry();
        }
    }

    private void subscribe(String topic) {
        MqttClient c = client;
        if (c == null) return;
        try {
            c.subscribe(topic, 0);
            Log.i(TAG, "Subscribed to MQTT topic: " + topic);
            repo.setBrokerConnected(true);
            updateNotification("Station connectée");
        } catch (MqttException | RuntimeException e) {
            Log.w(TAG, "Subscribe failed", e);
            repo.setBrokerConnected(false);
            if (running) {
                try {
                    scheduler.schedule(() -> {
                        if (running && client == c && c.isConnected()) subscribe(topic);
                    }, RETRY_DELAY_S, TimeUnit.SECONDS);
                } catch (RejectedExecutionException ignored) { }
            }
        }
    }

    private void scheduleRetry() {
        if (!running) return;
        try {
            scheduler.schedule(this::connectMqtt, RETRY_DELAY_S, TimeUnit.SECONDS);
        } catch (RejectedExecutionException ignored) { }
    }

    private void submit(Runnable r) {
        try {
            scheduler.execute(r);
        } catch (RejectedExecutionException ignored) { }
    }

    private void closeClientQuietly() {
        MqttClient c = client;
        client = null;
        if (c == null) return;
        try { if (c.isConnected()) c.disconnectForcibly(1000); } catch (Exception ignored) { }
        try { c.close(); } catch (Exception ignored) { }
    }

    // ----- Open-Meteo -----

    private void pollMeteo() {
        // Catch everything: an exception would silently cancel all future polls.
        try {
            Response<OpenMeteoResponse> r = meteoApi.current(
                    OpenMeteoApi.TANGER_LAT, OpenMeteoApi.TANGER_LON,
                    OpenMeteoApi.CURRENT_FIELDS, "ms").execute();
            if (r.isSuccessful() && r.body() != null) {
                Log.d(TAG, "Open-Meteo OK");
                repo.onOpenMeteo(r.body().current);
            } else {
                Log.w(TAG, "Open-Meteo HTTP " + r.code());
            }
        } catch (Exception e) {
            Log.w(TAG, "Open-Meteo poll failed", e);
        }
    }

    // ----- notification -----

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Station météo", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Connexion en continu à la station climatique");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("Tableau de bord climatique")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @SuppressLint("MissingPermission")
    private void updateNotification(String text) {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification(text));
        } catch (RuntimeException ignored) { }
    }
}