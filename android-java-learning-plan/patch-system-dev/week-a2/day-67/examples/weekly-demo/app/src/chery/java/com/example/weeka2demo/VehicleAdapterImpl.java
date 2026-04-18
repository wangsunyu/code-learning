package com.example.weeka2demo;

import com.example.librarycore.IVehicleAdapter;

public class VehicleAdapterImpl implements IVehicleAdapter {
    @Override
    public String getCarModel() {
        return "Chery E0YFL";
    }

    @Override
    public String getNaviProvider() {
        return "百度地图";
    }

    @Override
    public boolean hasSunroof() {
        return true;
    }
}
