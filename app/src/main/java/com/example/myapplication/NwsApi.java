package com.example.myapplication;

import com.google.gson.JsonElement;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Minimal NWS Retrofit interface used by the repository */
public interface NwsApi {
    @GET("points/{lat},{lon}")
    Call<PointResponse> getPoint(@Path(value = "lat", encoded = true) String lat, @Path(value = "lon", encoded = true) String lon);

    @GET
    Call<JsonElement> getByUrl(@Url String url);

    @GET("stations/{stationId}/observations/latest")
    Call<Observation> getLatestObservation(@Path("stationId") String stationId, @Query("require_qc") Boolean requireQc);

    @GET("alerts/active")
    Call<com.google.gson.JsonElement> getActiveAlerts();

    // grid forecasts are returned by URLs in the points response; use getByUrl for them
}
