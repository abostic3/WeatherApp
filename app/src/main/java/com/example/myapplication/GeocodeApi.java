package com.example.myapplication;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** Nominatim OpenStreetMap geocoding interface */
public interface GeocodeApi {
    @GET("search")
    Call<List<NominatimPlace>> search(
            @Query("postalcode") String postalcode,
            @Query("country") String country,
            @Query("format") String format,
            @Query("limit") int limit,
            @Query("addressdetails") int addressdetails
    );
}
