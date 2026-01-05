package com.example.myapplication;

/** Simple status object for loading/error state */
public class Status {
    public boolean loading;
    public String error;

    public Status(boolean loading, String error) { this.loading = loading; this.error = error; }
}
