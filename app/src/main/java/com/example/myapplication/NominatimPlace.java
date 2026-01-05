package com.example.myapplication;

import com.google.gson.annotations.SerializedName;

/** Minimal POJO for Nominatim search result */
public class NominatimPlace {
    @SerializedName("lat") public String lat;
    @SerializedName("lon") public String lon;
    @SerializedName("display_name") public String displayName;
    @SerializedName("address") public Address address;

    public static class Address {
        @SerializedName("city") public String city;
        @SerializedName("town") public String town;
        @SerializedName("village") public String village;
        @SerializedName("county") public String county;
        @SerializedName("state") public String state;
    }
}
