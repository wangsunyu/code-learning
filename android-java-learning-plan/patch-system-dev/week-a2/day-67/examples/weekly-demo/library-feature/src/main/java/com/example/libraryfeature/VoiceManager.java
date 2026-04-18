package com.example.libraryfeature;

import com.example.librarycore.IVehicleAdapter;

public class VoiceManager {
    private final IVehicleAdapter adapter;

    public VoiceManager(IVehicleAdapter adapter) {
        this.adapter = adapter;
    }

    public String startNavigation(String destination) {
        return "使用 " + adapter.getNaviProvider() + " 导航到: " + destination;
    }

    public String checkSunroof() {
        return adapter.hasSunroof() ? "支持天窗控制" : "不支持天窗控制";
    }
}
