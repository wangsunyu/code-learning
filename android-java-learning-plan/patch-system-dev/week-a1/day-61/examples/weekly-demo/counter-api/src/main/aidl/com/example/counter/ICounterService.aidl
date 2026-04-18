package com.example.counter;

import com.example.counter.ICounterCallback;

interface ICounterService {
    void increment();
    void decrement();
    void reset();
    int getCount();
    void registerCallback(ICounterCallback callback);
    void unregisterCallback(ICounterCallback callback);
}
