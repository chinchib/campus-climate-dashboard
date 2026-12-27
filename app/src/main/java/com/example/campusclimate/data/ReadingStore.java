package com.example.campusclimate.data;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import androidx.lifecycle.*;
import com.example.campusclimate.model.*;
import java.util.*;
import java.util.concurrent.*;
public final class ReadingStore extends SQLiteOpenHelper {
    private static ReadingStore instance;
    public static synchronized ReadingStore get(Context c) {
        if (instance == null) instance = new ReadingStore(c.getApplicationContext());
        return instance;
    }
    private final SettingsStore settings;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Long> revision = new MutableLiveData<>(0L);
    private boolean hot, bright;
    private ReadingStore(Context c) {
        super(c, "climate.db", null, 1);
        settings = new SettingsStore(c);
    }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE readings (id INTEGER PRIMARY KEY, ts INTEGER NOT NULL, temp REAL, hum REAL, irr REAL, speed REAL, dir INTEGER, pressure REAL, hot REAL, bright REAL)");
        db.execSQL("CREATE INDEX readings_ts ON readings(ts)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}
    public LiveData<Long> changes() { return revision; }
    public void execute(Runnable task) { io.execute(task); }
    // Called on the repository's background listener thread.
    public synchronized void record(WeatherReading r) {
        io.execute(() -> {
            try {
                double t = settings.getTempThreshold(), i = settings.getIrrThreshold();
                boolean nextHot = r.getTemp() >= t, nextBright = r.getIrr() >= i;
                ContentValues v = new ContentValues();
                v.put("ts",r.getTs()); v.put("temp",r.getTemp()); v.put("hum",r.getHum());
                v.put("irr",r.getIrr()); v.put("speed",r.getWindSpeed());
                v.put("dir",r.getWindDir()); v.put("pressure",r.getPressure());
                if (nextHot && !hot) v.put("hot",t);
                if (nextBright && !bright) v.put("bright",i);
                SQLiteDatabase db = getWritableDatabase();
                db.insertOrThrow("readings",null,v);
                hot = nextHot; bright = nextBright;
                if (r.getTs()%60 < 10) db.delete("readings","ts < ?",new String[]{String.valueOf(r.getTs()-30L*86400)});
                revision.postValue(r.getTs());
            } catch (RuntimeException e) {
                android.util.Log.e("ReadingStore", "Could not save reading", e);
            }
        });
    }
    public List<WeatherReading> readings(long from, long until, boolean perMinute) {
        List<WeatherReading> list = new ArrayList<>();
        String sql = "SELECT ts,temp,hum,irr,speed,dir,pressure FROM readings WHERE ts >= ? AND ts < ?";
        if (perMinute) sql += " GROUP BY ts / 60";
        sql += " ORDER BY ts";
        try (Cursor c = getReadableDatabase().rawQuery(sql,new String[]{""+from,""+until})) {
            while(c.moveToNext()) list.add(new WeatherReading(c.getLong(0),c.getDouble(1),c.getDouble(2),c.getDouble(3),c.getDouble(4),c.getInt(5),c.getDouble(6)));
        }
        return list;
    }
    public List<AlertEntry> alerts() {
        List<AlertEntry> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT ts,temp,irr,hot,bright FROM readings WHERE hot IS NOT NULL OR bright IS NOT NULL ORDER BY ts DESC LIMIT 500",null)) {
            while(c.moveToNext()) {
                if (!c.isNull(3)) list.add(new AlertEntry(c.getLong(0),AlertEntry.Type.TEMPERATURE,c.getDouble(1),c.getDouble(3)));
                if (!c.isNull(4)) list.add(new AlertEntry(c.getLong(0),AlertEntry.Type.IRRADIANCE,c.getDouble(2),c.getDouble(4)));
            }
        }
        return list;
    }
}
