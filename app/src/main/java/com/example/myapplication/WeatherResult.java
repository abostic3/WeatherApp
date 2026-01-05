package com.example.myapplication;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonElement;

/** Aggregated result returned to the ViewModel/UI */
public class WeatherResult {
    public PointResponse point;
    public Observation current;
    public ForecastResponse hourly;
    public ForecastResponse daily;
    public String stationId;
    public List<String> errors = new ArrayList<>();
    public JsonElement alerts;
    public String city;
    public String state;
}
