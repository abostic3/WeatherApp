package com.example.myapplication;

import com.google.gson.annotations.SerializedName;

/** Minimal observation POJO */
public class Observation {
    @SerializedName("properties") public Props properties;

    public static class Props {
        @SerializedName("timestamp") public String timestamp;
        @SerializedName("textDescription") public String textDescription;
        @SerializedName("temperature") public Quantity temperature;
        @SerializedName("windSpeed") public Quantity windSpeed;
        @SerializedName("visibility") public Quantity visibility;
    }

    public static class Quantity {
        @SerializedName("value") public Double value;
        @SerializedName("unitCode") public String unitCode;
    }
}
