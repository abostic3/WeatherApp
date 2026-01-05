MVVM Flow Diagram
````
┌──────────────────────────┐
│        Activity /         │
│        Fragment           │
│        (UI Layer)         │
└──────────────┬───────────┘
│   observes LiveData
               ▼
┌──────────────────────────┐
│        ViewModel         │
│  - Exposes LiveData      │
│  - Calls Repository      │
│  - No UI logic           │
└──────────────┬───────────┘
│    requests data
               ▼
┌──────────────────────────┐
│        Repository        │
│  - Single source of truth│
│  - Orchestrates APIs     │
│  - Combines results      │
└──────────────┬───────────┘
│       uses Retrofit
               ▼
┌──────────────────────────┐
│     Retrofit Services    │
│  - Geocoding API         │
│  - NWS Points API        │
│  - NWS Stations API      │
│  - NWS Forecast APIs     │
└──────────────┬───────────┘
│       HTTP calls
               ▼
┌──────────────────────────┐
│        Remote APIs       │
│   (NWS + Geocoding)      │
└──────────────────────────┘
````

🧠 How MVVM Works (Step‑by‑Step)
1. UI Layer (Activity or Fragment)
- User enters ZIP code (e.g., 45150).
- UI calls:
  viewModel.getWeatherByZip("45150")
- UI observes LiveData for:
- Weather data
- Loading state
- Error state
  The UI never makes network calls directly.

2. ViewModel
- Receives the ZIP code from the UI.
- Calls the Repository to fetch weather data.
- Exposes LiveData so the UI updates automatically when data arrives.
- Contains no Android UI logic.

3. Repository
   The Repository is the “brain” of the app.
   It performs the full workflow:
   Step A — Convert ZIP → Lat/Lon
   Use a geocoding API (e.g., OpenStreetMap Nominatim).
   For ZIP 45150, the coordinates resolve to:
- Latitude: 39.18
- Longitude: -84.29
  Step B — Call NWS Points API
  GET https://api.weather.gov/points/39.18,-84.29


Extract:
- forecast URL
- hourly forecast URL
- stations URL
- office/grid metadata
  Step C — Get nearest weather station
  Call the stations URL returned by /points.
  Then call:
  GET https://api.weather.gov/stations/{stationId}/observations/latest


This gives current weather.
Step D — Get hourly forecast
Call the forecastHourly URL from /points.
Step E — Get 7‑day forecast
Call the forecast URL from /points.
Step F — Combine results
Repository returns a single WeatherResult object containing:
- Current conditions
- Hourly forecast
- Daily forecast
- Metadata (office, grid info, station used)

4. Retrofit Services
   You will create Retrofit interfaces for:
- Geocoding API
- NWS Points API
- NWS Stations API
- NWS Forecast APIs
  Retrofit handles:
- HTTP requests
- JSON parsing (via Gson)
- Async callbacks

5. Remote APIs
   Your app communicates with:
   Geocoding
- OpenStreetMap Nominatim
  (ZIP → latitude/longitude)
  Weather
- api.weather.gov
  (Points, Stations, Observations, Forecasts)

📦 What Your App Will Contain
Data Models (POJOs)
- Represent JSON responses from NWS and geocoding APIs.
  Retrofit Interfaces
- One interface per API group.
  Repository
- Orchestrates all API calls.
- Combines results into a single model.
  ViewModel
- Exposes LiveData.
- Calls Repository.
  Activity/Fragment
- Observes ViewModel.
- Displays weather data.

🧭 Summary of API Workflow for ZIP 45150
|  |  |  |
|  |  |  |
|  | /points/{lat},{lon} |  |
|  | /stations/{id}/observations/latest |  |
|  | /forecast/hourly |  |
|  | /forecast |  | 




