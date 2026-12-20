package com.example.campusclimate.data.remote;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class ReadingParser {

    private ReadingParser() {}

    /** Returns null for anything malformed. Never throws. */
    public static StationPacket parse(String json) {
        if (json == null || json.trim().isEmpty()) return null;
        try {
            JsonElement root = JsonParser.parseString(json);
            if (root == null || !root.isJsonObject()) return null;
            JsonObject o = root.getAsJsonObject();

            StationPacket p = new StationPacket();
            p.irr = inRange(num(o, "irr"), 0, 1500);
            if (p.irr == null) return null;               // irradiance is mandatory

            // Optional fields: an invalid value is dropped, not the whole packet
            p.temp = inRange(num(o, "temp"), -30, 60);
            p.hum = inRange(num(o, "hum"), 0, 100);
            p.windSpeed = inRange(num(o, "windSpeed"), 0, 75);
            p.windDir = inRange(num(o, "windDir"), 0, 360);
            p.pressure = inRange(num(o, "pressure"), 850, 1100);
            return p;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Double num(JsonObject o, String key) {
        try {
            JsonElement e = o.get(key);
            if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) return null;
            double v = e.getAsDouble();
            return (Double.isNaN(v) || Double.isInfinite(v)) ? null : v;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static Double inRange(Double v, double min, double max) {
        return (v == null || v < min || v > max) ? null : v;
    }
}