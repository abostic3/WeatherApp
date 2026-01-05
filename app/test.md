Write Android Java code using MVVM architecture, Retrofit, and Gson to implement
a weather data workflow based on the National Weather Service (api.weather.gov).
Use ZIP code 45150 as the example during development.

Create a complete MVVM structure with:
- Repository layer
- ViewModel layer
- Retrofit API interfaces
- Data models (POJOs)
- A simple Activity or Fragment that observes LiveData from the ViewModel

The main function exposed to the UI should be:
getWeatherByZip(String zipCode)

Workflow requirements:

1. Convert the ZIP code into latitude and longitude using a free geocoding API
   such as OpenStreetMap Nominatim. For ZIP 45150, the coordinates should resolve to:
   lat = 39.18
   lon = -84.29

2. Call the NWS Points API:
   GET https://api.weather.gov/points/{lat},{lon}

   Extract from the JSON:
    - forecast URL
    - hourly forecast URL
    - stations URL
    - office/grid metadata

3. Call the stations URL to get the nearest observation station. Then call:
   GET https://api.weather.gov/stations/{stationId}/observations/latest
   This provides the current weather conditions.

4. Call the hourly forecast URL to get the hourly forecast.

5. Call the forecast URL to get the 7‑day forecast.

6. The Repository should orchestrate all API calls and return a single
   WeatherResult model containing:
    - current conditions
    - hourly forecast
    - daily forecast
    - metadata (office, grid info, station used)

7. The ViewModel should expose LiveData<WeatherResult> and LiveData<Loading/ErrorState>.

8. The Activity/Fragment should:
    - observe the LiveData
    - trigger getWeatherByZip("45150")
    - update the UI when data loads

Implementation requirements:
- Use Retrofit for all HTTP requests.
- Use Gson for JSON parsing.
- Use asynchronous Retrofit calls (enqueue).
- Include proper error handling.
- Add comments explaining each step.
- Do not use deprecated NWS endpoints.

Generate:
- Retrofit interfaces for:
    - Geocoding API
    - NWS Points API
    - NWS Stations API
    - NWS Forecast APIs
- Data models (POJOs)
- Repository class
- ViewModel class
- Activity or Fragment example
- Retrofit client builder