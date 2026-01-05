package com.example.myapplication;

import com.google.gson.annotations.SerializedName;

/** Minimal mapping of the NWS Points API response for required fields */
public class PointResponse {
    @SerializedName("properties") public Properties properties;

    public static class Properties {
        @SerializedName("forecast") public String forecast;
        @SerializedName("forecastHourly") public String forecastHourly;
        @SerializedName("observationStations") public String observationStations;
        @SerializedName("gridId") public String gridId;
        @SerializedName("gridX") public Integer gridX;
        @SerializedName("gridY") public Integer gridY;
        @SerializedName("cwa") public String office;
    }
}
