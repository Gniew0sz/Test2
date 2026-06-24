package org.example;

import java.time.LocalDateTime;

public class WeatherReading {
    private String id;
    private LocalDateTime observationDate;
    private double temperature;
    private int humidity;
    private double windSpeed;

    public WeatherReading(String id, LocalDateTime observationDate, double temperature, int humidity, double windSpeed) {
        if (observationDate == null||observationDate.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Observation Date cannot be null or in the future");
        }
        if (id == null||id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID cannot be null or empty");
        }
        if (humidity < 0 || humidity > 100) {
            throw new IllegalArgumentException("Humidity must be between 0 and 100");
        }
        if (windSpeed < 0) {
            throw new IllegalArgumentException("Wind speed cannot be negative");
        }


        this.id = id;
        this.observationDate = observationDate;
        this.temperature = temperature;
        this.humidity = humidity;
        this.windSpeed = windSpeed;
    }
    public String getId() {
        return id;
    }
    public LocalDateTime getObservationDate() {
        return observationDate;
    }
    public double getTemperature() {
        return temperature;
    }
    public int getHumidity() {
        return humidity;
    }
    public double getWindSpeed() {
        return windSpeed;
    }

}
