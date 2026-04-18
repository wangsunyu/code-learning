package com.example.sourcesetdemo;

public class CarConfig implements VehicleConfig {
    @Override
    public String getBrand() {
        return "Chery";
    }

    @Override
    public boolean hasSunroof() {
        return true;
    }
}
