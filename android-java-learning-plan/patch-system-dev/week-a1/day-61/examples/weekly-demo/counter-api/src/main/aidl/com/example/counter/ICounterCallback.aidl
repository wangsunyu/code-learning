package com.example.counter;

interface ICounterCallback {
    oneway void onCountChanged(int count);
    oneway void onServiceStopped();
}
