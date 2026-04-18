package com.example.weather;

import java.io.Serializable;

public class WeatherData implements Serializable {
    private String cityName;
    private int temperature;
    private String condition;
    private String windDirection;

    public WeatherData(String cityName, int temperature, String condition, String windDirection) {
        this.cityName = cityName;
        this.temperature = temperature;
        this.condition = condition;
        this.windDirection = windDirection;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }

    public int getTemperature() {
        return temperature;
    }

    public void setTemperature(int temperature) {
        this.temperature = temperature;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public String getWindDirection() {
        return windDirection;
    }

    public void setWindDirection(String windDirection) {
        this.windDirection = windDirection;
    }
}
