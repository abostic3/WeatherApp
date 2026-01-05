package com.example.myapplication;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** Minimal forecast POJO capturing periods */
public class ForecastResponse {
    @SerializedName("properties") public ForecastProperties properties;

    public static class ForecastProperties {
        @SerializedName("periods") public List<Period> periods;
    }

    public static class Period {
        @SerializedName("number") public Integer number;
        @SerializedName("name") public String name;
        @SerializedName("startTime") public String startTime;
        @SerializedName("temperature") public Integer temperature;
        @SerializedName("temperatureUnit") public String temperatureUnit;
        @SerializedName("shortForecast") public String shortForecast;
        @SerializedName("detailedForecast") public String detailedForecast;
    }
}
