package com.example.myapplication;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

/** ViewModel exposing getWeatherByZip, WeatherResult LiveData, and Status LiveData */
public class NwsWeatherViewModel extends ViewModel {
    private final WeatherRepository repo = new WeatherRepository();
    private final MutableLiveData<WeatherResult> data = new MutableLiveData<>();
    private final MutableLiveData<Status> status = new MutableLiveData<>();

    public LiveData<WeatherResult> getData() { return data; }
    public LiveData<Status> getStatus() { return status; }

    public void getWeatherByZip(String zip) {
        status.postValue(new Status(true, null));
        repo.getWeatherByZip(zip, new WeatherRepository.RepoCallback() {
            @Override public void onComplete(WeatherResult result) { data.postValue(result); status.postValue(new Status(false, result.errors.isEmpty() ? null : String.join("\n", result.errors))); }
            @Override public void onError(String error) { status.postValue(new Status(false, error)); }
        });
    }
}
