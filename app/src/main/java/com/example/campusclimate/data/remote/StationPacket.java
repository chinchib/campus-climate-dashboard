package com.example.campusclimate.data.remote;

/**
 * One MQTT packet from the Wokwi station, after validation.
 * Fields are SI units. A null field means "missing or invalid in this packet".
 * Only irr is mandatory: ReadingParser returns null if it is missing.
 */
public class StationPacket {
    public Double temp;       // °C
    public Double hum;        // %
    public Double irr;        // W/m²  (mandatory)
    public Double windSpeed;  // m/s
    public Double windDir;    // degrees, 0 = North
    public Double pressure;   // hPa
}
