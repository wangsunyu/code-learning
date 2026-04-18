package com.example.weeka2demo;

import com.example.librarycore.IVehicleAdapter;

public class VehicleAdapterImpl implements IVehicleAdapter {
    @Override
    public String getCarModel() {
        return "Exeed LX";
    }

    @Override
    public String getNaviProvider() {
        return "高德地图";
    }

    @Override
    public boolean hasSunroof() {
        return false;
    }
}
