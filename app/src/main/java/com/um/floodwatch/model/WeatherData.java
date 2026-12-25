package com.um.floodwatch.model;

import com.google.firebase.Timestamp;

public class WeatherData {
    public String zoneId;
    public Double rainfallMmLastHour;
    public String riskLevel;
    public Timestamp recordedAt;

    public WeatherData() {}
}