package com.example.myapplication;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository orchestrates geocoding + NWS API calls and returns a single WeatherResult.
 * Uses asynchronous Retrofit.enqueue calls and reports completion via a callback.
 */
public class WeatherRepository {
    private final GeocodeApi geocodeApi;
    private final NwsApi nwsApi;

    public interface RepoCallback {
        void onComplete(WeatherResult result);
        void onError(String error);
    }

    public WeatherRepository() {
        Retrofit geo = ApiClient.create("https://nominatim.openstreetmap.org/");
        geocodeApi = geo.create(GeocodeApi.class);

        Retrofit nws = ApiClient.create("https://api.weather.gov/");
        nwsApi = nws.create(NwsApi.class);
    }

    /**
     * Main entry for UI: resolves ZIP -> lat/lon, then fetches point, station observation, hourly and daily forecasts.
     */
    public void getWeatherByZip(String zip, RepoCallback cb) {
        // start with geocoding (Nominatim). For zip 45150 expected lat=39.18 lon=-84.29
        geocodeApi.search(zip, "US", "json", 1, 1).enqueue(new Callback<List<NominatimPlace>>() {
            @Override
            public void onResponse(Call<List<NominatimPlace>> call, Response<List<NominatimPlace>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().isEmpty()) {
                    cb.onError("[GEOCODING] Geocoding failed: status=" + (response != null ? response.code() : "?"));
                    return;
                }
                NominatimPlace place = response.body().get(0);
                String lat = place.lat;
                String lon = place.lon;

                // fetch active alerts in parallel
                final com.google.gson.JsonElement[] alertsHolder = new com.google.gson.JsonElement[1];
                nwsApi.getActiveAlerts().enqueue(new retrofit2.Callback<com.google.gson.JsonElement>() {
                    @Override public void onResponse(retrofit2.Call<com.google.gson.JsonElement> call, retrofit2.Response<com.google.gson.JsonElement> resp) {
                        if (resp != null && resp.isSuccessful()) alertsHolder[0] = resp.body();
                    }
                    @Override public void onFailure(retrofit2.Call<com.google.gson.JsonElement> call, Throwable t) { /* ignore */ }
                });

                // call NWS points API
                nwsApi.getPoint(lat, lon).enqueue(new Callback<PointResponse>() {
                    @Override
                    public void onResponse(Call<PointResponse> call, Response<PointResponse> resp) {
                        WeatherResult result = new WeatherResult();
                        result.alerts = alertsHolder[0];
                        // populate city/state from Nominatim address when available
                        if (place != null && place.address != null) {
                            String city = place.address.city != null ? place.address.city : (place.address.town != null ? place.address.town : (place.address.village != null ? place.address.village : place.address.county));
                            result.city = city;
                            result.state = place.address.state;
                        }
                        if (!resp.isSuccessful() || resp.body() == null) {
                            result.errors.add("Points lookup failed: " + (resp != null ? resp.code() : "?"));
                            cb.onComplete(result);
                            return;
                        }
                        result.point = resp.body();

                        PointResponse.Properties p = result.point.properties;
                        // fetch station(s) -> latest observation
                        if (p != null && p.observationStations != null) {
                            nwsApi.getByUrl(p.observationStations).enqueue(new Callback<JsonElement>() {
                                @Override
                                public void onResponse(Call<JsonElement> call, Response<JsonElement> stationsResp) {
                                    if (!stationsResp.isSuccessful() || stationsResp.body() == null) {
                                        result.errors.add("Stations fetch failed: " + (stationsResp != null ? stationsResp.code() : "?"));
                                        fetchForecastsAndReturn(p, result, cb);
                                        return;
                                    }
                                    try {
                                        JsonObject root = stationsResp.body().getAsJsonObject();
                                        JsonArray features = root.getAsJsonArray("features");
                                        String stationId = null;
                                        if (features != null && features.size() > 0) {
                                            JsonObject first = features.get(0).getAsJsonObject();
                                            JsonObject props = first.getAsJsonObject("properties");
                                            if (props.has("stationIdentifier")) stationId = props.get("stationIdentifier").getAsString();
                                            else if (props.has("stationId")) stationId = props.get("stationId").getAsString();
                                        }
                                        if (stationId != null) {
                                            result.stationId = stationId;
                                            nwsApi.getLatestObservation(stationId, false).enqueue(new Callback<Observation>() {
                                                @Override
                                                public void onResponse(Call<Observation> call, Response<Observation> obsResp) {
                                                    if (obsResp.isSuccessful() && obsResp.body() != null) {
                                                        result.current = obsResp.body();
                                                    } else {
                                                        result.errors.add("Latest observation failed: " + (obsResp != null ? obsResp.code() : "?"));
                                                    }
                                                    fetchForecastsAndReturn(p, result, cb);
                                                }

                                                @Override
                                                public void onFailure(Call<Observation> call, Throwable t) {
                                                    result.errors.add("Latest observation request failed: " + t.getMessage());
                                                    fetchForecastsAndReturn(p, result, cb);
                                                }
                                            });
                                        } else {
                                            // no station id found
                                            fetchForecastsAndReturn(p, result, cb);
                                        }
                                    } catch (Exception ex) {
                                        result.errors.add("Parsing stations failed: " + ex.getMessage());
                                        fetchForecastsAndReturn(p, result, cb);
                                    }
                                }

                                @Override
                                public void onFailure(Call<JsonElement> call, Throwable t) {
                                    result.errors.add("Stations request failed: " + t.getMessage());
                                    fetchForecastsAndReturn(p, result, cb);
                                }
                            });
                        } else {
                            fetchForecastsAndReturn(p, result, cb);
                        }
                    }

                    @Override
                    public void onFailure(Call<PointResponse> call, Throwable t) {
                        WeatherResult r = new WeatherResult();
                        r.errors.add("Points request failed: " + t.getMessage());
                        cb.onComplete(r);
                    }
                });
            }

            @Override
            public void onFailure(Call<List<NominatimPlace>> call, Throwable t) {
                cb.onError("Geocoding request failed: " + t.getMessage());
            }
        });
    }

    private void fetchForecastsAndReturn(PointResponse.Properties p, WeatherResult result, RepoCallback cb) {
        // fetch hourly if available
        if (p != null && p.forecastHourly != null) {
            nwsApi.getByUrl(p.forecastHourly).enqueue(new Callback<JsonElement>() {
                @Override public void onResponse(Call<JsonElement> call, Response<JsonElement> resp) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        // parse JsonElement into ForecastResponse using Gson
                        try {
                            com.google.gson.Gson g = new com.google.gson.Gson();
                            ForecastResponse f = g.fromJson(resp.body(), ForecastResponse.class);
                            result.hourly = f;
                        } catch (Exception ex) {
                            result.errors.add("Parsing hourly forecast failed: " + ex.getMessage());
                        }
                    } else {
                        result.errors.add("Hourly forecast fetch failed: " + (resp != null ? resp.code() : "?"));
                    }
                    // after hourly, fetch daily
                    fetchDailyAndComplete(p, result, cb);
                }
                @Override public void onFailure(Call<JsonElement> call, Throwable t) { result.errors.add("Hourly forecast request failed: " + t.getMessage()); fetchDailyAndComplete(p, result, cb); }
            });
        } else {
            fetchDailyAndComplete(p, result, cb);
        }
    }

    private void fetchDailyAndComplete(PointResponse.Properties p, WeatherResult result, RepoCallback cb) {
        if (p != null && p.forecast != null) {
            nwsApi.getByUrl(p.forecast).enqueue(new Callback<JsonElement>() {
                @Override public void onResponse(Call<JsonElement> call, Response<JsonElement> resp) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        try {
                            com.google.gson.Gson g = new com.google.gson.Gson();
                            ForecastResponse d = g.fromJson(resp.body(), ForecastResponse.class);
                            result.daily = d;
                        } catch (Exception ex) {
                            result.errors.add("Parsing daily forecast failed: " + ex.getMessage());
                        }
                    } else {
                        result.errors.add("Daily forecast fetch failed: " + (resp != null ? resp.code() : "?"));
                    }
                    cb.onComplete(result);
                }
                @Override public void onFailure(Call<JsonElement> call, Throwable t) { result.errors.add("Daily forecast request failed: " + t.getMessage()); cb.onComplete(result); }
            });
        } else {
            cb.onComplete(result);
        }
    }
}
