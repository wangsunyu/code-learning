package com.example.sourcesetdemo;

public class CarConfig implements VehicleConfig {
    @Override
    public String getBrand() {
        return "Exeed";
    }

    @Override
    public boolean hasSunroof() {
        return false;
    }
}
